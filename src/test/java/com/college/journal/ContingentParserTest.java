package com.college.journal;

import com.college.journal.model.Student;
import com.college.journal.service.parser.ContingentParser;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ContingentParserTest {

    private ByteArrayInputStream docxWithTable(String[][] rows) throws Exception {
        try (XWPFDocument doc = new XWPFDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            XWPFTable table = doc.createTable(rows.length, 2);
            for (int i = 0; i < rows.length; i++) {
                table.getRow(i).getCell(0).setText(rows[i][0]);
                table.getRow(i).getCell(1).setText(rows[i].length > 1 ? rows[i][1] : "");
            }
            doc.write(out);
            return new ByteArrayInputStream(out.toByteArray());
        }
    }

    @Test
    void parsesStudentsFromTable() throws Exception {
        ByteArrayInputStream in = docxWithTable(new String[][]{
                {"ФИО", "Примечание"},
                {"Иванов Иван Иванович", ""},
                {"Петров Пётр Петрович", "перевод, приказ № 45 от 15.10.2026"}
        });
        List<Student> students = new ContingentParser().parse(in);
        assertEquals(2, students.size());
        assertEquals("Иванов Иван Иванович", students.get(0).getFullName());
        assertNull(students.get(0).getOrderDate());
        assertEquals("Петров Пётр Петрович", students.get(1).getFullName());
        assertEquals("45", students.get(1).getOrderNumber());
        assertEquals(LocalDate.of(2026, 10, 15), students.get(1).getOrderDate());
        assertEquals("перевод", students.get(1).getOrderType());
    }
	
	@Test
void parsesNumberedListFromRealFile() throws Exception {
    try (XWPFDocument doc = new XWPFDocument();
         ByteArrayOutputStream out = new ByteArrayOutputStream()) {
        doc.createParagraph().createRun().setText("2 семестр 25-26");
        doc.createParagraph().createRun().setText("Группа для журнала: 2Р1-НН-9.24 - 2 курс на базе 9 класса");
        doc.createParagraph().createRun().setText("1. Бессонов Лаврентий Дорофеевич");
        doc.createParagraph().createRun().setText("2. Верещагин Пантелеймон Прокофьевич - приказ о переводе №");
        doc.createParagraph().createRun().setText("202604/01/2-ФНН от 01.04.2026 (из группы!)");
        doc.createParagraph().createRun().setText("3. Ветошкин Демид Фаддеевич");
        doc.createParagraph().createRun().setText("13.Суходоев Тихон Платонович - АО с 16.04.2026 Приказ №");
        doc.createParagraph().createRun().setText("202604/16/1-НН ОТ 16.04.2026");
        doc.write(out);

        List<Student> students = new ContingentParser().parse(new ByteArrayInputStream(out.toByteArray()));
        assertEquals(4, students.size());
        assertEquals("Бессонов Лаврентий Дорофеевич", students.get(0).getFullName());
        assertEquals("Верещагин Пантелеймон Прокофьевич", students.get(1).getFullName());
        assertEquals("202604/01/2-ФНН", students.get(1).getOrderNumber());
        assertEquals(LocalDate.of(2026, 4, 1), students.get(1).getOrderDate());
        assertEquals("перевод", students.get(1).getOrderType());
        assertEquals("академ", students.get(3).getOrderType());
    }
}

@Test
void extractsGroupFromHeader() throws Exception {
    try (XWPFDocument doc = new XWPFDocument();
         ByteArrayOutputStream out = new ByteArrayOutputStream()) {
        doc.createParagraph().createRun().setText("Группа для журнала: 2Р1-НН-9.24 - 2 курс на базе 9 класса");
        doc.write(out);

        String group = new ContingentParser().extractGroup(new ByteArrayInputStream(out.toByteArray()));
        assertEquals("2Р1-НН-9.24", group);
    }
}

@Test
void skipsHeaderLines() throws Exception {
    try (XWPFDocument doc = new XWPFDocument();
         ByteArrayOutputStream out = new ByteArrayOutputStream()) {
        doc.createParagraph().createRun().setText("2 семестр 25-26");
        doc.createParagraph().createRun().setText("Учебный год 2025-2026");
        doc.createParagraph().createRun().setText("1. Иванов Иван Иванович");
        doc.write(out);

        List<Student> students = new ContingentParser().parse(new ByteArrayInputStream(out.toByteArray()));
        assertEquals(1, students.size());
    }
}

    @Test
    void emptyDocumentReturnsEmptyList() throws Exception {
        try (XWPFDocument doc = new XWPFDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            doc.createParagraph().createRun().setText("");
            doc.write(out);
            List<Student> students = new ContingentParser().parse(new ByteArrayInputStream(out.toByteArray()));
            assertTrue(students.isEmpty());
        }
    }

    @Test
    void recognizesExpelledOrder() throws Exception {
        ByteArrayInputStream in = docxWithTable(new String[][]{
                {"Сидоров Сидор Сидорович", "отчислен, приказ № 78 от 01.11.2026"}
        });
        List<Student> students = new ContingentParser().parse(in);
        assertEquals(1, students.size());
        assertEquals("отчислен", students.get(0).getOrderType());
    }
}