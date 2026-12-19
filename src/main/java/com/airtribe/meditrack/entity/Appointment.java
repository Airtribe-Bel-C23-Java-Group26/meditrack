package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.interfaces.Searchable;
import com.airtribe.meditrack.util.DateUtil;

import java.time.LocalDateTime;

public class Appointment extends MedicalEntity implements Searchable<Appointment> {
    public enum Status {
        SCHEDULED,
        COMPLETED,
        CANCELLED
    }

    private String patientId;
    private String doctorId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String reason;
    private Status status;

    public Appointment(String id, String patientId, String doctorId,
                       LocalDateTime startTime, LocalDateTime endTime, String reason) {
        super(id);
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.reason = (reason == null || reason.isBlank()) ? "General Consultation" : reason.trim();
        this.status = Status.SCHEDULED;
    }

    public String getPatientId() {
        return patientId;
    }

    public void setPatientId(String patientId) {
        this.patientId = patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(String doctorId) {
        this.doctorId = doctorId;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public void cancel() {
        if (this.status == Status.COMPLETED) {
            throw new IllegalStateException("Completed appointment cannot be cancelled.");
        }
        this.status = Status.CANCELLED;
    }

    public void complete() {
        if (this.status == Status.CANCELLED) {
            throw new IllegalStateException("Cancelled appointment cannot be completed.");
        }
        this.status = Status.COMPLETED;
    }

    public boolean isCancelled() {
        return this.status == Status.CANCELLED;
    }

    public boolean isCompleted() {
        return this.status == Status.COMPLETED;
    }

    @Override
    public boolean matches(String query) {
        if (query == null || query.isBlank()) {
            return false;
        }
        String q = query.trim();
        return matchesIgnoreCase(getId(), q)
                || matchesIgnoreCase(patientId, q)
                || matchesIgnoreCase(doctorId, q)
                || matchesIgnoreCase(reason, q)
                || (status != null && matchesIgnoreCase(status.name(), q));
    }

    @Override
    public String getSummary() {
        return String.format("Appointment [%s] | Patient: %s | Doctor: %s | %s - %s | %s | %s",
                getId(),
                patientId,
                doctorId,
                DateUtil.formatDateTime(startTime),
                DateUtil.formatTime(endTime != null ? endTime.toLocalTime() : null),
                reason,
                status);
    }
}