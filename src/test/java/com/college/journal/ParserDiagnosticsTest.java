package com.college.journal;

import com.college.journal.model.LxpRow;
import com.college.journal.model.Student;
import com.college.journal.model.Subject;
import com.college.journal.service.parser.*;
import org.junit.jupiter.api.Test;

import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.List;

class ParserDiagnosticsTest {

    private static final Path SAMPLES = Path.of("samples");

    @Test
    void diagnoseParsers() throws Exception {
        System.out.println("=== ContingentParser ===");
        try (InputStream c = new FileInputStream(SAMPLES.resolve("contingent.docx").toFile())) {
            List<Student> students = new ContingentParser().parse(c);
            System.out.println("students: " + students.size());
            students.forEach(s -> System.out.println("  - " + s.getFullName()
                    + (s.getOrderNumber() != null ? " [order " + s.getOrderNumber() + "]" : "")));
        }

        System.out.println("=== ThematicPlanParser ===");
        try (InputStream p = new FileInputStream(SAMPLES.resolve("plans.docx").toFile())) {
            List<Subject> subjects = new ThematicPlanParser().parse(p);
            System.out.println("subjects: " + subjects.size());
            subjects.forEach(s -> {
                int sum = s.getTopics().stream().mapToInt(t -> t.getTotalHours()).sum();
                System.out.println("  - '" + s.getFgosName() + "': topics=" + s.getTopics().size()
                        + ", totalHours=" + sum);
            });
        }

        System.out.println("=== LxpParser ===");
        try (InputStream l = new FileInputStream(SAMPLES.resolve("lxp.xlsx").toFile())) {
            List<LxpRow> rows = new LxpParser().parse(l);
            System.out.println("lxpRows: " + rows.size());
            long distinct = rows.stream().map(LxpRow::getFgosSubject).distinct().count();
            System.out.println("  distinct subjects: " + distinct);
        }
    }
}