package com.college.journal;

import com.college.journal.model.LxpRow;
import com.college.journal.service.parser.LxpParser;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LxpParserTest {

    private ByteArrayInputStream workbook(String[][] rows) throws Exception {
        try (XSSFWorkbook wb = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("academic_performance");
            for (int i = 0; i < rows.length; i++) {
                Row row = sheet.createRow(i);
                for (int j = 0; j < rows[i].length; j++) {
                    row.createCell(j).setCellValue(rows[i][j]);
                }
            }
            wb.write(out);
            return new ByteArrayInputStream(out.toByteArray());
        }
    }

    @Test
    void parsesLxpRows() throws Exception {
        ByteArrayInputStream in = workbook(new String[][]{
                {"Фамилия", "Имя", "Отчество", "Группа", "Группа ФГОС",
                 "Дисциплина LXP", "Дисциплина ФГОС", "Балл"},
                {"Иванов", "Иван", "Иванович", "ИС-1", "ИС-1",
                 "Математика (LXP)", "Математика", "85"}
        });
        List<LxpRow> rows = new LxpParser().parse(in);
        assertEquals(1, rows.size());
        assertEquals("Иванов", rows.get(0).getSurname());
        assertEquals("Математика", rows.get(0).getFgosSubject());
        assertEquals(85.0, rows.get(0).getScore(), 0.01);
    }
	
	@Test
void splitsMultipleFgosSubjectsByNewline() throws Exception {
    try (XSSFWorkbook wb = new XSSFWorkbook();
         ByteArrayOutputStream out = new ByteArrayOutputStream()) {
        Sheet sheet = wb.createSheet("Отчет");
        Row h = sheet.createRow(0);
        String[] headers = {"Фамилия студента", "Имя студента", "Отчество студента",
                "Группа", "Группа ФГОС", "Название дисциплины LXP",
                "Дисциплина ФГОС", "Конечные баллы (5-зн система)"};
        for (int i = 0; i < headers.length; i++) h.createCell(i).setCellValue(headers[i]);
        Row r = sheet.createRow(1);
        r.createCell(0).setCellValue("Бессонов");
        r.createCell(1).setCellValue("Лаврентий");
        r.createCell(2).setCellValue("Дорофеевич");
        r.createCell(3).setCellValue("2ПР/24");
        r.createCell(4).setCellValue("2Р1-НН-9.24 2П1-НН-9.24");
        r.createCell(5).setCellValue("XML технологии");
        r.createCell(6).setCellValue("ОП.10 Численные методы\nОП.11 Компьютерные сети");
        r.createCell(7).setCellValue("3");
        wb.write(out);

        List<LxpRow> rows = new LxpParser().parse(new ByteArrayInputStream(out.toByteArray()));
        assertEquals(2, rows.size());
        assertEquals("ОП.10 Численные методы", rows.get(0).getFgosSubject());
        assertEquals("ОП.11 Компьютерные сети", rows.get(1).getFgosSubject());
    }
}

@Test
void skipsExpelledRows() throws Exception {
    try (XSSFWorkbook wb = new XSSFWorkbook();
         ByteArrayOutputStream out = new ByteArrayOutputStream()) {
        Sheet sheet = wb.createSheet("Отчет");
        Row h = sheet.createRow(0);
        String[] headers = {"Фамилия студента", "Имя студента", "Отчество студента",
                "Группа", "Группа ФГОС", "Название дисциплины LXP",
                "Дисциплина ФГОС", "Конечные баллы (5-зн система)"};
        for (int i = 0; i < headers.length; i++) h.createCell(i).setCellValue(headers[i]);
        Row r1 = sheet.createRow(1);
        r1.createCell(0).setCellValue("Кузнецов");
        r1.createCell(4).setCellValue("2Р1-НН-9.24");
        r1.createCell(6).setCellValue("отчислен");
        Row r2 = sheet.createRow(2);
        r2.createCell(0).setCellValue("Иванов");
        r2.createCell(4).setCellValue("2Р1-НН-9.24");
        r2.createCell(6).setCellValue("ОП.04 Основы алгоритмизации");
        r2.createCell(7).setCellValue("4");
        wb.write(out);

        List<LxpRow> rows = new LxpParser().parse(new ByteArrayInputStream(out.toByteArray()));
        assertEquals(1, rows.size());
        assertEquals("ОП.04 Основы алгоритмизации", rows.get(0).getFgosSubject());
    }
}

    @Test
    void skipsRowsWithoutFgosSubject() throws Exception {
        ByteArrayInputStream in = workbook(new String[][]{
                {"Фамилия", "Имя", "Отчество", "Группа", "Группа ФГОС",
                 "Дисциплина LXP", "Дисциплина ФГОС", "Балл"},
                {"Иванов", "Иван", "Иванович", "ИС-1", "ИС-1", "X", "", "0"},
                {"Петров", "Пётр", "Петрович", "ИС-1", "ИС-1", "Y", "Физика", "70"}
        });
        List<LxpRow> rows = new LxpParser().parse(in);
        assertEquals(1, rows.size());
        assertEquals("Физика", rows.get(0).getFgosSubject());
    }
}