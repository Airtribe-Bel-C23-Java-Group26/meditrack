package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.interfaces.Searchable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Patient domain entity. List-valued medical notes are defensively copied. */
public class Patient extends Person implements Searchable<Patient>, Cloneable {
    private String bloodGroup;
    private List<String> allergies;
    private List<String> medicalHistory;
    private String emergencyContact;

    public Patient(int id, String firstName, String lastName, int age,
                   String phone, String email, String address) {
        this(id, firstName, lastName, age, phone, email, address,
                null, List.of(), List.of(), null);
    }

    public Patient(int id, String firstName, String lastName, int age,
                   String phone, String email, String address, String bloodGroup,
                   List<String> allergies, List<String> medicalHistory,
                   String emergencyContact) {
        super(id, firstName, lastName, age, phone, email, address);
        this.bloodGroup = bloodGroup;
        this.allergies = safeCopy(allergies);
        this.medicalHistory = safeCopy(medicalHistory);
        this.emergencyContact = emergencyContact;
    }

    private static List<String> safeCopy(List<String> values) {
        return values == null ? new ArrayList<>() : new ArrayList<>(values);
    }

    public String getBloodGroup() { return bloodGroup; }
    public void setBloodGroup(String bloodGroup) { this.bloodGroup = bloodGroup; }
    public List<String> getAllergies() { return List.copyOf(allergies); }
    public void setAllergies(List<String> allergies) { this.allergies = safeCopy(allergies); }
    public List<String> getMedicalHistory() { return List.copyOf(medicalHistory); }
    public void setMedicalHistory(List<String> medicalHistory) { this.medicalHistory = safeCopy(medicalHistory); }
    public String getEmergencyContact() { return emergencyContact; }
    public void setEmergencyContact(String emergencyContact) { this.emergencyContact = emergencyContact; }

    @Override
    public String getDisplayName() { return "Patient " + getName() + " (#" + getId() + ")"; }

    @Override
    public boolean matches(String query) {
        if (query == null || query.isBlank()) return false;
        String needle = query.trim().toLowerCase(Locale.ROOT);
        return String.valueOf(getId()).contains(needle)
                || contains(getFirstName(), needle)
                || contains(getLastName(), needle)
                || contains(getName(), needle)
                || contains(getEmail(), needle)
                || contains(getPhone(), needle);
    }

    private static boolean contains(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }

    /** Deep clone: both mutable collections are independent in the clone. */
    @Override
    public Patient clone() {
        return new Patient(getId(), getFirstName(), getLastName(), getAge(), getPhone(),
                getEmail(), getAddress(), bloodGroup, allergies, medicalHistory, emergencyContact);
    }

    /** Apply validated replacement data to preserve references held by appointments. */
    public void updateDetailsFrom(Patient other) {
        if (other == null) throw new IllegalArgumentException("Replacement patient cannot be null.");
        setFirstName(other.getFirstName());
        setLastName(other.getLastName());
        setAge(other.getAge());
        setPhone(other.getPhone());
        setEmail(other.getEmail());
        setAddress(other.getAddress());
        setBloodGroup(other.getBloodGroup());
        setAllergies(other.getAllergies());
        setMedicalHistory(other.getMedicalHistory());
        setEmergencyContact(other.getEmergencyContact());
    }

    public Patient copyWithId(int newId) {
        return new Patient(newId, getFirstName(), getLastName(), getAge(), getPhone(),
                getEmail(), getAddress(), bloodGroup, allergies, medicalHistory, emergencyContact);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof Patient patient)) return false;
        return getId() == patient.getId();
    }

    @Override
    public int hashCode() { return Objects.hash(getId()); }

    @Override
    public String toString() {
        return String.format("Patient{id=%d, name='%s', age=%d}", getId(), getName(), getAge());
    }
}
