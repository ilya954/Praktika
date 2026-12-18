package com.college.journal.service;

import com.college.journal.model.CatalogSubject;
import com.college.journal.model.CatalogTeacher;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class CatalogService {
    private static final CatalogService INSTANCE = new CatalogService();
    private final Map<String, CatalogSubject> subjects = new ConcurrentHashMap<>();
    private final Map<String, CatalogTeacher> teachers = new ConcurrentHashMap<>();

    public static CatalogService get() { return INSTANCE; }

    public List<CatalogSubject> listSubjects() { return new ArrayList<>(subjects.values()); }

    public CatalogSubject addSubject(CatalogSubject s) {
        if (s.getId() == null || s.getId().isEmpty()) s.setId(UUID.randomUUID().toString());
        subjects.put(s.getId(), s);
        return s;
    }

    public void deleteSubject(String id) { subjects.remove(id); }

    public List<CatalogTeacher> listTeachers() { return new ArrayList<>(teachers.values()); }

    public CatalogTeacher addTeacher(CatalogTeacher t) {
        if (t.getId() == null || t.getId().isEmpty()) t.setId(UUID.randomUUID().toString());
        teachers.put(t.getId(), t);
        return t;
    }

    public void deleteTeacher(String id) { teachers.remove(id); }
}