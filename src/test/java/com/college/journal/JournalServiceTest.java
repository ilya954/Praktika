package com.college.journal;

import com.college.journal.service.JournalService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class JournalServiceTest {

    @Test
    void generatesWorkbookFromRealFormatFiles() throws Exception {
        byte[] contingent = contingentDocx();
        byte[] plans = plansDocx();
        byte[] schedule = scheduleXlsx();
        byte[] lxp = lxpXlsx();

        byte[] result = new JournalService().generate(
                new ByteArrayInputStream(contingent),
                new ByteArrayInputStream(plans),
                new ByteArrayInputStream(schedule),
                new ByteArrayInputStream(lxp),
                null);  // группа из contingent

        assertNotNull(result);
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(result))) {
            assertTrue(wb.getNumberOfSheets() >= 2);
            boolean foundAtt = false;
            for (int i = 0; i < wb.getNumberOfSheets(); i++) {
                if (wb.getSheetName(i).startsWith("Ж ")) { foundAtt = true; break; }
            }
            assertTrue(foundAtt, "Должен быть хотя бы один лист «Ж <дисциплина>»");
        }
    }

    private byte[] contingentDocx() throws Exception {
        try (XWPFDocument doc = new XWPFDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            doc.createParagraph().createRun().setText(
                    "Группа для журнала: 2Р1-НН-9.24 - 2 курс на базе 9 класса");
            doc.createParagraph().createRun().setText("1. Иванов Иван Иванович");
            doc.write(out);
            return out.toByteArray();
        }
    }

    private byte[] plansDocx() throws Exception {
        try (XWPFDocument doc = new XWPFDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            doc.createParagraph().createRun().setText(
                    "Тематический план и содержание учебной дисциплины Психология");
            doc.createParagraph().createRun().setText("Тема 1. Введение");
            doc.createParagraph().createRun().setText("Содержание учебного материала");
            doc.createParagraph().createRun().setText("4");
            doc.write(out);
            return out.toByteArray();
        }
    }

    private byte[] scheduleXlsx() throws Exception {
        try (XSSFWorkbook wb = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet cur = wb.createSheet("Уч планы");
            Row r3 = cur.createRow(2);
            r3.createCell(0).setCellValue("Дисциплина");
            r3.createCell(1).setCellValue("Часы");
            Row r4 = cur.createRow(3);
            r4.createCell(0).setCellValue("Психология");
            r4.createCell(1).setCellValue("44");

            Sheet sch = wb.createSheet("Расписание общее");
            sch.createRow(0).createCell(4).setCellValue("2ВР-1");
            Row header = sch.createRow(1);
            header.createCell(2).setCellValue("Дата");
            header.createCell(3).setCellValue("Время");
            header.createCell(4).setCellValue("Дисциплина");
            header.createCell(5).setCellValue("Кабинет");
            header.createCell(6).setCellValue("Преподаватель");
            Row data = sch.createRow(2);
            data.createCell(2).setCellValue("2026-01-16 00:00:00");
            data.createCell(4).setCellValue("Психология");
            data.createCell(6).setCellValue("Курицына");
            wb.write(out);
            return out.toByteArray();
        }
    }

    private byte[] lxpXlsx() throws Exception {
        try (XSSFWorkbook wb = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Отчет");
            Row h = sheet.createRow(0);
            String[] headers = {"Фамилия студента", "Имя студента", "Отчество студента",
                    "Группа", "Группа ФГОС", "Название дисциплины LXP",
                    "Дисциплина ФГОС", "Конечные баллы (5-зн система)"};
            for (int i = 0; i < headers.length; i++) h.createCell(i).setCellValue(headers[i]);
            Row r = sheet.createRow(1);
            r.createCell(0).setCellValue("Иванов");
            r.createCell(1).setCellValue("Иван");
            r.createCell(2).setCellValue("Иванович");
            r.createCell(3).setCellValue("2ВР/24");
            r.createCell(4).setCellValue("2Р1-НН-9.24");
            r.createCell(5).setCellValue("Психология (LXP)");
            r.createCell(6).setCellValue("Психология");
            r.createCell(7).setCellValue("4");
            wb.write(out);
            return out.toByteArray();
        }
    }
}