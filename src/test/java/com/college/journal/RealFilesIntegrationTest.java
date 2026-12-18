package com.college.journal;

import com.college.journal.service.JournalService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIf("filesExist")
class RealFilesIntegrationTest {

    private static final Path SAMPLES = Path.of("samples");

    static boolean filesExist() {
        return Files.exists(SAMPLES.resolve("contingent.docx"))
                && Files.exists(SAMPLES.resolve("plans.docx"))
                && Files.exists(SAMPLES.resolve("fgos_schedule.xlsx"))
                && Files.exists(SAMPLES.resolve("lxp.xlsx"));
    }

    @Test
    void generatesJournalWithStudentsAndTopics() throws Exception {
        try (InputStream c = new FileInputStream(SAMPLES.resolve("contingent.docx").toFile());
             InputStream p = new FileInputStream(SAMPLES.resolve("plans.docx").toFile());
             InputStream s = new FileInputStream(SAMPLES.resolve("fgos_schedule.xlsx").toFile());
             InputStream l = new FileInputStream(SAMPLES.resolve("lxp.xlsx").toFile())) {

            byte[] result = new JournalService().generate(c, p, s, l, null);
            assertNotNull(result);
            assertTrue(result.length > 10_000, "Файл должен быть непустым");

            try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(result))) {
                boolean hasStudents = false;
                boolean hasTopics = false;
                boolean hasDates = false;

                for (int i = 0; i < wb.getNumberOfSheets(); i++) {
                    String name = wb.getSheetName(i);
                    Sheet sheet = wb.getSheetAt(i);

                    if (name.startsWith("Ж ")) {
                        // Студенты: row 11+ (index 10+) с ФИО в колонке C
                        for (int r = 10; r < Math.min(sheet.getLastRowNum(), 30); r++) {
                            Row row = sheet.getRow(r);
                            if (row == null) continue;
                            Cell cell = row.getCell(2);
                            if (cell != null && cell.getCellType() == CellType.STRING
                                    && !cell.getStringCellValue().isEmpty()) {
                                hasStudents = true;
                                break;
                            }
                        }
                        // Даты: row 10 (index 9), колонка D (index 3) — должна быть дата
                        Row header = sheet.getRow(9);
                        if (header != null) {
                            Cell dateCell = header.getCell(3);
                            if (dateCell != null && dateCell.getCellType() != CellType.BLANK) {
                                hasDates = true;
                            }
                        }
                    } else {
                        // Темы: row 9+ (index 8+) с названием темы в колонке C
                        for (int r = 8; r < Math.min(sheet.getLastRowNum(), 40); r++) {
                            Row row = sheet.getRow(r);
                            if (row == null) continue;
                            Cell cell = row.getCell(2);
                            if (cell != null && cell.getCellType() == CellType.STRING
                                    && !cell.getStringCellValue().isEmpty()
                                    && !cell.getStringCellValue().startsWith("Всего")) {
                                hasTopics = true;
                                break;
                            }
                        }
                    }
                }
                assertTrue(hasStudents, "В журнале должны быть студенты (ФИО в листах «Ж …»)");
                assertTrue(hasTopics, "В журнале должны быть темы (названия тем в листах «<дисциплина>»)");
                assertTrue(hasDates, "В журнале должны быть даты занятий (хотя бы одна)");
            }
        }
    }
}