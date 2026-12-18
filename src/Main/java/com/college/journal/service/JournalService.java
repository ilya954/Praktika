package com.college.journal.service;

import com.college.journal.model.*;
import com.college.journal.service.excel.JournalGenerator;
import com.college.journal.service.parser.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;

public class JournalService {

    private static final String EXAM_TOPIC = "Подготовка к экзамену";

    public byte[] generate(InputStream contingent, InputStream plans, InputStream schedule,
                           InputStream lxp, String group) throws Exception {
        byte[] cBytes = readAll(contingent);
        byte[] pBytes = readAll(plans);
        byte[] sBytes = readAll(schedule);
        byte[] lBytes = readAll(lxp);

        System.out.println("[JournalService] входные размеры: "
                + "contingent=" + cBytes.length
                + ", plans=" + pBytes.length
                + ", schedule=" + sBytes.length
                + ", lxp=" + lBytes.length);

        List<Student> students = new ContingentParser().parse(new ByteArrayInputStream(cBytes));
        List<Subject> planSubjects = new ThematicPlanParser().parse(new ByteArrayInputStream(pBytes));
        ScheduleParser.Data scheduleData = new ScheduleParser().parse(new ByteArrayInputStream(sBytes));
        List<LxpRow> lxpRows = new LxpParser().parse(new ByteArrayInputStream(lBytes));

        System.out.println("[JournalService] students=" + students.size()
                + ", planSubjects=" + planSubjects.size()
                + ", curriculum=" + scheduleData.curriculum.size()
                + ", entries=" + scheduleData.entries.size()
                + ", lxpRows=" + lxpRows.size());

        // Группа
        String resolvedGroup = group;
        if (resolvedGroup == null || resolvedGroup.isBlank()) {
            resolvedGroup = new ContingentParser().extractGroup(new ByteArrayInputStream(cBytes));
        }
        if (resolvedGroup == null || resolvedGroup.isBlank()) {
            resolvedGroup = lxpRows.stream()
                    .map(LxpRow::getFgosGroup)
                    .filter(g -> g != null && !g.isBlank())
                    .flatMap(g -> Arrays.stream(g.split("\\s+")))
                    .findFirst().orElse("default");
        }
        System.out.println("[JournalService] resolvedGroup='" + resolvedGroup + "'");

        // Фильтр LXP по группе ФГОС
        final String grp = resolvedGroup;
        List<LxpRow> filteredLxp = lxpRows.stream()
                .filter(r -> r.getFgosGroup() != null
                        && Arrays.stream(r.getFgosGroup().split("\\s+"))
                                .anyMatch(g -> g.equalsIgnoreCase(grp)))
                .toList();

        System.out.println("[JournalService] filteredLxp=" + filteredLxp.size()
                + " (из " + lxpRows.size() + ")");

        // Дисциплины из LXP
        Map<String, Subject> subjects = new LinkedHashMap<>();
        Map<String, Subject> byNormalized = new HashMap<>();

        for (LxpRow r : filteredLxp) {
            String key = r.getFgosSubject();
            if (key == null || key.isBlank()) continue;
            Subject s = subjects.computeIfAbsent(key, k -> {
                Subject subj = new Subject();
                subj.setFgosName(normalizeCode(k));
                return subj;
            });
            byNormalized.put(normalize(key), s);
        }

        System.out.println("[JournalService] subjects from LXP=" + subjects.size());

        // Темы из тематических планов
        for (Subject ps : planSubjects) {
            Subject m = subjects.get(ps.getFgosName());
            if (m == null) m = byNormalized.get(normalize(ps.getFgosName()));
            if (m != null) {
                m.setTopics(ps.getTopics());
            }
        }

        // Часы ФГОС
        for (CurriculumEntry ce : scheduleData.curriculum) {
            Subject s = subjects.get(ce.getDiscipline());
            if (s == null) s = byNormalized.get(normalize(ce.getDiscipline()));
            if (s != null) s.setTotalHoursFgos(ce.getTotalHours());
        }

        // ★ Выравнивание часов по Уч планы
        for (Subject s : subjects.values()) {
            if (s.getTotalHoursFgos() <= 0 || s.getTopics().isEmpty()) continue;
            int sum = s.getTopics().stream().mapToInt(Topic::getTotalHours).sum();
            int diff = s.getTotalHoursFgos() - sum;
            if (diff > 0) {
                Topic exam = new Topic();
                exam.setName(EXAM_TOPIC);
                exam.setTotalHours(diff);
                s.getTopics().add(exam);
                System.out.println("  [align] '" + s.getFgosName() + "': +"
                        + diff + " ч (" + EXAM_TOPIC + "), было " + sum + " → "
                        + s.getTotalHoursFgos());
            } else if (diff < 0) {
                System.out.println("  [align] '" + s.getFgosName()
                        + "': перебор на " + (-diff) + " ч (не трогаем)");
            }
        }

        return new JournalGenerator().generate(
                resolvedGroup, students, new ArrayList<>(subjects.values()),
                scheduleData.entries, filteredLxp);
    }

    private static byte[] readAll(InputStream in) throws IOException {
        return in.readAllBytes();
    }

    public static String normalizeCode(String s) {
        if (s == null) return "";
        String t = s.trim();
        // Префикс: буквы (кириллица/латиница), опц. точка/пробел, затем цифры
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("^([А-ЯЁA-Z]+)[.\\s]*(\\d+)(.*)$")
                .matcher(t);
        if (!m.find()) return t;
        String code = m.group(1);
        String digits = m.group(2);
        String rest = m.group(3);
        // ЕН003 → ЕН03 → ЕН.03 ; ОГСЭ 04. → ОГСЭ.04
        if (digits.length() > 2 && digits.startsWith("0")) {
            digits = digits.substring(1);
        }
        // если после цифр сразу идёт буква/цифра без разделителя — оставляем как есть
        if (rest != null && !rest.isEmpty() && !Character.isWhitespace(rest.charAt(0))) {
            rest = " " + rest;
        }
        return code + "." + digits + rest;
    }

    public static String normalize(String s) {
        if (s == null) return "";
        String n = s.toLowerCase().trim()
                .replaceFirst("^(огсэ|ен|оп|мдк|од|ок)[.\\s]*\\d+([.\\s]*\\d+)*[.\\s]*", "")
                .trim();
        switch (n) {
            case "английский язык":
                return "иностранный язык в профессиональной деятельности";
            case "физ-ра":
            case "физра":
            case "физкультура":
                return "физическая культура";
            default:
                return n;
        }
    }
}