package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.entity.Specialization;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.repository.DoctorRepository;
import com.airtribe.meditrack.repository.InMemoryDoctorRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Business operations for {@link Doctor} entities.
 *
 * <p>The service depends only on the {@link DoctorRepository} abstraction, so
 * the storage implementation (in-memory or CSV) can be swapped without changing
 * this class.</p>
 */
public class DoctorService {

    private final DoctorRepository doctorRepository;

    /**
     * Creates a service backed by an {@link InMemoryDoctorRepository}.
     */
    public DoctorService() {
        this(new InMemoryDoctorRepository());
    }

    public DoctorService(DoctorRepository doctorRepository) {
        this.doctorRepository = Objects.requireNonNull(doctorRepository,
                "doctorRepository must not be null");
    }

    /**
     * Validates and stores a new doctor. When the doctor has no positive id, the
     * next free id is assigned automatically.
     *
     * @param doctor the doctor to add
     * @return the stored doctor
     * @throws InvalidDataException when the doctor is invalid or its id already exists
     */
    public Doctor addDoctor(Doctor doctor) throws InvalidDataException {
        validateDoctor(doctor);

        if (doctor.getId() <= 0) {
            doctor.setId(nextDoctorId());
        }

        if (doctorRepository.existsById(doctor.getId())) {
            throw new InvalidDataException("Doctor with id " + doctor.getId() + " already exists");
        }

        return doctorRepository.addDoctor(doctor);
    }

    /**
     * Validates and replaces the doctor with the given id.
     *
     * @param doctorId the id of the doctor to update
     * @param doctor   the new doctor data
     * @return the updated doctor
     * @throws InvalidDataException when the doctor is invalid or does not exist
     */
    public Doctor updateDoctor(int doctorId, Doctor doctor) throws InvalidDataException {
        validateDoctor(doctor);

        if (!doctorRepository.existsById(doctorId)) {
            throw new InvalidDataException("Doctor with id " + doctorId + " not found");
        }

        doctor.setId(doctorId);
        Doctor updated = doctorRepository.updateDoctor(doctorId, doctor);
        if (updated == null) {
            throw new InvalidDataException("Doctor with id " + doctorId + " not found");
        }
        return updated;
    }

    /**
     * Deletes the doctor with the given id.
     *
     * @param doctorId the id of the doctor to delete
     * @return {@code true} when a doctor was deleted, {@code false} otherwise
     */
    public boolean deleteDoctor(int doctorId) {
        return doctorRepository.deleteDoctor(doctorId);
    }

    /**
     * Finds a doctor by id.
     *
     * @param doctorId the id to look up
     * @return the matching doctor, or an empty optional when none exists
     */
    public Optional<Doctor> getDoctorById(int doctorId) {
        return doctorRepository.getDoctorById(doctorId);
    }

    /**
     * Returns every doctor.
     *
     * @return all doctors
     */
    public List<Doctor> getAllDoctors() {
        return doctorRepository.getAllDoctors();
    }

    /**
     * Searches doctors by free text. See
     * {@link DoctorRepository#searchDoctor(String)} for the matched fields.
     *
     * @param query the search text; {@code null} or blank returns all doctors
     * @return the matching doctors
     */
    public List<Doctor> searchDoctor(String query) {
        return doctorRepository.searchDoctor(query);
    }

    /**
     * Returns the doctors with the given specialization.
     *
     * @param specialization the specialization to filter by
     * @return the matching doctors, or an empty list when specialization is {@code null}
     */
    public List<Doctor> findBySpecialization(Specialization specialization) {
        return doctorRepository.findBySpecialization(specialization);
    }

    /**
     * Returns the doctors that have the exact slot in their available slots.
     *
     * @param slot the slot to look for
     * @return the available doctors, or an empty list when slot is {@code null}
     */
    public List<Doctor> findAvailableDoctors(LocalDateTime slot) {
        return doctorRepository.findAvailableDoctors(slot);
    }

    /**
     * Calculates the average consultation fee across all doctors that have a fee.
     *
     * @return the average fee rounded to two decimal places, or {@code 0.00} when
     *         there are no doctors with a fee
     */
    public BigDecimal getAverageConsultationFee() {
        List<Doctor> doctors = doctorRepository.getAllDoctors();
        long count = 0;
        BigDecimal total = BigDecimal.ZERO;

        for (Doctor doctor : doctors) {
            BigDecimal fee = doctor.getConsultationFee();
            if (fee != null) {
                total = total.add(fee);
                count++;
            }
        }

        if (count == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return total.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
    }

    void validateDoctor(Doctor doctor) throws InvalidDataException {
        if (doctor == null) {
            throw new InvalidDataException("Doctor object is null");
        }

        if (doctor.getSpecialization() == null) {
            throw new InvalidDataException("Specialization object is null");
        }

        if (doctor.getFirstName() == null || doctor.getFirstName().isEmpty()) {
            throw new InvalidDataException("First name is required");
        }

        if (doctor.getLastName() == null ||  doctor.getLastName().isBlank()) {
            throw new InvalidDataException("Last name is required");
        }

        if (doctor.getYearsOfExperience() <= 0) {
            throw new InvalidDataException("Years of experience is negative");
        }

        if (doctor.getConsultationFee() == null) {
            throw new InvalidDataException("Consultation Fee is null");
        }

        if (doctor.getAddress() == null || doctor.getAddress().isBlank()) {
            throw new InvalidDataException("Address is required");
        }
    }

    private int nextDoctorId() {
        return doctorRepository.getAllDoctors().stream()
                .mapToInt(Doctor::getId)
                .max()
                .orElse(0) + 1;
    }
}
