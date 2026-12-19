package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.enums.AppointmentStatus;
import java.time.LocalDateTime;

public class Appointment extends MedicalEntity implements Cloneable {
    private Patient patient;
    private Doctor doctor;
    private LocalDateTime appointmentDateTime;
    private AppointmentStatus status;
    private String notes;

    public Appointment(String id, Patient patient, Doctor doctor, LocalDateTime appointmentDateTime, String notes) {
        super(id);
        this.patient = patient;
        this.doctor = doctor;
        this.appointmentDateTime = appointmentDateTime;
        this.status = AppointmentStatus.PENDING;
        this.notes = notes;
    }

    public Patient getPatient() {
        return patient;
    }

    public void setPatient(Patient patient) {
        this.patient = patient;
    }

    public Doctor getDoctor() {
        return doctor;
    }

    public void setDoctor(Doctor doctor) {
        this.doctor = doctor;
    }

    public LocalDateTime getAppointmentDateTime() {
        return appointmentDateTime;
    }

    public void setAppointmentDateTime(LocalDateTime appointmentDateTime) {
        this.appointmentDateTime = appointmentDateTime;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public void setStatus(AppointmentStatus status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    @Override
    public Appointment clone() {
        try {
            Appointment copy = (Appointment) super.clone();
            if (this.patient != null) {
                copy.patient = this.patient.clone();
            }
            // Note: Doctor is typically a shared reference in a clinic/hospital,
            // or can be left/copied depending on isolation needs.
            return copy;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError("Cloning failed for Appointment: " + getId(), e);
        }
    }

    @Override
    public String getSummary() {
        String patientName = patient != null ? patient.getName() : "Unknown";
        String doctorName = doctor != null ? doctor.getName() : "Unknown";
        return String.format("Appt [%s] | %s with Dr. %s | %s | Status: %s",
                getId(), patientName, doctorName, appointmentDateTime, status);
    }
}