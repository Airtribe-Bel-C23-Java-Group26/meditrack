package com.airtribe.meditrack.entity;

import java.time.LocalDateTime;
import java.util.Objects;

/** Common root for all domain entities. IDs and creation timestamps are immutable. */
public abstract class MedicalEntity {
    private final int id;
    private final LocalDateTime createdAt;

    protected MedicalEntity(int id) {
        this(id, LocalDateTime.now());
    }

    protected MedicalEntity(int id, LocalDateTime createdAt) {
        this.id = id;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
    }

    public final int getId() { return id; }
    public final LocalDateTime getCreatedAt() { return createdAt; }
    public abstract String getDisplayName();
    public String getSummary() { return getDisplayName(); }
}
