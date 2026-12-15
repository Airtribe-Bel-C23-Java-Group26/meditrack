package com.airtribe.meditrack.repository;

import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.entity.Specialization;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Persistence abstraction for {@link Doctor} entities.
 *
 * <p>Implementations are swappable (for example {@link InMemoryDoctorRepository}
 * and {@link CsvDoctorRepository}) so that the service layer does not depend on
 * a particular storage mechanism.</p>
 */
public interface DoctorRepository {

    /**
     * Stores a doctor.
     *
     * @param doctor the doctor to store
     * @return the stored doctor
     */
    Doctor addDoctor(Doctor doctor);

    /**
     * Replaces the doctor with the given id.
     *
     * @param doctorId the id of the doctor to replace
     * @param doctor   the new doctor data
     * @return the updated doctor, or {@code null} if no doctor has that id
     */
    Doctor updateDoctor(int doctorId, Doctor doctor);

    /**
     * Deletes the doctor with the given id.
     *
     * @param doctorId the id of the doctor to delete
     * @return {@code true} if a doctor was deleted, {@code false} otherwise
     */
    boolean deleteDoctor(int doctorId);

    /**
     * Finds a doctor by id.
     *
     * @param doctorId the id to look up
     * @return the matching doctor, or an empty optional when none exists
     */
    Optional<Doctor> getDoctorById(int doctorId);

    /**
     * Returns every stored doctor.
     *
     * @return a snapshot of all doctors
     */
    List<Doctor> getAllDoctors();

    /**
     * Returns {@code true} when a doctor with the given id exists.
     *
     * @param doctorId the id to check
     * @return whether the doctor exists
     */
    boolean existsById(int doctorId);

    /**
     * Searches doctors by a free-text query. The query is matched against id,
     * first/last name, full name, email, phone, address, qualification and
     * specialization.
     *
     * @param query the search text; {@code null} or blank returns all doctors
     * @return the matching doctors
     */
    default List<Doctor> searchDoctor(String query) {
        List<Doctor> doctors = getAllDoctors();
        if (query == null || query.isBlank()) {
            return doctors;
        }

        String needle = query.trim().toLowerCase(Locale.ROOT);
        return doctors.stream()
                .filter(doctor -> matches(doctor, needle))
                .toList();
    }

    /**
     * Returns the doctors with the given specialization.
     *
     * @param specialization the specialization to filter by
     * @return the matching doctors, or an empty list when specialization is {@code null}
     */
    default List<Doctor> findBySpecialization(Specialization specialization) {
        if (specialization == null) {
            return List.of();
        }

        return getAllDoctors().stream()
                .filter(doctor -> specialization == doctor.getSpecialization())
                .toList();
    }

    /**
     * Returns the doctors that have the exact slot in their available slots.
     *
     * @param slot the slot to look for
     * @return the available doctors, or an empty list when slot is {@code null}
     */
    default List<Doctor> findAvailableDoctors(LocalDateTime slot) {
        if (slot == null) {
            return List.of();
        }

        return getAllDoctors().stream()
                .filter(doctor -> doctor.getAvailableSlots() != null
                        && doctor.getAvailableSlots().contains(slot))
                .toList();
    }

    private static boolean matches(Doctor doctor, String needle) {
        return containsIgnoreCase(doctor.getFirstName(), needle)
                || containsIgnoreCase(doctor.getLastName(), needle)
                || containsIgnoreCase(doctor.getFirstName() + " " + doctor.getLastName(), needle)
                || containsIgnoreCase(doctor.getEmail(), needle)
                || containsIgnoreCase(doctor.getPhone(), needle)
                || containsIgnoreCase(doctor.getAddress(), needle)
                || containsIgnoreCase(doctor.getQualification(), needle)
                || containsIgnoreCase(doctor.getSpecialization() == null
                        ? null
                        : doctor.getSpecialization().name().replace('_', ' '), needle)
                || containsIgnoreCase(String.valueOf(doctor.getId()), needle);
    }

    private static boolean containsIgnoreCase(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }
}
