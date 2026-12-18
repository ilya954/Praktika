package com.college.journal.exception;

import io.javalin.Javalin;
import io.javalin.http.Context;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    public static void register(Javalin app) {
        app.exception(FileFormatException.class, (e, ctx) -> {
            log.warn("FileFormatException: {}", e.getMessage());
            respond(ctx, 400, e.getMessage());
        });
        app.exception(ParseException.class, (e, ctx) -> {
            log.warn("ParseException: {}", e.getMessage(), e);
            respond(ctx, 422, e.getMessage());
        });
        app.exception(ReportNotFoundException.class, (e, ctx) -> {
            log.info("ReportNotFoundException: {}", e.getMessage());
            respond(ctx, 404, e.getMessage());
        });
        app.exception(Exception.class, (e, ctx) -> {
            log.error("Unexpected error", e);
            respond(ctx, 500, "Внутренняя ошибка сервера");
        });
    }

    private static void respond(Context ctx, int status, String message) {
        ctx.status(status).json(Map.of("error", message == null ? "Ошибка" : message));
    }
}