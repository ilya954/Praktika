package com.college.journal.api;

import com.college.journal.model.CatalogSubject;
import com.college.journal.model.CatalogTeacher;
import com.college.journal.service.CatalogService;
import io.javalin.http.Context;

public class CatalogController {
    private static final CatalogService catalog = CatalogService.get();

    public static void listSubjects(Context ctx) { ctx.json(catalog.listSubjects()); }

    public static void addSubject(Context ctx) {
        ctx.status(201).json(catalog.addSubject(ctx.bodyAsClass(CatalogSubject.class)));
    }

    public static void deleteSubject(Context ctx) {
        catalog.deleteSubject(ctx.pathParam("id"));
        ctx.status(204);
    }

    public static void listTeachers(Context ctx) { ctx.json(catalog.listTeachers()); }

    public static void addTeacher(Context ctx) {
        ctx.status(201).json(catalog.addTeacher(ctx.bodyAsClass(CatalogTeacher.class)));
    }

    public static void deleteTeacher(Context ctx) {
        catalog.deleteTeacher(ctx.pathParam("id"));
        ctx.status(204);
    }
}