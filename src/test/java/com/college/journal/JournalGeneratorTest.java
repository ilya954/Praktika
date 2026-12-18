package com.college.journal;

import com.college.journal.model.*;
import com.college.journal.service.excel.JournalGenerator;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JournalGeneratorTest {

    @Test
    void generatesExpectedSheetNamesAndStructure() throws Exception {
        Student s = new Student();
        s.setFullName("Иванов Иван Иванович");

        Topic t = new Topic();
        t.setName("Тема 1. Введение");
        t.setTotalHours(4);

        Subject subj = new Subject();
        subj.setFgosName("ОГСЭ.03 Психология общения");
        subj.setTopics(List.of(t));

        ScheduleEntry e1 = new ScheduleEntry();
        e1.setDate(LocalDate.of(2026, 1, 16));
        e1.setSubject("Психология общения");
        e1.setGroup("2ВР-1");
        e1.setTeacher("Курицына");

        ScheduleEntry e2 = new ScheduleEntry();
        e2.setDate(LocalDate.of(2026, 1, 23));
        e2.setSubject("Психология общения");
        e2.setGroup("2ВР-1");
        e2.setTeacher("Курицына");

        LxpRow lr = new LxpRow();
        lr.setSurname("Иванов");
        lr.setName("Иван");
        lr.setPatronymic("Иванович");
        lr.setFgosSubject("ОГСЭ.03 Психология общения");
        lr.setScore(4);

        byte[] result = new JournalGenerator().generate(
                "2Р1-НН-9.24", List.of(s), List.of(subj),
                List.of(e1, e2), List.of(lr));

        assertNotNull(result);
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(result))) {
            assertTrue(wb.getSheetName(0).startsWith("Ж "));
            assertNotNull(wb.getSheet("Ж ОГСЭ.03 Психология общения"));
            assertNotNull(wb.getSheet("ОГСЭ.03 Психология общения"));
        }
    }

    @Test
    void writesOrderFootnoteForStudentsWithOrder() throws Exception {
        Student s = new Student();
        s.setFullName("Верещагин Пантелеймон Прокофьевич");
        s.setOrderNumber("202604/01/2-ФНН");
        s.setOrderDate(LocalDate.of(2026, 4, 1));
        s.setOrderType("перевод");

        Subject subj = new Subject();
        subj.setFgosName("Психология");

        byte[] result = new JournalGenerator().generate(
                "2Р1-НН-9.24", List.of(s), List.of(subj), List.of(), List.of());

        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(result))) {
            Sheet att = wb.getSheetAt(0);
            // Ищем строку со сноской
            boolean found = false;
            for (int i = 0; i <= att.getLastRowNum(); i++) {
                Row r = att.getRow(i);
                if (r == null) continue;
                Cell c = r.getCell(2);
                if (c != null && c.getStringCellValue().contains("202604/01/2-ФНН")) {
                    found = true;
                    break;
                }
            }
            assertTrue(found, "Сноска с номером приказа должна быть в листе");
        }
    }
}