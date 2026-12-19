package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.interfaces.Searchable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Doctor entity extending the shared Person hierarchy. */
public class Doctor extends Person implements Searchable<Doctor> {
    private Specialization specialization;
    private String qualification;
    private int yearsOfExperience;
    private BigDecimal consultationFee;
    private List<LocalDateTime> availableSlots = new ArrayList<>();
    private boolean available = true;

    public Doctor(int id, String firstName, String lastName) {
        this(id, firstName, lastName, 0, null, null, null, null, null, 0, null, List.of());
    }

    public Doctor(int id, String firstName, String lastName, int age, String phone, String email,
                  String address, Specialization specialization, String qualification,
                  int yearsOfExperience, BigDecimal consultationFee) {
        this(id, firstName, lastName, age, phone, email, address, specialization,
                qualification, yearsOfExperience, consultationFee, List.of());
    }

    public Doctor(int id, String firstName, String lastName, int age, String phone, String email,
                  String address, Specialization specialization, String qualification,
                  int yearsOfExperience, BigDecimal consultationFee,
                  List<LocalDateTime> availableSlots) {
        super(id, firstName, lastName, age, phone, email, address);
        this.specialization = specialization;
        this.qualification = qualification;
        this.yearsOfExperience = yearsOfExperience;
        this.consultationFee = consultationFee;
        this.availableSlots = availableSlots == null ? new ArrayList<>() : new ArrayList<>(availableSlots);
    }

    public Specialization getSpecialization() { return specialization; }
    public void setSpecialization(Specialization specialization) { this.specialization = specialization; }
    public String getQualification() { return qualification; }
    public void setQualification(String qualification) { this.qualification = qualification; }
    public int getYearsOfExperience() { return yearsOfExperience; }
    public void setYearsOfExperience(int yearsOfExperience) { this.yearsOfExperience = yearsOfExperience; }
    public BigDecimal getConsultationFee() { return consultationFee; }
    public void setConsultationFee(BigDecimal consultationFee) { this.consultationFee = consultationFee; }
    public List<LocalDateTime> getAvailableSlots() { return List.copyOf(availableSlots); }
    public void setAvailableSlots(List<LocalDateTime> availableSlots) {
        this.availableSlots = availableSlots == null ? new ArrayList<>() : new ArrayList<>(availableSlots);
    }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }

    @Override
    public String getDisplayName() { return "Dr. " + getFirstName() + " " + getLastName(); }

    @Override
    public String getSummary() {
        return String.format("%s | %s | %s | Fee: ₹%s", getDisplayName(), specialization,
                qualification == null ? "Qualification N/A" : qualification,
                consultationFee == null ? "N/A" : consultationFee.toPlainString());
    }

    @Override
    public boolean matches(String query) {
        if (query == null || query.isBlank()) return false;
        String q = query.trim().toLowerCase(Locale.ROOT);
        return String.valueOf(getId()).contains(q)
                || contains(getFirstName(), q) || contains(getLastName(), q)
                || contains(getName(), q) || contains(getEmail(), q)
                || contains(getPhone(), q) || contains(getAddress(), q)
                || contains(qualification, q)
                || (specialization != null && contains(specialization.name().replace('_', ' '), q));
    }

    private static boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    /** Detached copy suitable for Appointment deep-copy semantics. */
    public Doctor copy() {
        Doctor copy = new Doctor(getId(), getFirstName(), getLastName(), getAge(), getPhone(),
                getEmail(), getAddress(), specialization, qualification, yearsOfExperience,
                consultationFee, availableSlots);
        copy.setAvailable(available);
        return copy;
    }

    /** Apply validated replacement data while preserving this object identity for Appointment references. */
    public void updateDetailsFrom(Doctor other) {
        if (other == null) throw new IllegalArgumentException("Replacement doctor cannot be null.");
        setFirstName(other.getFirstName());
        setLastName(other.getLastName());
        setAge(other.getAge());
        setPhone(other.getPhone());
        setEmail(other.getEmail());
        setAddress(other.getAddress());
        setSpecialization(other.getSpecialization());
        setQualification(other.getQualification());
        setYearsOfExperience(other.getYearsOfExperience());
        setConsultationFee(other.getConsultationFee());
        setAvailableSlots(other.getAvailableSlots());
        setAvailable(other.isAvailable());
    }

    /** Copy with a replacement identity, used only by repository update workflows. */
    public Doctor copyWithId(int newId) {
        Doctor copy = new Doctor(newId, getFirstName(), getLastName(), getAge(), getPhone(),
                getEmail(), getAddress(), specialization, qualification, yearsOfExperience,
                consultationFee, availableSlots);
        copy.setAvailable(available);
        return copy;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || (other instanceof Doctor doctor && getId() == doctor.getId());
    }

    @Override
    public int hashCode() { return Integer.hashCode(getId()); }

    @Override
    public String toString() {
        return String.format("Doctor{id=%d, name='%s', specialization=%s, fee=%s}",
                getId(), getName(), specialization, consultationFee);
    }
}
