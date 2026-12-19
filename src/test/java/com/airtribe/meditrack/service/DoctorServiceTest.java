package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.entity.Specialization;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.repository.CsvDoctorRepository;
import com.airtribe.meditrack.repository.DoctorRepository;
import com.airtribe.meditrack.repository.InMemoryDoctorRepository;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Unit tests for {@link DoctorService}. The same scenarios run against both
 * {@link InMemoryDoctorRepository} and {@link CsvDoctorRepository} to verify
 * that the service is independent of the storage implementation.
 */
@RunWith(Parameterized.class)
public class DoctorServiceTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Parameterized.Parameters(name = "{0}")
    public static Collection<Object[]> repositories() {
        return Arrays.asList(new Object[][]{
                {"in-memory"},
                {"csv"}
        });
    }

    private final String repositoryType;
    private DoctorRepository repository;
    private DoctorService service;

    public DoctorServiceTest(String repositoryType) {
        this.repositoryType = repositoryType;
    }

    @Before
    public void setUp() throws IOException {
        if ("csv".equals(repositoryType)) {
            repository = new CsvDoctorRepository(
                    temporaryFolder.newFile("doctors.csv").toPath());
        } else {
            repository = new InMemoryDoctorRepository();
        }
        service = new DoctorService(repository);
    }

    // --- addDoctor -------------------------------------------------------

    @Test
    public void addDoctorStoresDoctor() throws Exception {
        Doctor doctor = validDoctor(1);

        Doctor saved = service.addDoctor(doctor);

        assertSame(doctor, saved);
        assertEquals(1, service.getAllDoctors().size());
        assertTrue(service.getDoctorById(1).isPresent());
    }

    @Test
    public void addDoctorAssignsIdWhenIdIsNotPositive() throws Exception {
        Doctor first = service.addDoctor(validDoctor(0));
        Doctor second = service.addDoctor(validDoctor(-1));

        assertEquals(1, first.getId());
        assertEquals(2, second.getId());
        assertEquals(2, service.getAllDoctors().size());
    }

    @Test
    public void addDoctorAssignsNextIdAfterExistingMaximum() throws Exception {
        service.addDoctor(validDoctor(5));

        Doctor added = service.addDoctor(validDoctor(0));

        assertEquals(6, added.getId());
    }

    @Test
    public void addDoctorRejectsDuplicateId() throws Exception {
        service.addDoctor(validDoctor(1));

        assertInvalidData("Doctor with id 1 already exists",
                () -> service.addDoctor(validDoctor(1)));
        assertEquals(1, service.getAllDoctors().size());
    }

    // --- validation ------------------------------------------------------

    @Test
    public void addDoctorRejectsNullDoctor() {
        assertInvalidData("Doctor object is null", () -> service.addDoctor(null));
    }

    @Test
    public void addDoctorRejectsNullSpecialization() {
        Doctor doctor = validDoctor(1);
        doctor.setSpecialization(null);

        assertInvalidData("Specialization object is null", () -> service.addDoctor(doctor));
    }

    @Test
    public void addDoctorRejectsMissingFirstName() {
        Doctor nullName = validDoctor(1);
        nullName.setFirstName(null);
        Doctor emptyName = validDoctor(2);
        emptyName.setFirstName("");

        assertInvalidData("First name is required", () -> service.addDoctor(nullName));
        assertInvalidData("First name is required", () -> service.addDoctor(emptyName));
    }

    @Test
    public void addDoctorRejectsMissingLastName() {
        Doctor nullName = validDoctor(1);
        nullName.setLastName(null);
        Doctor blankName = validDoctor(2);
        blankName.setLastName("   ");

        assertInvalidData("Last name is required", () -> service.addDoctor(nullName));
        assertInvalidData("Last name is required", () -> service.addDoctor(blankName));
    }

    @Test
    public void addDoctorRejectsNonPositiveYearsOfExperience() {
        Doctor doctor = validDoctor(1);
        doctor.setYearsOfExperience(0);

        assertInvalidData("Years of experience is negative", () -> service.addDoctor(doctor));
    }

    @Test
    public void addDoctorRejectsNullConsultationFee() {
        Doctor doctor = validDoctor(1);
        doctor.setConsultationFee(null);

        assertInvalidData("Consultation Fee is null", () -> service.addDoctor(doctor));
    }

    @Test
    public void addDoctorRejectsBlankAddress() {
        Doctor blank = validDoctor(1);
        blank.setAddress("   ");
        Doctor missing = validDoctor(2);
        missing.setAddress(null);

        assertInvalidData("Address is required", () -> service.addDoctor(blank));
        assertInvalidData("Address is required", () -> service.addDoctor(missing));
    }

    // --- updateDoctor ----------------------------------------------------

    @Test
    public void updateDoctorReplacesDoctorAndKeepsRequestedId() throws Exception {
        service.addDoctor(validDoctor(1));

        Doctor replacement = new Doctor(99, "Alicia", "Jones", 42, "555-0199",
                "alicia@clinic.com", "456 Oak Ave", Specialization.DERMATOLOGY,
                "MBBS", 15, new BigDecimal("300.00"));
        Doctor updated = service.updateDoctor(1, replacement);

        assertEquals(1, updated.getId());
        Doctor stored = service.getDoctorById(1).get();
        assertEquals(1, stored.getId());
        assertEquals("Alicia", stored.getFirstName());
        assertEquals("Jones", stored.getLastName());
        assertEquals(Specialization.DERMATOLOGY, stored.getSpecialization());
        assertEquals(new BigDecimal("300.00"), stored.getConsultationFee());
        assertEquals(1, service.getAllDoctors().size());
    }

    @Test
    public void updateDoctorRejectsMissingDoctor() throws Exception {
        Doctor replacement = validDoctor(1);

        assertInvalidData("Doctor with id 1 not found",
                () -> service.updateDoctor(1, replacement));
        assertTrue(service.getAllDoctors().isEmpty());
    }

    @Test
    public void updateDoctorValidatesDoctor() throws Exception {
        service.addDoctor(validDoctor(1));
        Doctor invalid = validDoctor(1);
        invalid.setAddress(" ");

        assertInvalidData("Address is required", () -> service.updateDoctor(1, invalid));
        assertEquals("123 Main St", service.getDoctorById(1).get().getAddress());
    }

    // --- deleteDoctor / getDoctorById / getAllDoctors --------------------

    @Test
    public void deleteDoctorRemovesDoctorAndReportsResult() throws Exception {
        service.addDoctor(validDoctor(1));
        service.addDoctor(validDoctor(2));

        assertTrue(service.deleteDoctor(1));
        assertFalse(service.getDoctorById(1).isPresent());
        assertEquals(1, service.getAllDoctors().size());
        assertFalse(service.deleteDoctor(1));
    }

    @Test
    public void getDoctorByIdReturnsEmptyWhenMissing() {
        assertFalse(service.getDoctorById(42).isPresent());
    }

    @Test
    public void getAllDoctorsReturnsAllStoredDoctors() throws Exception {
        service.addDoctor(validDoctor(1));
        service.addDoctor(validDoctor(2));

        List<Doctor> doctors = service.getAllDoctors();

        assertEquals(2, doctors.size());
        assertEquals(1, doctors.get(0).getId());
        assertEquals(2, doctors.get(1).getId());
    }

    // --- searchDoctor ----------------------------------------------------

    @Test
    public void searchDoctorMatchesVariousFields() throws Exception {
        service.addDoctor(validDoctor(1));
        Doctor bob = validDoctor(2);
        bob.setFirstName("Bob");
        bob.setLastName("Jones");
        bob.setEmail("bob@clinic.com");
        bob.setPhone("555-0200");
        bob.setAddress("456 Oak Ave");
        bob.setSpecialization(Specialization.DERMATOLOGY);
        bob.setQualification("MBBS");
        service.addDoctor(bob);

        assertEquals(1, service.searchDoctor("alice").size());
        assertEquals(2, service.searchDoctor("clinic.com").size());
        assertEquals(1, service.searchDoctor("JONES").size());
        assertEquals(1, service.searchDoctor("bob@clinic.com").size());
        assertEquals(1, service.searchDoctor("dermatology").size());
        assertEquals(1, service.searchDoctor("555-0100").size());
        assertEquals(1, service.searchDoctor("main st").size());
        assertTrue(service.searchDoctor("no-match").isEmpty());
    }

    @Test
    public void searchDoctorWithBlankQueryReturnsAllDoctors() throws Exception {
        service.addDoctor(validDoctor(1));
        service.addDoctor(validDoctor(2));

        assertEquals(2, service.searchDoctor(null).size());
        assertEquals(2, service.searchDoctor("").size());
        assertEquals(2, service.searchDoctor("   ").size());
    }

    // --- findBySpecialization --------------------------------------------

    @Test
    public void findBySpecializationFiltersDoctors() throws Exception {
        service.addDoctor(validDoctor(1));
        Doctor pediatrician = validDoctor(2);
        pediatrician.setSpecialization(Specialization.PEDIATRICS);
        service.addDoctor(pediatrician);

        List<Doctor> cardiologists =
                service.findBySpecialization(Specialization.CARDIOLOGY);
        List<Doctor> pediatricians =
                service.findBySpecialization(Specialization.PEDIATRICS);

        assertEquals(1, cardiologists.size());
        assertEquals(1, cardiologists.get(0).getId());
        assertEquals(1, pediatricians.size());
        assertEquals(2, pediatricians.get(0).getId());
        assertTrue(service.findBySpecialization(Specialization.ENT).isEmpty());
        assertTrue(service.findBySpecialization(null).isEmpty());
    }

    // --- findAvailableDoctors --------------------------------------------

    @Test
    public void findAvailableDoctorsReturnsDoctorsWithExactSlot() throws Exception {
        LocalDateTime slot = LocalDateTime.of(2026, 12, 20, 9, 30);
        LocalDateTime otherSlot = LocalDateTime.of(2026, 12, 21, 14, 0);

        Doctor available = validDoctor(1);
        available.setAvailableSlots(List.of(slot, otherSlot));
        Doctor unavailable = validDoctor(2);
        unavailable.setAvailableSlots(List.of(otherSlot));
        service.addDoctor(available);
        service.addDoctor(unavailable);

        List<Doctor> result = service.findAvailableDoctors(slot);

        assertEquals(1, result.size());
        assertEquals(1, result.get(0).getId());
        assertTrue(service.findAvailableDoctors(
                LocalDateTime.of(2027, 1, 1, 8, 0)).isEmpty());
        assertTrue(service.findAvailableDoctors(null).isEmpty());
    }

    // --- getAverageConsultationFee ---------------------------------------

    @Test
    public void getAverageConsultationFeeReturnsZeroWhenNoDoctors() {
        assertEquals(new BigDecimal("0.00"), service.getAverageConsultationFee());
    }

    @Test
    public void getAverageConsultationFeeComputesAverage() throws Exception {
        Doctor first = validDoctor(1);
        first.setConsultationFee(new BigDecimal("200.00"));
        Doctor second = validDoctor(2);
        second.setConsultationFee(new BigDecimal("100.00"));
        Doctor third = validDoctor(3);
        third.setConsultationFee(new BigDecimal("250.00"));
        service.addDoctor(first);
        service.addDoctor(second);
        service.addDoctor(third);

        assertEquals(new BigDecimal("183.33"), service.getAverageConsultationFee());
    }

    @Test
    public void getAverageConsultationFeeIgnoresNullFees() throws Exception {
        service.addDoctor(validDoctor(1));
        Doctor withoutFee = validDoctor(2);
        withoutFee.setConsultationFee(null);
        // Bypass service validation to verify the average handles missing fees.
        repository.addDoctor(withoutFee);

        assertEquals(new BigDecimal("200.00"), service.getAverageConsultationFee());
    }

    // --- helpers ---------------------------------------------------------

    private static Doctor validDoctor(int id) {
        return new Doctor(id, "Alice", "Smith", 40, "555-0100",
                "alice@clinic.com", "123 Main St", Specialization.CARDIOLOGY,
                "MD", 12, new BigDecimal("200.00"));
    }

    private static void assertInvalidData(String expectedMessage,
                                          ThrowingRunnable action) {
        try {
            action.run();
            fail("Expected InvalidDataException with message: " + expectedMessage);
        } catch (InvalidDataException e) {
            assertEquals(expectedMessage, e.getMessage());
        } catch (Exception e) {
            fail("Expected InvalidDataException but got " + e.getClass().getName());
        }
    }

    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
