package com.airtribe.meditrack.util;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public final class IdGenerator {
    private static final Map<String, AtomicInteger> COUNTERS = new ConcurrentHashMap<>();

    private IdGenerator() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated.");
    }

    public static String nextId(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            throw new IllegalArgumentException("ID prefix cannot be null or blank.");
        }
        String normalizedPrefix = prefix.trim().toUpperCase();
        int nextNumber = COUNTERS
                .computeIfAbsent(normalizedPrefix, k -> new AtomicInteger(0))
                .incrementAndGet();
        return normalizedPrefix + "-" + nextNumber;
    }

    public static String nextPatientId() {
        return nextId("PAT");
    }

    public static String nextDoctorId() {
        return nextId("DOC");
    }

    public static String nextAppointmentId() {
        return nextId("APT");
    }

    public static String nextBillId() {
        return nextId("BIL");
    }
}