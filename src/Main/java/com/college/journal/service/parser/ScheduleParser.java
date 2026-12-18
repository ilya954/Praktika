package com.college.journal.service.parser;

import com.college.journal.model.CurriculumEntry;
import com.college.journal.model.ScheduleEntry;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

public class ScheduleParser {

    public static class Data {
        public List<CurriculumEntry> curriculum = new ArrayList<>();
        public List<ScheduleEntry> entries = new ArrayList<>();
    }

    private static final DateTimeFormatter[] DATE_FORMATS = {
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("dd.MM.yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("dd.MM.yy"),
            DateTimeFormatter.ofPattern("M/d/yy")
    };

    public Data parse(InputStream in) throws Exception {
        Data data = new Data();
        try (Workbook wb = new XSSFWorkbook(in)) {
            Sheet cur = findSheet(wb, "Уч планы", 0);
            Sheet sch = findSheet(wb, "Расписание общее", 1);
            if (cur != null) data.curriculum = parseCurriculum(cur);
            if (sch != null) data.entries = parseSchedule(sch);
        }
        return data;
    }

    private Sheet findSheet(Workbook wb, String name, int fallback) {
        // Точное совпадение (без учёта регистра)
        for (int i = 0; i < wb.getNumberOfSheets(); i++) {
            if (wb.getSheetName(i).equalsIgnoreCase(name)) return wb.getSheetAt(i);
        }
        // Частичное совпадение
        for (int i = 0; i < wb.getNumberOfSheets(); i++) {
            if (wb.getSheetName(i).toLowerCase().contains(name.toLowerCase())) {
                return wb.getSheetAt(i);
            }
        }
        return wb.getNumberOfSheets() > fallback ? wb.getSheetAt(fallback) : null;
    }

    private List<CurriculumEntry> parseCurriculum(Sheet sheet) {
        List<CurriculumEntry> list = new ArrayList<>();
        if (sheet == null) return list;

        int startRow = -1;
        int discCol = 0, hoursCol = 1, attestCol = 3;

        // Ищем строку-заголовок в первых 15 строках
        for (int r = 0; r <= Math.min(sheet.getLastRowNum(), 15); r++) {
            Row row = sheet.getRow(r);
            if (row == null) continue;
            Map<String, Integer> cols = map(row);
            int dc = findCol(cols, "дисциплин");
            int hc = findCol(cols, "час");
            if (dc >= 0 && hc >= 0) {
                startRow = r + 1;
                discCol = dc;
                hoursCol = hc;
                int ac = findCol(cols, "аттестац");
                attestCol = ac >= 0 ? ac : hc + 2;
                break;
            }
        }

        // Fallback: первая строка, где A похожа на код дисциплины (ОГСЭ/ЕН/ОП/МДК) и B — число
        if (startRow < 0) {
            for (int r = 0; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;
                String a = get(row, 0);
                if (a.matches("^(ОГСЭ|ЕН|ОП|МДК|ОД|ОК).*") && isNumeric(get(row, 1))) {
                    startRow = r;
                    discCol = 0;
                    hoursCol = 1;
                    attestCol = 3;
                    break;
                }
            }
        }

        if (startRow < 0) return list;

        for (int r = startRow; r <= sheet.getLastRowNum(); r++) {
            Row row = sheet.getRow(r);
            if (row == null) continue;
            String disc = get(row, discCol);
            if (disc.isEmpty()) continue;
            CurriculumEntry ce = new CurriculumEntry();
            ce.setDiscipline(disc);
            ce.setTotalHours(parseInt(get(row, hoursCol)));
            ce.setAttestation(attestCol >= 0 ? get(row, attestCol) : "");
            list.add(ce);
        }
        return list;
    }

    private List<ScheduleEntry> parseSchedule(Sheet sheet) {
        List<ScheduleEntry> list = new ArrayList<>();
        if (sheet == null) return list;

        int headerRowIdx = -1;
        Map<String, Integer> cols = new HashMap<>();

        // Ищем заголовок в первых 10 строках
        for (int r = 0; r <= Math.min(sheet.getLastRowNum(), 10); r++) {
            Row row = sheet.getRow(r);
            if (row == null) continue;
            Map<String, Integer> c = map(row);
            if (findCol(c, "дата") >= 0 && findCol(c, "дисциплин") >= 0) {
                headerRowIdx = r;
                cols = c;
                break;
            }
        }
        if (headerRowIdx < 0) return list;

        String groupAbove = findGroupAbove(sheet, headerRowIdx);

        int dateCol = findCol(cols, "дата");
        int timeCol = findCol(cols, "время");
        int subjCol = findCol(cols, "дисциплин");
        int roomCol = findCol(cols, "кабинет");
        int teachCol = findCol(cols, "преподават");
        int groupCol = findCol(cols, "групп");

        for (int r = headerRowIdx + 1; r <= sheet.getLastRowNum(); r++) {
            Row row = sheet.getRow(r);
            if (row == null) continue;

            String subject = get(row, subjCol);
            if (subject.isEmpty()) continue;

            LocalDate date = parseDate(row, dateCol);
            if (date == null) continue;

            ScheduleEntry e = new ScheduleEntry();
            e.setDate(date);
            e.setTime(get(row, timeCol));
            e.setSubject(subject);
            e.setRoom(get(row, roomCol));
            e.setTeacher(get(row, teachCol));

            String rowGroup = groupCol >= 0 ? get(row, groupCol) : "";
            e.setGroup(rowGroup.isEmpty() ? groupAbove : rowGroup);
            list.add(e);
        }
        return list;
    }

    private LocalDate parseDate(Row row, int col) {
        if (col < 0 || row == null) return null;
        Cell cell = row.getCell(col);
        if (cell == null) return null;

        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getLocalDateTimeCellValue().toLocalDate();
        }

        String s = new DataFormatter().formatCellValue(cell).trim();
        if (s.isEmpty()) return null;
        int sp = s.indexOf(' ');
        if (sp > 0) s = s.substring(0, sp);

        for (DateTimeFormatter fmt : DATE_FORMATS) {
            try { return LocalDate.parse(s, fmt); }
            catch (DateTimeParseException ignored) {}
        }
        return null;
    }

    private String findGroupAbove(Sheet sheet, int headerRowIdx) {
        for (int r = 0; r < headerRowIdx; r++) {
            Row row = sheet.getRow(r);
            if (row == null) continue;
            for (int c = 0; c < row.getLastCellNum(); c++) {
                String v = get(row, c).trim();
                if (v.isEmpty() || v.contains(" ")) continue;
                if (v.matches(".*\\d.*") && v.length() >= 3 && v.length() <= 30) {
                    return v;
                }
            }
        }
        return "";
    }

    private Map<String, Integer> map(Row header) {
        Map<String, Integer> m = new HashMap<>();
        for (int i = 0; i < header.getLastCellNum(); i++) {
            String h = get(header, i).toLowerCase();
            if (!h.isEmpty()) m.put(h, i);
        }
        return m;
    }

    private int findCol(Map<String, Integer> cols, String part) {
        for (Map.Entry<String, Integer> e : cols.entrySet()) {
            if (e.getKey().contains(part)) return e.getValue();
        }
        return -1;
    }

    private String get(Row row, int idx) {
        if (idx < 0 || row == null) return "";
        Cell c = row.getCell(idx);
        if (c == null) return "";
        try {
            return new DataFormatter().formatCellValue(c).trim();
        } catch (Exception ex) {
            return "";
        }
    }

    private boolean isNumeric(String s) {
        if (s == null || s.isEmpty()) return false;
        try { Double.parseDouble(s.replace(',', '.')); return true; }
        catch (NumberFormatException e) { return false; }
    }

    private int parseInt(String s) {
        StringBuilder n = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (Character.isDigit(c)) n.append(c);
            else if (n.length() > 0) break;
        }
        return n.length() == 0 ? 0 : Integer.parseInt(n.toString());
    }
}