package com.college.journal;

import com.college.journal.service.parser.ScheduleParser;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleParserTest {

    private ByteArrayInputStream workbookWithSheets(String[][] curriculum, String[][] schedule) throws Exception {
        try (XSSFWorkbook wb = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            fillSheet(wb.createSheet("Уч планы"), curriculum);
            fillSheet(wb.createSheet("Расписание общее"), schedule);
            wb.write(out);
            return new ByteArrayInputStream(out.toByteArray());
        }
    }

    private void fillSheet(Sheet sheet, String[][] rows) {
        for (int i = 0; i < rows.length; i++) {
            Row row = sheet.createRow(i);
            for (int j = 0; j < rows[i].length; j++) {
                row.createCell(j).setCellValue(rows[i][j]);
            }
        }
    }

    @Test
    void parsesCurriculumAndSchedule() throws Exception {
        ByteArrayInputStream in = workbookWithSheets(
                new String[][]{
                        {"Дисциплина", "Часы", "Аттестация"},
                        {"Математика", "72", "Экзамен"}
                },
                new String[][]{
                        {"Дата", "Время", "Дисциплина", "Кабинет", "Преподаватель", "Группа"},
                        {"01.09.2026", "09:00", "Математика", "101", "Иванов", "ИС-1"},
                        {"08.09.2026", "11:00", "Математика", "102", "Иванов", "ИС-1"}
                });
        ScheduleParser.Data data = new ScheduleParser().parse(in);
        assertEquals(1, data.curriculum.size());
        assertEquals(72, data.curriculum.get(0).getTotalHours());
        assertEquals(2, data.entries.size());
        assertEquals(LocalDate.of(2026, 9, 1), data.entries.get(0).getDate());
        assertEquals("ИС-1", data.entries.get(0).getGroup());
    }
	
	@Test
void parsesScheduleWithHeaderInRow2AndDatetimeDates() throws Exception {
    try (XSSFWorkbook wb = new XSSFWorkbook();
         ByteArrayOutputStream out = new ByteArrayOutputStream()) {
        Sheet cur = wb.createSheet("Уч планы");
        // Заголовок в row 3 (index 2), дисциплины с row 4
        Row r3 = cur.createRow(2);
        r3.createCell(0).setCellValue("Дисциплина");
        r3.createCell(1).setCellValue("Часы");
        Row r4 = cur.createRow(3);
        r4.createCell(0).setCellValue("ОП.04 Основы алгоритмизации и программирования");
        r4.createCell(1).setCellValue("44");

        Sheet sch = wb.createSheet("Расписание общее");
        // Группа в E1 (row 0)
        sch.createRow(0).createCell(4).setCellValue("2ВР-1");
        // Заголовок в row 2 (index 1)
        Row header = sch.createRow(1);
        header.createCell(2).setCellValue("Дата");
        header.createCell(3).setCellValue("Время");
        header.createCell(4).setCellValue("Дисциплина");
        header.createCell(5).setCellValue("Кабинет");
        header.createCell(6).setCellValue("Преподаватель");
        // Данные с row 2
        Row data = sch.createRow(2);
        data.createCell(2).setCellValue("2026-01-12 00:00:00");
        data.createCell(3).setCellValue("8:30-10:00");
        data.createCell(4).setCellValue("Проектирование и разработка интерфейсов пользователя");
        data.createCell(5).setCellValue("410");
        data.createCell(6).setCellValue("Богатов");
        wb.write(out);

        ScheduleParser.Data parsed = new ScheduleParser().parse(new ByteArrayInputStream(out.toByteArray()));
        assertEquals(1, parsed.curriculum.size());
        assertEquals(44, parsed.curriculum.get(0).getTotalHours());
        assertEquals(1, parsed.entries.size());
        assertEquals(LocalDate.of(2026, 1, 12), parsed.entries.get(0).getDate());
        assertEquals("2ВР-1", parsed.entries.get(0).getGroup());
    }
}

@Test
void skipsRowsWithEmptySubject() throws Exception {
    try (XSSFWorkbook wb = new XSSFWorkbook();
         ByteArrayOutputStream out = new ByteArrayOutputStream()) {
        Sheet sch = wb.createSheet("Расписание общее");
        Row header = sch.createRow(1);
        header.createCell(2).setCellValue("Дата");
        header.createCell(4).setCellValue("Дисциплина");
        Row data1 = sch.createRow(2);
        data1.createCell(2).setCellValue("2026-01-12 00:00:00");
        // дисциплина пустая
        Row data2 = sch.createRow(3);
        data2.createCell(2).setCellValue("2026-01-13 00:00:00");
        data2.createCell(4).setCellValue("Физ-ра");
        wb.write(out);

        ScheduleParser.Data parsed = new ScheduleParser().parse(new ByteArrayInputStream(out.toByteArray()));
        assertEquals(1, parsed.entries.size());
        assertEquals("Физ-ра", parsed.entries.get(0).getSubject());
    }
}

    @Test
    void handlesAlternativeDateFormats() throws Exception {
        ByteArrayInputStream in = workbookWithSheets(
                new String[][]{{"Дисциплина", "Часы"}},
                new String[][]{
                        {"Дата", "Дисциплина", "Группа"},
                        {"2026-09-15", "Физика", "ИС-1"}
                });
        ScheduleParser.Data data = new ScheduleParser().parse(in);
        assertEquals(LocalDate.of(2026, 9, 15), data.entries.get(0).getDate());
    }
}