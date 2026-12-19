package com.airtribe.meditrack.repository;

import com.airtribe.meditrack.entity.Doctor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory implementation of {@link DoctorRepository}.
 *
 * <p>Doctors are kept in insertion order. All operations are synchronized so
 * the repository can safely be shared between threads.</p>
 */
public class InMemoryDoctorRepository implements DoctorRepository {

    private final Map<Integer, Doctor> doctors = new ConcurrentHashMap<>();

    @Override
    public synchronized Doctor addDoctor(Doctor doctor) {
        Objects.requireNonNull(doctor, "doctor must not be null");
        doctors.put(doctor.getId(), doctor);
        return doctor;
    }

    @Override
    public synchronized Doctor updateDoctor(int doctorId, Doctor doctor) {
        Objects.requireNonNull(doctor, "doctor must not be null");
        if (!doctors.containsKey(doctorId)) {
            return null;
        }

        doctor.setId(doctorId);
        doctors.put(doctorId, doctor);
        return doctor;
    }

    @Override
    public synchronized boolean deleteDoctor(int doctorId) {
        return doctors.remove(doctorId) != null;
    }

    @Override
    public synchronized Optional<Doctor> getDoctorById(int doctorId) {
        return Optional.ofNullable(doctors.get(doctorId));
    }

    @Override
    public synchronized List<Doctor> getAllDoctors() {
        return new ArrayList<>(doctors.values());
    }

    @Override
    public synchronized boolean existsById(int doctorId) {
        return doctors.containsKey(doctorId);
    }
}
