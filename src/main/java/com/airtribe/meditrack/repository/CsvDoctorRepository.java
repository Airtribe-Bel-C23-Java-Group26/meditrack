package com.airtribe.meditrack.repository;

import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.entity.Specialization;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * CSV-backed implementation of {@link DoctorRepository}.
 *
 * <p>The file is loaded lazily on first access and kept in memory. Every
 * mutation writes the complete file back so it stays in sync. The file format
 * is:</p>
 *
 * <pre>
 * id,firstName,lastName,age,phone,email,address,specialization,qualification,yearsOfExperience,consultationFee,availableSlots
 * </pre>
 *
 * <p>Available slots are stored as ISO-8601 timestamps separated by {@code |}.</p>
 */
public class CsvDoctorRepository implements DoctorRepository {

    public static final String DEFAULT_FILE = "data/doctors.csv";

    private static final String HEADER = String.join(",",
            "id", "firstName", "lastName", "age", "phone", "email", "address",
            "specialization", "qualification", "yearsOfExperience",
            "consultationFee", "availableSlots");
    private static final String SLOT_SEPARATOR = "|";

    private final Path filePath;
    private final Map<Integer, Doctor> doctors = new LinkedHashMap<>();
    private boolean loaded;

    public CsvDoctorRepository() {
        this(Path.of(DEFAULT_FILE));
    }

    public CsvDoctorRepository(String filePath) {
        this(Path.of(filePath));
    }

    public CsvDoctorRepository(Path filePath) {
        this.filePath = Objects.requireNonNull(filePath, "filePath must not be null");
    }

    public Path getFilePath() {
        return filePath;
    }

    @Override
    public synchronized Doctor addDoctor(Doctor doctor) {
        Objects.requireNonNull(doctor, "doctor must not be null");
        ensureLoaded();
        doctors.put(doctor.getId(), doctor);
        flush();
        return doctor;
    }

    @Override
    public synchronized Doctor updateDoctor(int doctorId, Doctor doctor) {
        Objects.requireNonNull(doctor, "doctor must not be null");
        ensureLoaded();
        if (!doctors.containsKey(doctorId)) {
            return null;
        }

        Doctor existing = doctors.get(doctorId);
        existing.updateDetailsFrom(doctor);
        flush();
        return existing;
    }

    @Override
    public synchronized boolean deleteDoctor(int doctorId) {
        ensureLoaded();
        if (doctors.remove(doctorId) == null) {
            return false;
        }

        flush();
        return true;
    }

    @Override
    public synchronized Optional<Doctor> getDoctorById(int doctorId) {
        ensureLoaded();
        return Optional.ofNullable(doctors.get(doctorId));
    }

    @Override
    public synchronized List<Doctor> getAllDoctors() {
        ensureLoaded();
        return new ArrayList<>(doctors.values());
    }

    @Override
    public synchronized boolean existsById(int doctorId) {
        ensureLoaded();
        return doctors.containsKey(doctorId);
    }

    private void ensureLoaded() {
        if (loaded) {
            return;
        }

        if (!Files.exists(filePath)) {
            loaded = true;
            return;
        }

        try {
            String content = Files.readString(filePath, StandardCharsets.UTF_8);
            List<List<String>> records = parseCsv(content);
            for (int i = 0; i < records.size(); i++) {
                List<String> record = records.get(i);
                if (isBlank(record) || isHeader(record)) {
                    continue;
                }

                Doctor doctor = toDoctor(record, i + 1);
                doctors.put(doctor.getId(), doctor);
            }
            loaded = true;
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read doctors from " + filePath, e);
        }
    }

    private void flush() {
        Path target = filePath.toAbsolutePath();
        Path directory = target.getParent() == null ? Path.of(".").toAbsolutePath() : target.getParent();

        try {
            Files.createDirectories(directory);

            List<String> lines = new ArrayList<>(doctors.size() + 1);
            lines.add(HEADER);
            for (Doctor doctor : doctors.values()) {
                lines.add(toCsvLine(doctor));
            }

            Path temp = Files.createTempFile(directory, "doctors-", ".csv.tmp");
            try {
                Files.write(temp, lines, StandardCharsets.UTF_8);
                try {
                    Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING,
                            StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write doctors to " + filePath, e);
        }
    }

    private String toCsvLine(Doctor doctor) {
        List<String> values = new ArrayList<>(12);
        values.add(String.valueOf(doctor.getId()));
        values.add(doctor.getFirstName());
        values.add(doctor.getLastName());
        values.add(String.valueOf(doctor.getAge()));
        values.add(doctor.getPhone());
        values.add(doctor.getEmail());
        values.add(doctor.getAddress());
        values.add(doctor.getSpecialization() == null ? null : doctor.getSpecialization().name());
        values.add(doctor.getQualification());
        values.add(String.valueOf(doctor.getYearsOfExperience()));
        values.add(doctor.getConsultationFee() == null
                ? null
                : doctor.getConsultationFee().toPlainString());
        values.add(serializeSlots(doctor.getAvailableSlots()));

        StringBuilder line = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                line.append(',');
            }
            line.append(escape(values.get(i)));
        }
        return line.toString();
    }

    private static String serializeSlots(List<LocalDateTime> slots) {
        if (slots == null || slots.isEmpty()) {
            return "";
        }

        StringBuilder value = new StringBuilder();
        for (LocalDateTime slot : slots) {
            if (slot == null) {
                continue;
            }
            if (value.length() > 0) {
                value.append(SLOT_SEPARATOR);
            }
            value.append(slot);
        }
        return value.toString();
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }

        boolean needsQuotes = value.indexOf(',') >= 0
                || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0
                || value.indexOf('\r') >= 0;
        if (!needsQuotes) {
            return value;
        }

        return '"' + value.replace("\"", "\"\"") + '"';
    }

    private static List<List<String>> parseCsv(String content) {
        List<List<String>> records = new ArrayList<>();
        List<String> record = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < content.length(); i++) {
            char current = content.charAt(i);

            if (inQuotes) {
                if (current == '"') {
                    if (i + 1 < content.length() && content.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    field.append(current);
                }
                continue;
            }

            switch (current) {
                case '"' -> inQuotes = true;
                case ',' -> {
                    record.add(field.toString());
                    field.setLength(0);
                }
                case '\r' -> {
                    // Ignore the CR in CRLF line endings; the LF closes the record.
                }
                case '\n' -> {
                    record.add(field.toString());
                    field.setLength(0);
                    records.add(record);
                    record = new ArrayList<>();
                }
                default -> field.append(current);
            }
        }

        if (field.length() > 0 || !record.isEmpty()) {
            record.add(field.toString());
            records.add(record);
        }
        return records;
    }

    private static boolean isBlank(List<String> record) {
        return record.isEmpty() || record.stream().allMatch(String::isBlank);
    }

    private static boolean isHeader(List<String> record) {
        return !record.isEmpty() && "id".equalsIgnoreCase(record.get(0).trim());
    }

    private static Doctor toDoctor(List<String> record, int recordNumber) {
        if (record.size() < 12) {
            throw new IllegalStateException("Malformed doctor record " + recordNumber
                    + " in CSV: expected 12 columns but found " + record.size());
        }

        try {
            int id = parseInteger(record.get(0), 0);
            String firstName = record.get(1);
            String lastName = record.get(2);
            int age = parseInteger(record.get(3), 0);
            String phone = blankToNull(record.get(4));
            String email = blankToNull(record.get(5));
            String address = record.get(6);
            Specialization specialization = parseSpecialization(record.get(7));
            String qualification = blankToNull(record.get(8));
            int yearsOfExperience = parseInteger(record.get(9), 0);
            BigDecimal consultationFee = parseDecimal(record.get(10));

            Doctor doctor = new Doctor(id, firstName, lastName, age, phone, email, address,
                    specialization, qualification, yearsOfExperience, consultationFee);
            doctor.setAvailableSlots(parseSlots(record.get(11)));
            return doctor;
        } catch (RuntimeException e) {
            throw new IllegalStateException("Malformed doctor record " + recordNumber + " in CSV", e);
        }
    }

    private static int parseInteger(String value, int defaultValue) {
        String trimmed = value == null ? "" : value.trim();
        return trimmed.isEmpty() ? defaultValue : Integer.parseInt(trimmed);
    }

    private static BigDecimal parseDecimal(String value) {
        String trimmed = value == null ? "" : value.trim();
        return trimmed.isEmpty() ? null : new BigDecimal(trimmed);
    }

    private static Specialization parseSpecialization(String value) {
        String trimmed = value == null ? "" : value.trim();
        return trimmed.isEmpty() ? null : Specialization.valueOf(trimmed);
    }

    private static List<LocalDateTime> parseSlots(String value) {
        List<LocalDateTime> slots = new ArrayList<>();
        if (value == null || value.isBlank()) {
            return slots;
        }

        for (String part : value.split("\\" + SLOT_SEPARATOR)) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            try {
                slots.add(LocalDateTime.parse(trimmed));
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("Invalid available slot '" + trimmed + "'", e);
            }
        }
        return slots;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
