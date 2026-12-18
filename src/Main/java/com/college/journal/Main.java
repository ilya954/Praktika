package com.college.journal;

import com.college.journal.api.CatalogController;
import com.college.journal.api.HealthController;
import com.college.journal.api.ReportController;
import com.college.journal.exception.GlobalExceptionHandler;
import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;

public class Main {
    public static void main(String[] args) {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "7000"));

        Javalin app = Javalin.create(config -> {
            config.staticFiles.add(s -> {
                s.hostedPath = "/";
                s.directory = "/public";
                s.location = Location.CLASSPATH;
            });
            config.bundledPlugins.enableCors(cors -> cors.addRule(r -> r.anyHost()));
        });

        app.get("/api/v1/health", HealthController::health);

        app.get("/api/v1/catalog/subjects", CatalogController::listSubjects);
        app.post("/api/v1/catalog/subjects", CatalogController::addSubject);
        app.delete("/api/v1/catalog/subjects/{id}", CatalogController::deleteSubject);

        app.get("/api/v1/catalog/teachers", CatalogController::listTeachers);
        app.post("/api/v1/catalog/teachers", CatalogController::addTeacher);
        app.delete("/api/v1/catalog/teachers/{id}", CatalogController::deleteTeacher);

        app.post("/api/v1/reports/generate", ReportController::generate);
        app.get("/api/v1/reports/{id}/download", ReportController::download);

        GlobalExceptionHandler.register(app);

        app.start(port);
        System.out.println("Journal Studio → http://localhost:" + port);
    }
}