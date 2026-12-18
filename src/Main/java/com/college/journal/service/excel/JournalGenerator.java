package com.college.journal.service.excel;

import com.college.journal.model.*;
import com.college.journal.service.JournalService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class JournalGenerator {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final int MAX_DATES = 60;

    public byte[] generate(String group, List<Student> students, List<Subject> subjects,
                           List<ScheduleEntry> scheduleEntries, List<LxpRow> lxpRows) throws Exception {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            List<Student> sorted = new ArrayList<>(students);
            sorted.sort(Comparator.comparing(Student::getFullName,
                    Comparator.nullsLast(String::compareToIgnoreCase)));

            List<Student> withOrders = sorted.stream()
                    .filter(s -> s.getOrderNumber() != null)
                    .sorted(Comparator.comparing(Student::getOrderDate,
                            Comparator.nullsLast(Comparator.naturalOrder())))
                    .toList();
            Map<String, Integer> footnoteByFio = new HashMap<>();
            int fn = 1;
            for (Student s : withOrders) footnoteByFio.put(s.getFullName(), fn++);

            for (Subject subject : subjects) {
                String subjNorm = JournalService.normalize(subject.getFgosName());
                List<ScheduleEntry> entries = scheduleEntries.stream()
                        .filter(e -> JournalService.normalize(e.getSubject()).equals(subjNorm))
                        .sorted(Comparator.comparing(ScheduleEntry::getDate,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                        .toList();

                String teacher = entries.stream()
                        .map(ScheduleEntry::getTeacher)
                        .filter(t -> t != null && !t.isBlank())
                        .distinct()
                        .collect(Collectors.joining("/"));

                Map<String, Double> finalGrades = new HashMap<>();
                for (LxpRow r : lxpRows) {
                    if (JournalService.normalize(r.getFgosSubject()).equals(subjNorm)) {
                        String fio = (r.getSurname() + " " + r.getName() + " " + r.getPatronymic()).trim();
                        finalGrades.put(fio, r.getScore());
                    }
                }

                List<LocalDate> dates = entries.stream()
                        .map(ScheduleEntry::getDate)
                        .filter(d -> d != null)
                        .limit(MAX_DATES)
                        .toList();

                String attName = safeName("Ж " + subject.getFgosName());
                createAttendanceSheet(wb, attName, subject, sorted, dates, finalGrades,
                        footnoteByFio, teacher, withOrders);

                String lessName = safeName(subject.getFgosName());
                createLessonSheet(wb, lessName, attName, subject, entries, teacher);
            }
            wb.write(out);
            return out.toByteArray();
        }
    }

    private void createAttendanceSheet(Workbook wb, String sheetName, Subject subject,
                                        List<Student> students, List<LocalDate> dates,
                                        Map<String, Double> finalGrades,
                                        Map<String, Integer> footnoteByFio,
                                        String teacher, List<Student> withOrders) {
        Sheet sheet = wb.createSheet(sheetName);
        CellStyle dateStyle = dateStyle(wb);

        // Даты: 3 .. (2+dates.size()); «Экзамен/Зачет»: 3+dates.size(); «Итоговая оценка»: 4+dates.size()
        int examCol = 3 + dates.size();
        int gradeCol = 4 + dates.size();

        Row r2 = sheet.createRow(1);
        r2.createCell(1).setCellValue("ЖУРНАЛ УЧЕТА ПОСЕЩАЕМОСТИ И УЧЕБНЫХ ЗАНЯТИЙ");

        Row r5 = sheet.createRow(4);
        r5.createCell(2).setCellValue("Наименование программы");
        r5.createCell(3).setCellValue(subject.getFgosName());

        Row r7 = sheet.createRow(6);
        r7.createCell(2).setCellValue("Преподаватель");
        r7.createCell(3).setCellValue(teacher);

        Row r9 = sheet.createRow(8);
        r9.createCell(2).setCellValue("Дата проведения занятия");
        r9.createCell(gradeCol).setCellValue("Итоговая оценка");

        Row r10 = sheet.createRow(9);
        r10.createCell(1).setCellValue("№ п\\п");
        r10.createCell(2).setCellValue("Фамилия Имя Отчество\n(полностью)");
        for (int i = 0; i < dates.size(); i++) {
            Cell c = r10.createCell(3 + i);
            c.setCellValue(dates.get(i).atStartOfDay());
            c.setCellStyle(dateStyle);
        }
        r10.createCell(examCol).setCellValue("Экзамен / Зачет / Контрольная работа");

        int rowNum = 10;
        for (int i = 0; i < students.size(); i++) {
            Student s = students.get(i);
            Row row = sheet.createRow(rowNum++);
            row.createCell(1).setCellValue(i + 1);

            String fio = s.getFullName();
            Integer fnIdx = footnoteByFio.get(fio);
            row.createCell(2).setCellValue(fnIdx != null ? fio + " " + fnIdx : fio);

            Double grade = finalGrades.get(fio);
            if (grade != null && grade > 0) {
                row.createCell(gradeCol).setCellValue(grade);
            }

            if (s.getOrderDate() != null) {
                for (int j = 0; j < dates.size(); j++) {
                    if (dates.get(j).isAfter(s.getOrderDate())) {
                        row.createCell(3 + j).setCellValue("н/а");
                    }
                }
            }
        }

        Row sigRow = sheet.createRow(25);
        sigRow.createCell(4).setCellValue("Подпись педагога");
        sigRow.createCell(15).setCellValue("/");
        sigRow.createCell(16).setCellFormula("D7");

        int fnRow = 28;
        int fnIdxOut = 1;
        for (Student s : withOrders) {
            Row r = sheet.createRow(fnRow++);
            r.createCell(1).setCellValue(fnIdxOut++);
            r.createCell(2).setCellValue(formatOrderFootnote(s));
        }
    }

    private void createLessonSheet(Workbook wb, String sheetName, String attSheetName,
                                   Subject subject, List<ScheduleEntry> entries, String teacher) {
        Sheet sheet = wb.createSheet(sheetName);
        CellStyle dateStyle = dateStyle(wb);

        Row r4 = sheet.createRow(3);
        r4.createCell(1).setCellValue("Дисциплина");
        r4.createCell(2).setCellFormula("'" + attSheetName + "'!D5");

        Row r6 = sheet.createRow(5);
        r6.createCell(1).setCellValue("Преподаватель");
        r6.createCell(2).setCellFormula("'" + attSheetName + "'!D7");

        Row r8 = sheet.createRow(7);
        r8.createCell(1).setCellValue("Дата проведения занятия");
        r8.createCell(2).setCellValue("Наименование темы занятия");
        r8.createCell(3).setCellValue("Кол-во учебных часов");

        int rowNum = 8;
        int dateIdx = 0;
        for (Topic topic : subject.getTopics()) {
            int pairs = topic.getTotalHours() / 2;
            for (int p = 0; p < pairs; p++) {
                Row row = sheet.createRow(rowNum++);
                LocalDate d = dateIdx < entries.size() ? entries.get(dateIdx).getDate() : null;
                if (d != null) {
                    Cell c = row.createCell(1);
                    c.setCellValue(d.atStartOfDay());
                    c.setCellStyle(dateStyle);
                }
                row.createCell(2).setCellValue(topic.getName());
                row.createCell(3).setCellValue(2);
                dateIdx++;
            }
        }

        Row totalRow = sheet.createRow(rowNum + 1);
        totalRow.createCell(2).setCellValue("Всего кол-во часов:");
        totalRow.createCell(3).setCellFormula("SUM(D9:D" + rowNum + ")");

        Row sigRow = sheet.createRow(rowNum + 4);
        sigRow.createCell(1).setCellValue("Подпись педагога");
        sigRow.createCell(3).setCellFormula("C6");
    }

    private CellStyle dateStyle(Workbook wb) {
        CellStyle cs = wb.createCellStyle();
        cs.setDataFormat(wb.getCreationHelper().createDataFormat()
                .getFormat("yyyy-mm-dd hh:mm:ss"));
        return cs;
    }

    private String formatOrderFootnote(Student s) {
        String type = s.getOrderType() != null ? s.getOrderType() : "";
        String prefix = switch (type) {
            case "перевод" -> "Приказ о переводе";
            case "отчислен" -> "Приказ об отчислении";
            case "академ" -> "Приказ об уходе в академический отпуск";
            default -> "Приказ";
        };
        String number = s.getOrderNumber() != null ? "№ " + s.getOrderNumber() : "";
        String date = s.getOrderDate() != null ? "от " + s.getOrderDate().format(DATE_FMT) : "";
        return (prefix + " " + number + " " + date).trim();
    }

    private String safeName(String name) {
        String s = name.replaceAll("[\\\\/:*?\\[\\]]", " ").trim();
        if (s.length() > 31) s = s.substring(0, 31).trim();
        return s.isEmpty() ? "Sheet" : s;
    }
}