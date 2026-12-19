package com.airtribe.meditrack.util;

import com.airtribe.meditrack.entity.MedicalEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/** Thread-safe, generic in-memory store keyed by immutable MedicalEntity IDs. */
public class DataStore<T extends MedicalEntity> {
    private final Map<Integer, T> records = new HashMap<>();

    public synchronized void save(int id, T value) {
        if (id <= 0) throw new IllegalArgumentException("Stored entity ID must be positive.");
        if (value == null) throw new IllegalArgumentException("Stored value cannot be null.");
        if (id != value.getId()) throw new IllegalArgumentException("Store key must match entity ID.");
        if (records.containsKey(id)) throw new IllegalArgumentException("Record already exists: " + id);
        records.put(id, value);
    }

    public synchronized void add(T value) { save(value.getId(), value); }

    public synchronized Optional<T> findById(int id) { return Optional.ofNullable(records.get(id)); }

    public synchronized List<T> findAll() { return new ArrayList<>(records.values()); }
    public synchronized List<T> getAll() { return findAll(); }

    public synchronized void update(int id, T value) {
        if (id <= 0) throw new IllegalArgumentException("Stored entity ID must be positive.");
        if (value == null) throw new IllegalArgumentException("Updated value cannot be null.");
        if (id != value.getId()) throw new IllegalArgumentException("Store key must match entity ID.");
        if (!records.containsKey(id)) throw new IllegalArgumentException("Record not found: " + id);
        records.put(id, value);
    }

    public synchronized boolean delete(int id) { return records.remove(id) != null; }
    public synchronized int size() { return records.size(); }
    public synchronized boolean containsId(int id) { return records.containsKey(id); }

    public synchronized Optional<T> findFirst(Predicate<T> predicate) {
        return records.values().stream().filter(predicate).findFirst();
    }

    public synchronized List<T> filter(Predicate<T> predicate) {
        return records.values().stream().filter(predicate).toList();
    }

    public synchronized void clear() { records.clear(); }
}
