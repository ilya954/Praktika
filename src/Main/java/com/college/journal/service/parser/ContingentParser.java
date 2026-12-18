package com.college.journal.service.parser;

import com.college.journal.model.Student;
import org.apache.poi.xwpf.usermodel.*;

import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ContingentParser {

    private static final Pattern NUMBER_PREFIX = Pattern.compile("^\\s*\\d+\\s*[.)]\\s*");
    private static final Pattern SKIP_LINE = Pattern.compile(
            "(?i)(группа\\s+для\\s+журнала|семестр|учебный\\s+год|курс\\s+на\\s+базе)");
    private static final Pattern GROUP_LINE = Pattern.compile(
            "Группа\\s+для\\s+журнала:\\s*([\\p{L}\\p{N}\\-./]+)");
    private static final Pattern ORDER_NUMBER = Pattern.compile("№\\s*([\\p{L}\\p{N}\\-/]+)");
    private static final Pattern ORDER_DATE = Pattern.compile("(\\d{2})[./](\\d{2})[./](\\d{4})");
    private static final Pattern ORDER_TYPE = Pattern.compile(
            "(приказ\\s+о\\s+переводе|перевод|отчислен|академ)", Pattern.CASE_INSENSITIVE);
    private static final Pattern NOTE_START = Pattern.compile(
            "^(№|от\\s|приказ|перевод|отчислен|академ|АО\\b|—|-|\\()",
            Pattern.CASE_INSENSITIVE);

    public List<Student> parse(InputStream in) throws Exception {
        List<Student> result = new ArrayList<>();
        try (XWPFDocument doc = new XWPFDocument(in)) {

            // 1. Таблицы (старый формат)
            for (XWPFTable table : doc.getTables()) {
                for (XWPFTableRow row : table.getRows()) {
                    List<XWPFTableCell> cells = row.getTableCells();
                    if (cells.isEmpty()) continue;
                    String fio = clean(cells.get(0).getText());
                    if (fio.isEmpty() || isHeader(fio)) continue;
                    Student s = new Student();
                    s.setFullName(fio);
                    if (cells.size() > 1) parseNote(clean(cells.get(1).getText()), s);
                    result.add(s);
                }
            }

            // 2. Абзацы
            StringBuilder currentBlock = null;
            for (IBodyElement el : doc.getBodyElements()) {
                if (!(el instanceof XWPFParagraph p)) continue;
                String text = clean(p.getText());
                if (text.isEmpty()) continue;
                if (SKIP_LINE.matcher(text).find()) continue;

                Matcher m = NUMBER_PREFIX.matcher(text);
                if (m.find()) {
                    // Явный номер списка
                    if (currentBlock != null) {
                        Student s = parseBlock(currentBlock.toString());
                        if (s != null) result.add(s);
                    }
                    currentBlock = new StringBuilder(text.replaceFirst(NUMBER_PREFIX.pattern(), ""));
                } else if (currentBlock == null) {
                    // Первый абзац-ФИО
                    currentBlock = new StringBuilder(text);
                } else if (looksLikeNewFio(text)) {
                    // Новое ФИО без номера
                    Student s = parseBlock(currentBlock.toString());
                    if (s != null) result.add(s);
                    currentBlock = new StringBuilder(text);
                } else {
                    // Продолжение примечания
                    String cur = currentBlock.toString();
                    char last = cur.isEmpty() ? ' ' : cur.charAt(cur.length() - 1);
                    if (last == '-' || Character.isDigit(last)) {
                        currentBlock.append(text);
                    } else {
                        currentBlock.append(" ").append(text);
                    }
                }
            }
            if (currentBlock != null) {
                Student s = parseBlock(currentBlock.toString());
                if (s != null) result.add(s);
            }
        }
        return result;
    }

    /**
     * Определяет, является ли строка новым ФИО (а не продолжением примечания).
     * Ключевое: сначала отрезаем часть после " - " (примечание), потом проверяем цифры.
     */
    private boolean looksLikeNewFio(String text) {
        if (text == null || text.isEmpty()) return false;
        if (NOTE_START.matcher(text).find()) return false;

        // Отрезаем примечание — оставляем только ФИО
        String fioPart = text;
        int dash = text.indexOf(" - ");
        if (dash < 0) dash = text.indexOf(" — ");
        if (dash > 0) fioPart = text.substring(0, dash).trim();

        // ФИО не должно содержать цифр
        if (fioPart.matches(".*\\d.*")) return false;

        // Минимум 2 слова с заглавной буквы
        long cap = Arrays.stream(fioPart.split("\\s+"))
                .filter(w -> !w.isEmpty() && Character.isUpperCase(w.charAt(0)))
                .count();
        return cap >= 2;
    }

    public String extractGroup(InputStream in) throws Exception {
        try (XWPFDocument doc = new XWPFDocument(in)) {
            for (IBodyElement el : doc.getBodyElements()) {
                if (!(el instanceof XWPFParagraph p)) continue;
                String text = clean(p.getText());
                if (text.isEmpty()) continue;
                Matcher m = GROUP_LINE.matcher(text);
                if (m.find()) return m.group(1);
            }
        }
        return null;
    }

    private Student parseBlock(String block) {
        String s = block.replaceAll("\\s+", " ").trim();
        if (s.isEmpty()) return null;

        String fio;
        String note = "";
        int dash = s.indexOf(" - ");
        if (dash < 0) dash = s.indexOf(" — ");
        if (dash > 0) {
            fio = s.substring(0, dash).trim();
            note = s.substring(dash + 3).trim();
        } else {
            fio = s;
        }

        if (!looksLikeFio(fio)) return null;

        Student st = new Student();
        st.setFullName(fio);
        if (!note.isEmpty()) parseNote(note, st);
        return st;
    }

    /**
     * Проверяет, что строка действительно похожа на ФИО:
     * - нет двоеточий (отсекает "Группа: ИС-1")
     * - минимум 2 слова
     * - каждое слово — Заглавная + строчные/точка/дефис (отсекает "2 семестр 25-26", "Учебный год 2025-2026")
     */
    private boolean looksLikeFio(String s) {
        if (s == null || s.isEmpty()) return false;
        if (s.contains(":")) return false;
        String[] words = s.split("\\s+");
        if (words.length < 2) return false;
        for (String w : words) {
            if (!w.matches("[А-ЯЁA-Z][а-яёa-z.\\-]+")) return false;
        }
        return true;
    }

    private boolean isHeader(String s) {
        String l = s.toLowerCase();
        return l.equals("фио") || l.equals("студент") || l.contains("примечание");
    }

    private String clean(String s) {
        return s == null ? "" : s.replace('\u00A0', ' ').trim();
    }

    private void parseNote(String note, Student s) {
        if (note == null || note.isEmpty()) return;
        note = note.replaceAll("\\s+", " ").trim();

        Matcher m = ORDER_NUMBER.matcher(note);
        if (m.find()) s.setOrderNumber(m.group(1));

        Matcher d = ORDER_DATE.matcher(note);
        if (d.find()) {
            s.setOrderDate(LocalDate.of(
                    Integer.parseInt(d.group(3)),
                    Integer.parseInt(d.group(2)),
                    Integer.parseInt(d.group(1))));
        }

        int aoIdx = note.indexOf("АО");
        if (aoIdx >= 0) {
            boolean standalone = (aoIdx == 0 || !Character.isLetter(note.charAt(aoIdx - 1)))
                    && (aoIdx + 2 >= note.length() || !Character.isLetter(note.charAt(aoIdx + 2)));
            if (standalone) {
                s.setOrderType("академ");
                return;
            }
        }

        Matcher t = ORDER_TYPE.matcher(note);
        if (t.find()) {
            String raw = t.group(1).toLowerCase();
            if (raw.contains("перевод")) s.setOrderType("перевод");
            else if (raw.contains("отчислен")) s.setOrderType("отчислен");
            else if (raw.contains("академ")) s.setOrderType("академ");
        }
    }
}