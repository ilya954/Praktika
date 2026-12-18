package com.college.journal;

import com.college.journal.model.Subject;
import com.college.journal.service.parser.ThematicPlanParser;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ThematicPlanParserTest {

    private byte[] buildDoc(String disciplineTitle, String[][] tableRows) throws Exception {
        try (XWPFDocument doc = new XWPFDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            doc.createParagraph().createRun().setText(
                    "Тематический план и содержание учебной дисциплины " + disciplineTitle);
            XWPFTable table = doc.createTable(tableRows.length, tableRows[0].length);
            for (int i = 0; i < tableRows.length; i++) {
                for (int j = 0; j < tableRows[i].length; j++) {
                    table.getRow(i).getCell(j).setText(tableRows[i][j]);
                }
            }
            doc.write(out);
            return out.toByteArray();
        }
    }

    @Test
    void parsesSimpleTableWithTopics() throws Exception {
        byte[] doc = buildDoc("Математика", new String[][]{
                {"Наименование разделов и тем", "Содержание", "Объем часов"},
                {"Тема 1. Пределы", "Содержание учебного материала", "4"},
                {"Тема 2. Производные", "Содержание учебного материала", "6"}
        });
        List<Subject> subjects = new ThematicPlanParser()
                .parse(new ByteArrayInputStream(doc));
        assertEquals(1, subjects.size());
        assertEquals("Математика", subjects.get(0).getFgosName());
        assertEquals(2, subjects.get(0).getTopics().size());
        assertEquals(4, subjects.get(0).getTopics().get(0).getTotalHours());
        assertEquals(6, subjects.get(0).getTopics().get(1).getTotalHours());
    }

    @Test
    void sumsSubRowsIntoOneTopic() throws Exception {
        byte[] doc = buildDoc("Физика", new String[][]{
                {"Наименование разделов и тем", "Содержание", "Объем часов"},
                {"Тема 1. Кинематика", "Содержание учебного материала", "4"},
                {"", "Практические занятия", "2"},
                {"", "Лабораторная работа", "2"}
        });
        List<Subject> subjects = new ThematicPlanParser()
                .parse(new ByteArrayInputStream(doc));
        assertEquals(1, subjects.size());
        assertEquals(1, subjects.get(0).getTopics().size());
        assertEquals(8, subjects.get(0).getTopics().get(0).getTotalHours());
    }

    @Test
    void parsesMultipleDisciplines() throws Exception {
        try (XWPFDocument doc = new XWPFDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            doc.createParagraph().createRun().setText(
                    "Тематический план и содержание учебной дисциплины Математика");
            XWPFTable t1 = doc.createTable(2, 3);
            t1.getRow(0).getCell(0).setText("Наименование разделов и тем");
            t1.getRow(0).getCell(1).setText("Содержание");
            t1.getRow(0).getCell(2).setText("Объем часов");
            t1.getRow(1).getCell(0).setText("Тема 1. Пределы");
            t1.getRow(1).getCell(1).setText("Содержание учебного материала");
            t1.getRow(1).getCell(2).setText("4");

            doc.createParagraph().createRun().setText(
                    "Тематический план и содержание учебной дисциплины Физика");
            XWPFTable t2 = doc.createTable(2, 3);
            t2.getRow(0).getCell(0).setText("Наименование разделов и тем");
            t2.getRow(0).getCell(1).setText("Содержание");
            t2.getRow(0).getCell(2).setText("Объем часов");
            t2.getRow(1).getCell(0).setText("Тема 1. Кинематика");
            t2.getRow(1).getCell(1).setText("Содержание учебного материала");
            t2.getRow(1).getCell(2).setText("6");

            doc.write(out);
            List<Subject> subjects = new ThematicPlanParser()
                    .parse(new ByteArrayInputStream(out.toByteArray()));
            assertEquals(2, subjects.size());
            assertEquals("Математика", subjects.get(0).getFgosName());
            assertEquals("Физика", subjects.get(1).getFgosName());
        }
    }

    @Test
    void skipsAttestationRows() throws Exception {
        byte[] doc = buildDoc("Химия", new String[][]{
                {"Наименование разделов и тем", "Содержание", "Объем часов"},
                {"Тема 1. Органика", "Содержание учебного материала", "4"},
                {"", "Контрольная работа", "2"},
                {"", "Итого", "6"}
        });
        List<Subject> subjects = new ThematicPlanParser()
                .parse(new ByteArrayInputStream(doc));
        assertEquals(1, subjects.size());
        assertEquals(1, subjects.get(0).getTopics().size());
        assertEquals(4, subjects.get(0).getTopics().get(0).getTotalHours());
    }
}