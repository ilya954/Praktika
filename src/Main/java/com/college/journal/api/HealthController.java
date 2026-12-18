package com.college.journal.api;

import io.javalin.http.Context;
import java.util.Map;

public class HealthController {
    public static void health(Context ctx) {
        ctx.json(Map.of("status", "UP", "service", "journal-studio", "version", "1.0.0"));
    }
}