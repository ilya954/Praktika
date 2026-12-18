package com.college.journal;

import com.college.journal.model.CatalogSubject;
import com.college.journal.model.CatalogTeacher;
import com.college.journal.service.CatalogService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CatalogServiceTest {

    @Test
    void addAndListSubjects() {
        CatalogService svc = new CatalogService();
        CatalogSubject s = new CatalogSubject();
        s.setFgosName("Математика");
        s.setScheduleName("Математика (ФГОС)");

        CatalogSubject added = svc.addSubject(s);
        assertNotNull(added.getId());
        assertEquals(1, svc.listSubjects().size());
    }

    @Test
    void deleteSubjectRemovesIt() {
        CatalogService svc = new CatalogService();
        CatalogSubject s = svc.addSubject(new CatalogSubject());
        svc.deleteSubject(s.getId());
        assertTrue(svc.listSubjects().isEmpty());
    }

    @Test
    void deleteNonExistentSubjectDoesNotThrow() {
        CatalogService svc = new CatalogService();
        assertDoesNotThrow(() -> svc.deleteSubject("nonexistent"));
    }

    @Test
    void addAndListTeachers() {
        CatalogService svc = new CatalogService();
        CatalogTeacher t = new CatalogTeacher();
        t.setFullName("Иванов И. И.");
        svc.addTeacher(t);
        assertEquals(1, svc.listTeachers().size());
        assertEquals("Иванов И. И.", svc.listTeachers().get(0).getFullName());
    }
}