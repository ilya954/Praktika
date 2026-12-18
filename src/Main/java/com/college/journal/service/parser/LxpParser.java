package com.college.journal.service.parser;

import com.college.journal.model.LxpRow;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.InputStream;
import java.util.*;

public class LxpParser {

    public List<LxpRow> parse(InputStream in) throws Exception {
        List<LxpRow> rows = new ArrayList<>();
        try (Workbook wb = new XSSFWorkbook(in)) {
            Sheet sheet = wb.getSheetAt(0);
            Row header = sheet.getRow(0);
            if (header == null) return rows;

            Map<String, Integer> cols = new HashMap<>();
            for (int i = 0; i < header.getLastCellNum(); i++) {
                String h = get(header, i).toLowerCase();
                if (!h.isEmpty()) cols.put(h, i);
            }

            int sur = findWith(cols, "фамил");
            int nam = findWith(cols, "имя");
            int pat = findWith(cols, "отчеств");
            int grp = exact(cols, "группа");
            int grpF = findWith(cols, "группа", "фгос");
            int lxpS = findWith(cols, "дисциплин", "lxp");
            int fgoS = findWith(cols, "дисциплин", "фгос");
            int scr = findWith(cols, "балл");

            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;

                String surname = get(row, sur);
                if (surname.isEmpty()) continue;

                String fgosRaw = get(row, fgoS);
                if (fgosRaw.isEmpty()) continue;

                // Разбиваем «Дисциплина ФГОС» по переводу строки (<br> → \n)
                String[] fgosParts = fgosRaw.split("[\\r\\n]+");
                for (String part : fgosParts) {
                    String fgos = part.trim();
                    if (fgos.isEmpty()) continue;
                    if (fgos.equalsIgnoreCase("отчислен")) continue;

                    LxpRow lr = new LxpRow();
                    lr.setSurname(surname);
                    lr.setName(get(row, nam));
                    lr.setPatronymic(get(row, pat));
                    lr.setGroup(get(row, grp));
                    lr.setFgosGroup(get(row, grpF));
                    lr.setLxpSubject(get(row, lxpS));
                    lr.setFgosSubject(fgos);
                    lr.setScore(parseDouble(get(row, scr)));
                    rows.add(lr);
                }
            }
        }
        return rows;
    }

    private int findWith(Map<String, Integer> cols, String... parts) {
        for (Map.Entry<String, Integer> e : cols.entrySet()) {
            boolean ok = true;
            for (String p : parts) if (!e.getKey().contains(p)) { ok = false; break; }
            if (ok) return e.getValue();
        }
        return -1;
    }

    private int exact(Map<String, Integer> cols, String name) {
        for (Map.Entry<String, Integer> e : cols.entrySet())
            if (e.getKey().equals(name)) return e.getValue();
        return findWith(cols, name);
    }

    private String get(Row row, int idx) {
        if (idx < 0 || row == null) return "";
        Cell c = row.getCell(idx);
        return c == null ? "" : new DataFormatter().formatCellValue(c).trim();
    }

    private double parseDouble(String s) {
        try { return Double.parseDouble(s.replace(',', '.')); }
        catch (Exception e) { return 0; }
    }
}