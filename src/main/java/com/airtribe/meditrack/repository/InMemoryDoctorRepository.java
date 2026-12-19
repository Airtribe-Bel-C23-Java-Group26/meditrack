package com.airtribe.meditrack.repository;

import com.airtribe.meditrack.entity.Doctor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import com.airtribe.meditrack.util.DataStore;

/**
 * In-memory implementation of {@link DoctorRepository}.
 *
 * <p>Doctors are kept in insertion order. All operations are synchronized so
 * the repository can safely be shared between threads.</p>
 */
public class InMemoryDoctorRepository implements DoctorRepository {

    private final DataStore<Doctor> doctors = new DataStore<>();

    @Override
    public synchronized Doctor addDoctor(Doctor doctor) {
        Objects.requireNonNull(doctor, "doctor must not be null");
        doctors.add(doctor);
        return doctor;
    }

    @Override
    public synchronized Doctor updateDoctor(int doctorId, Doctor doctor) {
        Objects.requireNonNull(doctor, "doctor must not be null");
        if (!doctors.containsId(doctorId)) {
            return null;
        }

        Doctor existing = doctors.findById(doctorId).orElseThrow();
        existing.updateDetailsFrom(doctor);
        doctors.update(doctorId, existing);
        return existing;
    }

    @Override
    public synchronized boolean deleteDoctor(int doctorId) {
        return doctors.delete(doctorId);
    }

    @Override
    public synchronized Optional<Doctor> getDoctorById(int doctorId) {
        return doctors.findById(doctorId);
    }

    @Override
    public synchronized List<Doctor> getAllDoctors() {
        return doctors.findAll();
    }

    @Override
    public synchronized boolean existsById(int doctorId) {
        return doctors.containsId(doctorId);
    }
}
