package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.entity.Patient;
import com.airtribe.meditrack.util.DataStore;
import com.airtribe.meditrack.util.IdGenerator;
import com.airtribe.meditrack.util.Validator;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class AppointmentService {
    private final DataStore<Appointment> appointmentStore;
    private final PatientService patientService;
    private final DoctorService doctorService;

    public AppointmentService(DataStore<Appointment> appointmentStore,
                              PatientService patientService,
                              DoctorService doctorService) {
        if (appointmentStore == null) {
            throw new IllegalArgumentException("Appointment DataStore cannot be null.");
        }
        if (patientService == null) {
            throw new IllegalArgumentException("PatientService cannot be null.");
        }
        if (doctorService == null) {
            throw new IllegalArgumentException("DoctorService cannot be null.");
        }
        this.appointmentStore = appointmentStore;
        this.patientService = patientService;
        this.doctorService = doctorService;
    }

    public Appointment bookAppointment(String patientId, String doctorId,
                                       LocalDateTime startTime, LocalDateTime endTime,
                                       String reason) {
        Validator.requireNonBlank(patientId, "Patient ID");
        Validator.requireNonBlank(doctorId, "Doctor ID");
        Validator.requireValidTimeRange(startTime, endTime);

        Patient patient = patientService.findById(patientId.trim())
                .orElseThrow(() -> new IllegalArgumentException("Patient not found: " + patientId));
        Doctor doctor = doctorService.findById(doctorId.trim())
                .orElseThrow(() -> new IllegalArgumentException("Doctor not found: " + doctorId));

        if (!doctor.isAvailable()) {
            throw new IllegalStateException("Doctor is currently unavailable: " + doctor.getId());
        }

        if (hasOverlap(doctor.getId(), startTime, endTime)) {
            throw new IllegalStateException("Doctor already has an overlapping appointment in this time window.");
        }

        String appointmentId = IdGenerator.nextAppointmentId();
        String cleanReason = (reason == null || reason.isBlank()) ? "General Consultation" : reason.trim();

        Appointment appointment = new Appointment(
                appointmentId,
                patient.getId(),
                doctor.getId(),
                startTime,
                endTime,
                cleanReason
        );
        appointmentStore.add(appointment);
        return appointment;
    }

    public Optional<Appointment> findById(String appointmentId) {
        if (appointmentId == null || appointmentId.isBlank()) {
            return Optional.empty();
        }
        return appointmentStore.findFirst(a -> appointmentId.trim().equalsIgnoreCase(a.getId()));
    }

    public List<Appointment> getAllAppointments() {
        return appointmentStore.getAll();
    }

    public List<Appointment> findByPatientId(String patientId) {
        if (patientId == null || patientId.isBlank()) {
            return List.of();
        }
        return appointmentStore.filter(a -> patientId.trim().equalsIgnoreCase(a.getPatientId()));
    }

    public List<Appointment> findByDoctorId(String doctorId) {
        if (doctorId == null || doctorId.isBlank()) {
            return List.of();
        }
        return appointmentStore.filter(a -> doctorId.trim().equalsIgnoreCase(a.getDoctorId()));
    }

    public List<Appointment> findByDate(LocalDate date) {
        if (date == null) {
            return List.of();
        }
        return appointmentStore.filter(a -> a.getStartTime() != null
                && a.getStartTime().toLocalDate().equals(date));
    }

    public boolean cancelAppointment(String appointmentId) {
        Optional<Appointment> opt = findById(appointmentId);
        if (opt.isEmpty()) {
            return false;
        }
        opt.get().cancel(); // or setStatus(...) if your Appointment uses a status field/enum
        return true;
    }

    public boolean completeAppointment(String appointmentId) {
        Optional<Appointment> opt = findById(appointmentId);
        if (opt.isEmpty()) {
            return false;
        }
        opt.get().complete(); // or setStatus(...) if your Appointment uses a status field/enum
        return true;
    }

    private boolean hasOverlap(String doctorId, LocalDateTime start, LocalDateTime end) {
        return appointmentStore.getAll().stream()
                .filter(a -> doctorId.equalsIgnoreCase(a.getDoctorId()))
                .filter(a -> !a.isCancelled()) // ignore cancelled slots if you track cancellation
                .anyMatch(a -> start.isBefore(a.getEndTime()) && end.isAfter(a.getStartTime()));
    }
}