package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.interfaces.Searchable;
import com.airtribe.meditrack.util.DateUtil;

import java.time.LocalDateTime;

/** Appointment holds Patient and Doctor references and supports a deep clone. */
public class Appointment extends MedicalEntity implements Searchable<Appointment>, Cloneable {
    private Patient patient;
    private Doctor doctor;
    private LocalDateTime appointmentDateTime;
    private LocalDateTime endTime;
    private AppointmentStatus status;
    private String reason;

    public Appointment(int id, Patient patient, Doctor doctor,
                       LocalDateTime appointmentDateTime, LocalDateTime endTime, String reason) {
        super(id);
        if (patient == null || doctor == null) throw new IllegalArgumentException("Patient and Doctor are required.");
        if (appointmentDateTime == null || endTime == null || !endTime.isAfter(appointmentDateTime))
            throw new IllegalArgumentException("Appointment time range is invalid.");
        this.patient = patient;
        this.doctor = doctor;
        this.appointmentDateTime = appointmentDateTime;
        this.endTime = endTime;
        this.reason = reason == null || reason.isBlank() ? "General Consultation" : reason.trim();
        this.status = AppointmentStatus.PENDING;
    }

    public Patient getPatient() { return patient; }
    public Doctor getDoctor() { return doctor; }
    public int getPatientId() { return patient.getId(); }
    public int getDoctorId() { return doctor.getId(); }
    public LocalDateTime getAppointmentDateTime() { return appointmentDateTime; }
    public LocalDateTime getStartTime() { return appointmentDateTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public AppointmentStatus getStatus() { return status; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason == null ? "" : reason.trim(); }

    public void confirm() {
        if (status == AppointmentStatus.CANCELLED)
            throw new IllegalStateException("Cancelled appointment cannot be confirmed.");
        status = AppointmentStatus.CONFIRMED;
    }

    public void cancel() {
        if (status == AppointmentStatus.COMPLETED)
            throw new IllegalStateException("Completed appointment cannot be cancelled.");
        if (status == AppointmentStatus.CANCELLED) return;
        status = AppointmentStatus.CANCELLED;
    }

    public void complete() {
        if (status == AppointmentStatus.CANCELLED)
            throw new IllegalStateException("Cancelled appointment cannot be completed.");
        if (status == AppointmentStatus.PENDING)
            throw new IllegalStateException("Only a confirmed appointment can be completed.");
        status = AppointmentStatus.COMPLETED;
    }

    public boolean isCancelled() { return status == AppointmentStatus.CANCELLED; }
    public boolean isCompleted() { return status == AppointmentStatus.COMPLETED; }

    @Override
    public Appointment clone() {
        try {
            Appointment copy = (Appointment) super.clone();
            copy.patient = patient.clone();
            copy.doctor = doctor.copy();
            // LocalDateTime and AppointmentStatus are immutable and can safely be shared.
            return copy;
        } catch (CloneNotSupportedException ex) {
            throw new AssertionError("Appointment clone failed.", ex);
        }
    }

    @Override
    public String getDisplayName() { return "Appointment #" + getId(); }

    @Override
    public String getSummary() {
        return String.format("Appointment #%d | %s with %s | %s - %s | %s | %s",
                getId(), patient.getName(), doctor.getDisplayName(),
                DateUtil.formatDateTime(appointmentDateTime), DateUtil.formatDateTime(endTime),
                reason, status);
    }

    @Override
    public boolean matches(String query) {
        if (query == null || query.isBlank()) return false;
        String q = query.trim();
        return String.valueOf(getId()).contains(q)
                || String.valueOf(getPatientId()).contains(q)
                || String.valueOf(getDoctorId()).contains(q)
                || (reason != null && reason.toLowerCase().contains(q.toLowerCase()))
                || status.name().equalsIgnoreCase(q);
    }

    @Override
    public String toString() { return getSummary(); }
}
