package com.college.journal.service.parser;

import com.college.journal.model.Subject;
import com.college.journal.model.Topic;
import org.apache.poi.xwpf.usermodel.*;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcPr;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ThematicPlanParser {

    private static final String PLAN_TITLE = "Тематический план";
    private static final Pattern NUMBER = Pattern.compile("\\d+");

    public List<Subject> parse(InputStream in) throws Exception {
        Map<String, List<Topic>> byName = new LinkedHashMap<>();

        try (XWPFDocument doc = new XWPFDocument(in)) {
            System.out.println("[ThematicPlanParser] paragraphs=" + doc.getParagraphs().size()
                    + ", tables=" + doc.getTables().size());

            SubjectReader reader = null;
            String currentName = null;

            for (IBodyElement element : doc.getBodyElements()) {
                if (element instanceof XWPFParagraph p) {
                    String text = clean(p.getText());
                    if (text.startsWith(PLAN_TITLE)) {
                        currentName = extractName(text);
                        reader = new SubjectReader();
                        byName.put(currentName, reader.topics);
                    }
                } else if (element instanceof XWPFTable table && reader != null) {
                    for (XWPFTableRow row : table.getRows()) {
                        reader.readRow(row);
                    }
                }
            }
        }

        List<Subject> result = new ArrayList<>();
        for (Map.Entry<String, List<Topic>> e : byName.entrySet()) {
            Subject s = new Subject();
            s.setFgosName(e.getKey());
            s.setTopics(e.getValue());
            result.add(s);
        }

        System.out.println("[ThematicPlanParser] subjects=" + result.size());
        for (Subject s : result) {
            int sum = s.getTopics().stream().mapToInt(Topic::getTotalHours).sum();
            System.out.println("  - '" + s.getFgosName() + "': topics="
                    + s.getTopics().size() + ", totalHours=" + sum);
        }
        return result;
    }

    private String extractName(String title) {
        int idx = title.indexOf("учебной дисциплины");
        if (idx >= 0) {
            return title.substring(idx + "учебной дисциплины".length()).trim();
        }
        idx = title.indexOf("содержание");
        if (idx >= 0) {
            return title.substring(idx + "содержание".length()).trim();
        }
        return title.trim();
    }

    // Читает строки одного предмета и собирает темы
    private static class SubjectReader {
        List<Topic> topics = new ArrayList<>();
        Topic current;
        boolean currentFixed;     // часы темы уже известны ("Содержание" у МДК)
        String section;
        int sectionHours;
        boolean semesterClosed;   // было "итого": следующая тема начинает новый семестр

        void readRow(XWPFTableRow row) {
            String name = clean(cellAt(row, 0));
            String content = clean(cellAt(row, 1));
            String hoursText = cellAt(row, 2);
            int hours = sumNumbers(hoursText);

            if (isTotal(name) || isTotal(content)) {
                if (name.toLowerCase().startsWith("итого")
                        || content.toLowerCase().startsWith("итого")) {
                    semesterClosed = true;
                }
                return;
            }

            if (name.startsWith("Раздел")) {
                section = name;
                sectionHours = hours;
                return;
            }

            if (isTopicTitle(name)) {
                if (semesterClosed) {
                    topics.clear(); // темы прошлого семестра не нужны
                    semesterClosed = false;
                }
                current = new Topic();
                current.setName(fixSpaces(name));
                current.setTotalHours(0);
                currentFixed = false;
                topics.add(current);

                if (hoursText.trim().isEmpty()) {
                    current.setTotalHours(sectionHours); // ячейка часов объединена с разделом
                    return;
                }
            }

            if (current == null || currentFixed) return;

            if (content.equals("Содержание")) {
                current.setTotalHours(hours); // у МДК здесь сумма за всю тему
                currentFixed = true;
            } else {
                current.setTotalHours(current.getTotalHours() + hours);
            }
        }
    }

    // Текст ячейки по номеру КОЛОНКИ в сетке (учитывая gridSpan)
    static String cellAt(XWPFTableRow row, int column) {
        int col = 0;
        for (XWPFTableCell cell : row.getTableCells()) {
            if (col == column) return textOf(cell);
            col += span(cell);
        }
        return "";
    }

    // Абзацы через \n: "4\n6" вместо "46"
    private static String textOf(XWPFTableCell cell) {
        StringBuilder text = new StringBuilder();
        for (XWPFParagraph p : cell.getParagraphs()) {
            text.append(p.getText()).append("\n");
        }
        return text.toString();
    }

    private static int span(XWPFTableCell cell) {
        CTTcPr props = cell.getCTTc().getTcPr();
        if (props != null && props.getGridSpan() != null) {
            return props.getGridSpan().getVal().intValue();
        }
        return 1;
    }

    static int sumNumbers(String text) {
        int sum = 0;
        Matcher m = NUMBER.matcher(text);
        while (m.find()) {
            sum += Integer.parseInt(m.group());
        }
        return sum;
    }

    private static boolean isTotal(String text) {
        String t = text.toLowerCase();
        return t.startsWith("итого") || t.startsWith("всего")
                || t.startsWith("самостоятельная") || t.startsWith("консультац")
                || t.startsWith("промежуточная") || t.startsWith("дифференцированный")
				|| t.startsWith("контрольная");
    }

    private static boolean isTopicTitle(String name) {
        return name.matches(".*[А-Яа-яA-Za-z].*") && !name.startsWith("Наименование");
    }

    private static String clean(String text) {
        return text.replace('\u00A0', ' ').replaceAll("\\s+", " ").trim();
    }

    // "Тема 4.Перцептивная" → "Тема 4. Перцептивная"
    private static String fixSpaces(String title) {
        return title.replaceFirst("^(Тема [0-9.]++)(?=[А-Яа-я])", "$1 ");
    }
}