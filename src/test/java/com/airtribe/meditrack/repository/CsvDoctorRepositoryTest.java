package com.airtribe.meditrack.repository;

import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.entity.Specialization;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Tests for {@link CsvDoctorRepository} persistence and CSV parsing.
 */
public class CsvDoctorRepositoryTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void roundTripsAllFieldsIncludingSpecialCharactersAndSlots() throws Exception {
        Path file = temporaryFolder.newFile("doctors.csv").toPath();
        LocalDateTime slotOne = LocalDateTime.of(2026, 12, 20, 9, 30);
        LocalDateTime slotTwo = LocalDateTime.of(2026, 12, 21, 14, 0);

        Doctor doctor = new Doctor(7, "Jane", "Doe", 38, "555-0107",
                "jane@clinic.com", "12 \"Elm\" Street, Apt 4", Specialization.NEUROLOGY,
                "MD, PhD", 9, new BigDecimal("175.50"));
        doctor.setAvailableSlots(List.of(slotOne, slotTwo));

        new CsvDoctorRepository(file).addDoctor(doctor);

        Doctor loaded = new CsvDoctorRepository(file).getDoctorById(7).get();
        assertEquals(7, loaded.getId());
        assertEquals("Jane", loaded.getFirstName());
        assertEquals("Doe", loaded.getLastName());
        assertEquals(38, loaded.getAge());
        assertEquals("555-0107", loaded.getPhone());
        assertEquals("jane@clinic.com", loaded.getEmail());
        assertEquals("12 \"Elm\" Street, Apt 4", loaded.getAddress());
        assertEquals(Specialization.NEUROLOGY, loaded.getSpecialization());
        assertEquals("MD, PhD", loaded.getQualification());
        assertEquals(9, loaded.getYearsOfExperience());
        assertEquals(new BigDecimal("175.50"), loaded.getConsultationFee());
        assertEquals(List.of(slotOne, slotTwo), loaded.getAvailableSlots());
    }

    @Test
    public void persistsOptionalEmptyFieldsAsNull() throws Exception {
        Path file = temporaryFolder.newFile("doctors.csv").toPath();
        Doctor doctor = new Doctor(1, "Min", "Imal", 30, null, null,
                "1 Main St", Specialization.GENERAL_PRACTICE, null, 1,
                new BigDecimal("50"));

        new CsvDoctorRepository(file).addDoctor(doctor);

        Doctor loaded = new CsvDoctorRepository(file).getDoctorById(1).get();
        assertNull(loaded.getPhone());
        assertNull(loaded.getEmail());
        assertNull(loaded.getQualification());
        assertTrue(loaded.getAvailableSlots().isEmpty());
        assertEquals(0, new BigDecimal("50").compareTo(loaded.getConsultationFee()));
    }

    @Test
    public void updateAndDeleteArePersisted() throws Exception {
        Path file = temporaryFolder.newFile("doctors.csv").toPath();
        CsvDoctorRepository repository = new CsvDoctorRepository(file);
        repository.addDoctor(doctor(1, "Alice", "Smith"));

        Doctor replacement = doctor(99, "Alicia", "Jones");
        replacement.setSpecialization(Specialization.ENT);
        repository.updateDoctor(1, replacement);

        Doctor reloaded = new CsvDoctorRepository(file).getDoctorById(1).get();
        assertEquals(1, reloaded.getId());
        assertEquals("Alicia", reloaded.getFirstName());
        assertEquals(Specialization.ENT, reloaded.getSpecialization());

        assertTrue(repository.deleteDoctor(1));
        assertFalse(new CsvDoctorRepository(file).getDoctorById(1).isPresent());
    }

    @Test
    public void missingFileStartsEmptyAndCreatesParentDirectoriesOnWrite() throws Exception {
        Path file = temporaryFolder.getRoot().toPath()
                .resolve("nested/directory/doctors.csv");
        CsvDoctorRepository repository = new CsvDoctorRepository(file);

        assertTrue(repository.getAllDoctors().isEmpty());
        assertFalse(Files.exists(file));

        repository.addDoctor(doctor(1, "Alice", "Smith"));

        assertTrue(Files.exists(file));
        assertEquals(1, new CsvDoctorRepository(file).getAllDoctors().size());
    }

    @Test
    public void emptyOrHeaderOnlyFileLoadsAsEmpty() throws Exception {
        Path empty = temporaryFolder.newFile("empty.csv").toPath();
        assertTrue(new CsvDoctorRepository(empty).getAllDoctors().isEmpty());

        Path headerOnly = temporaryFolder.newFile("header-only.csv").toPath();
        Files.write(headerOnly, List.of(
                "id,firstName,lastName,age,phone,email,address,specialization,"
                        + "qualification,yearsOfExperience,consultationFee,availableSlots"),
                StandardCharsets.UTF_8);
        assertTrue(new CsvDoctorRepository(headerOnly).getAllDoctors().isEmpty());
    }

    @Test
    public void malformedRecordThrowsIllegalStateException() throws Exception {
        Path file = temporaryFolder.newFile("bad.csv").toPath();
        Files.write(file, List.of(
                "id,firstName,lastName,age,phone,email,address,specialization,"
                        + "qualification,yearsOfExperience,consultationFee,availableSlots",
                "1,Alice,Smith"),
                StandardCharsets.UTF_8);

        try {
            new CsvDoctorRepository(file).getAllDoctors();
            fail("Expected IllegalStateException for malformed record");
        } catch (IllegalStateException e) {
            assertTrue(e.getMessage().contains("Malformed doctor record"));
        }
    }

    private static Doctor doctor(int id, String firstName, String lastName) {
        return new Doctor(id, firstName, lastName, 35, "555-0100",
                firstName.toLowerCase() + "@clinic.com", "123 Main St",
                Specialization.CARDIOLOGY, "MD", 10, new BigDecimal("200.00"));
    }
}
