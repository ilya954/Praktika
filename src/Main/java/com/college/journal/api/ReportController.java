package com.college.journal.api;

import com.college.journal.exception.FileFormatException;
import com.college.journal.exception.ParseException;
import com.college.journal.exception.ReportNotFoundException;
import com.college.journal.service.JournalService;
import com.college.journal.service.ReportStore;
import io.javalin.http.Context;
import io.javalin.http.UploadedFile;

import java.util.Map;
import java.util.UUID;

public class ReportController {

    public static void generate(Context ctx) {
        UploadedFile c = ctx.uploadedFile("contingent");
        UploadedFile p = ctx.uploadedFile("plans");
        UploadedFile s = ctx.uploadedFile("schedule");
        UploadedFile l = ctx.uploadedFile("lxp");

        if (c == null || p == null || s == null || l == null) {
            throw new FileFormatException("Требуются 4 файла: contingent, plans, schedule, lxp");
        }

        try {
            byte[] bytes = new JournalService().generate(
                    c.content(), p.content(), s.content(), l.content(), ctx.formParam("group"));
            String id = UUID.randomUUID().toString();
            ReportStore.get().put(id, bytes);
            ctx.json(Map.of("reportId", id, "downloadUrl", "/api/v1/reports/" + id + "/download"));
        } catch (FileFormatException | ParseException e) {
            throw e;
        } catch (Exception e) {
            throw new ParseException("Не удалось обработать файлы: " + e.getMessage(), e);
        }
    }

    public static void download(Context ctx) {
        String id = ctx.pathParam("id");
        byte[] bytes = ReportStore.get().get(id);
        if (bytes == null) throw new ReportNotFoundException(id);

        ctx.header("Content-Type", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        ctx.header("Content-Disposition", "attachment; filename=\"journal.xlsx\"");
        ctx.result(bytes);
    }
}