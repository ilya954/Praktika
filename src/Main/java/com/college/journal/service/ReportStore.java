package com.college.journal.service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ReportStore {
    private static final ReportStore INSTANCE = new ReportStore();
    private final Map<String, byte[]> store = new ConcurrentHashMap<>();

    public static ReportStore get() { return INSTANCE; }
    public void put(String id, byte[] data) { store.put(id, data); }
    public byte[] get(String id) { return store.get(id); }
    public void remove(String id) { store.remove(id); }
}