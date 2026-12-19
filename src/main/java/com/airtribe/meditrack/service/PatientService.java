package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.Patient;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.util.CSVUtil;
import com.airtribe.meditrack.util.DataStore;
import com.airtribe.meditrack.util.IdGenerator;
import com.airtribe.meditrack.util.Validator;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;

/** Patient CRUD, overloaded search, and CSV persistence. */
public class PatientService {
    private static final String HEADER = "id,firstName,lastName,age,phone,email,address,bloodGroup,allergies,medicalHistory,emergencyContact";
    private final DataStore<Patient> patientStore;

    public PatientService() { this(new DataStore<>()); }
    public PatientService(DataStore<Patient> patientStore) {
        if (patientStore == null) throw new IllegalArgumentException("Patient store cannot be null.");
        this.patientStore = patientStore;
    }

    public synchronized Patient addPatient(Patient patient) {
        validate(patient);
        Patient candidate = patient;
        if (candidate.getId() <= 0) candidate = candidate.copyWithId(nextPatientId());
        if (patientStore.containsId(candidate.getId()))
            throw new InvalidDataException("Patient with id " + candidate.getId() + " already exists.");
        patientStore.save(candidate.getId(), candidate);
        IdGenerator.getInstance().ensureNextPatientId(candidate.getId() + 1);
        return candidate;
    }

    public synchronized Patient updatePatient(Patient patient) {
        validate(patient);
        Patient existing = patientStore.findById(patient.getId())
                .orElseThrow(() -> new InvalidDataException("Patient with id " + patient.getId() + " not found."));
        existing.updateDetailsFrom(patient);
        patientStore.update(existing.getId(), existing);
        return existing;
    }

    public boolean deletePatient(int patientId) { return patientStore.delete(patientId); }
    public Optional<Patient> getPatientById(int patientId) { return patientStore.findById(patientId); }
    public Optional<Patient> findById(int patientId) { return getPatientById(patientId); }
    public List<Patient> getAllPatients() { return patientStore.findAll(); }
    public int size() { return patientStore.size(); }

    /** Overload 1: search by immutable ID; result is a list for consistent return types. */
    public List<Patient> searchPatient(int patientId) {
        return getPatientById(patientId).map(List::of).orElseGet(List::of);
    }

    /** Overload 2: case-insensitive partial search by first/last/full name or contact. */
    public List<Patient> searchPatient(String query) {
        if (query == null || query.isBlank()) return getAllPatients();
        return patientStore.filter(patient -> patient.matches(query));
    }

    /** Overload 3: inclusive age range; use (age, age) for an exact age search. */
    public List<Patient> searchPatient(int minAge, int maxAge) {
        if (minAge < 0 || maxAge < minAge)
            throw new InvalidDataException("Age range must be non-negative and minAge must not exceed maxAge.");
        return patientStore.findAll().stream()
                .filter(patient -> patient.getAge() >= minAge && patient.getAge() <= maxAge)
                .toList();
    }

    public double getAverageAge() {
        List<Patient> patients = getAllPatients();
        if (patients.isEmpty()) return 0.0;
        int totalAge = 0;
        for (Patient patient : patients) totalAge += patient.getAge();
        return (double) totalAge / patients.size(); // explicit widening cast for the Java basics requirement
    }

    /** Iterator example: traverse a snapshot without modifying the backing store. */
    public List<Patient> iteratePatients() {
        List<Patient> result = new ArrayList<>();
        Iterator<Patient> iterator = patientStore.findAll().iterator();
        while (iterator.hasNext()) result.add(iterator.next());
        return result;
    }

    public synchronized void saveToCsv(Path path) {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (Patient p : patientStore.findAll()) {
            lines.add(String.join(",",
                    String.valueOf(p.getId()), CSVUtil.safeField(p.getFirstName()),
                    CSVUtil.safeField(p.getLastName()), String.valueOf(p.getAge()),
                    CSVUtil.safeField(p.getPhone()), CSVUtil.safeField(p.getEmail()),
                    CSVUtil.safeField(p.getAddress()), CSVUtil.safeField(p.getBloodGroup()),
                    CSVUtil.safeField(String.join(";", p.getAllergies())),
                    CSVUtil.safeField(String.join(";", p.getMedicalHistory())),
                    CSVUtil.safeField(p.getEmergencyContact())));
        }
        try { CSVUtil.writeLines(path, lines); }
        catch (IOException ex) { throw new InvalidDataException("Unable to save patients to " + path, ex); }
    }

    public synchronized void loadFromCsv(Path path) {
        List<String> lines;
        try { lines = CSVUtil.readLines(path); }
        catch (IOException ex) { throw new InvalidDataException("Unable to read patients from " + path, ex); }
        if (lines.isEmpty()) return;

        // Parse and validate the whole file before mutating the store.
        List<Patient> parsedPatients = new ArrayList<>();
        for (int index = 0; index < lines.size(); index++) {
            String line = lines.get(index);
            if (index == 0 && line.toLowerCase().startsWith("id,")) continue;
            if (line.isBlank()) continue;
            String[] c = CSVUtil.splitRow(line);
            if (c.length != 11)
                throw new InvalidDataException("Malformed patient CSV row " + (index + 1) + ": expected 11 columns.");
            try {
                Patient patient = new Patient(Integer.parseInt(c[0]), c[1], c[2], Integer.parseInt(c[3]),
                        emptyToNull(c[4]), emptyToNull(c[5]), emptyToNull(c[6]), emptyToNull(c[7]),
                        splitList(c[8]), splitList(c[9]), emptyToNull(c[10]));
                validate(patient);
                if (patient.getId() <= 0) throw new InvalidDataException("Patient ID must be positive.");
                parsedPatients.add(patient);
            } catch (RuntimeException ex) {
                throw new InvalidDataException("Invalid patient CSV row " + (index + 1) + ": " + ex.getMessage(), ex);
            }
        }
        for (Patient patient : parsedPatients) {
            if (!patientStore.containsId(patient.getId())) patientStore.save(patient.getId(), patient);
            IdGenerator.getInstance().ensureNextPatientId(patient.getId() + 1);
        }
    }

    private static List<String> splitList(String value) {
        if (value == null || value.isBlank()) return List.of();
        return List.of(value.split(";"));
    }
    private static String emptyToNull(String value) { return value == null || value.isBlank() ? null : value; }

    private int nextPatientId() {
        int next = patientStore.findAll().stream().mapToInt(Patient::getId).max().orElse(0) + 1;
        IdGenerator.getInstance().ensureNextPatientId(next);
        return IdGenerator.getInstance().nextPatientId();
    }

    private static void validate(Patient patient) {
        if (patient == null) throw new InvalidDataException("Patient object is null.");
        Validator.requireNotBlank(patient.getFirstName(), "First name");
        Validator.requireNotBlank(patient.getLastName(), "Last name");
        Validator.requireNonNegative(patient.getAge(), "Age");
        if (patient.getPhone() != null && !patient.getPhone().isBlank()) Validator.requireValidPhone(patient.getPhone());
        Validator.requireValidEmail(patient.getEmail());
        if (patient.getEmergencyContact() != null && !patient.getEmergencyContact().isBlank())
            Validator.requireValidPhone(patient.getEmergencyContact());
        if (patient.getAddress() != null && patient.getAddress().length() > 200)
            throw new InvalidDataException("Address must be at most 200 characters.");
    }
}
