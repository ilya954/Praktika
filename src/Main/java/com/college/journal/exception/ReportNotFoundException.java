package com.college.journal.exception;

public class ReportNotFoundException extends RuntimeException {
    public ReportNotFoundException(String id) {
        super("Отчёт не найден: " + id);
    }
}