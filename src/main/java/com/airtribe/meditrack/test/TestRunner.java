package com.airtribe.meditrack.test;

import com.airtribe.meditrack.entity.*;
import com.airtribe.meditrack.event.AppointmentListener;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.exception.AppointmentNotFoundException;
import com.airtribe.meditrack.repository.CsvDoctorRepository;
import com.airtribe.meditrack.repository.InMemoryDoctorRepository;
import com.airtribe.meditrack.service.*;
import com.airtribe.meditrack.report.ClinicOverviewReport;
import com.airtribe.meditrack.util.AppConfig;
import com.airtribe.meditrack.util.DataStore;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Manual integration tests. Run with: java ... com.airtribe.meditrack.test.TestRunner */
public final class TestRunner {
    private static int passed;
    private static int failed;
    private TestRunner() { }

    public static void main(String[] args) throws Exception {
        System.out.println("=== MediTrack Manual Integration Tests ===");
        PatientService patients = new PatientService(new DataStore<>());
        DoctorService doctors = new DoctorService(new InMemoryDoctorRepository());
        AppointmentService appointments = new AppointmentService(new DataStore<>(), patients, doctors);
        BillingService billing = new BillingService(new DataStore<>(), appointments, doctors);

        final Patient enteredPatient = new Patient(0, "Asha", "Rao", 29, "+91 98765 43210",
                "asha@example.com", "Chennai", "O+", List.of("dust"), List.of("routine check-up"), "9876500000");
        final Patient savedPatient = check("Patient create", () -> patients.addPatient(enteredPatient));
        check("Patient search by ID", () -> patients.searchPatient(savedPatient.getId()).size() == 1);
        check("Patient search by name", () -> patients.searchPatient("ash").size() == 1);
        check("Patient search by age range", () -> patients.searchPatient(25, 30).size() == 1);
        check("Patient average age", () -> patients.getAverageAge() == 29.0);
        check("Patient validation", () -> {
            expectInvalid(() -> patients.addPatient(new Patient(0, "", "Invalid", -1, null, null, null)));
            return true;
        });

        Patient patientClone = savedPatient.clone();
        patientClone.setAllergies(List.of("pollen"));
        check("Patient deep clone", () -> savedPatient.getAllergies().equals(List.of("dust"))
                && patientClone.getAllergies().equals(List.of("pollen")));
        check("Patient equals/hashCode", () -> savedPatient.equals(savedPatient.clone())
                && savedPatient.hashCode() == savedPatient.clone().hashCode());

        LocalDateTime slot = LocalDateTime.now().plusDays(2).withSecond(0).withNano(0);
        Doctor doctor = new Doctor(0, "Ravi", "Kumar", 45, "+91 98765 11111",
                "ravi@example.com", "Chennai", Specialization.CARDIOLOGY,
                "MD Cardiology", 15, new BigDecimal("500.00"), List.of(slot, slot.plusDays(1)));
        Doctor savedDoctor = check("Doctor create", () -> doctors.addDoctor(doctor));
        check("Doctor specialization stream filter", () -> doctors.findBySpecialization(Specialization.CARDIOLOGY).size() == 1);
        check("Doctor fee average", () -> doctors.getAverageConsultationFee().compareTo(new BigDecimal("500.00")) == 0);
        check("Doctor copy is detached", () -> {
            Doctor copy = savedDoctor.copy();
            copy.setAvailableSlots(new ArrayList<>());
            return savedDoctor.getAvailableSlots().size() == 2 && copy.getAvailableSlots().isEmpty();
        });

        AtomicInteger eventCount = new AtomicInteger();
        AppointmentListener listener = (event, appointment) -> eventCount.incrementAndGet();
        appointments.addListener(listener);
        Appointment appointment = check("Appointment creation", () -> appointments.createAppointment(
                savedPatient.getId(), savedDoctor.getId(), slot, "Annual check-up"));
        check("Observer receives booking event", () -> eventCount.get() == 1);
        int beforeReminder = eventCount.get();
        appointments.scheduleReminder(appointment.getId(), 10L);
        Thread.sleep(60L);
        check("TimerTask reminder invokes Observer", () -> eventCount.get() == beforeReminder + 1);
        Patient patientReplacement = savedPatient.clone();
        patientReplacement.setPhone("9876501234");
        patients.updatePatient(patientReplacement);
        check("Patient update keeps Appointment relationship live", () ->
                appointment.getPatient().getPhone().equals("9876501234"));
        Doctor doctorReplacement = savedDoctor.copy();
        doctorReplacement.setSpecialization(Specialization.NEUROLOGY);
        doctors.updateDoctor(savedDoctor.getId(), doctorReplacement);
        check("Doctor update keeps Appointment relationship live", () ->
                appointment.getDoctor().getSpecialization() == Specialization.NEUROLOGY);
        check("Appointment deep clone", () -> {
            Appointment clone = appointment.clone();
            clone.getPatient().setMedicalHistory(List.of("clone-only"));
            clone.getDoctor().setAvailableSlots(List.of());
            return appointment.getPatient().getMedicalHistory().equals(List.of("routine check-up"))
                    && appointment.getDoctor().getAvailableSlots().size() == 2;
        });
        check("Appointment conflict rejected", () -> {
            expectInvalid(() -> appointments.createAppointment(savedPatient.getId(), savedDoctor.getId(), slot, "Duplicate"));
            return true;
        });
        appointments.confirmAppointment(appointment.getId());
        check("Appointment confirmation", () -> appointment.getStatus() == AppointmentStatus.CONFIRMED);
        appointments.cancelAppointment(appointment.getId());
        check("Appointment cancellation", () -> appointment.getStatus() == AppointmentStatus.CANCELLED);
        check("Unknown appointment raises custom exception", () -> {
            try { appointments.cancelAppointment(99999); return false; }
            catch (AppointmentNotFoundException expected) { return true; }
        });
        Appointment rebooked = check("Cancelled appointment releases its slot", () ->
                appointments.createAppointment(savedPatient.getId(), savedDoctor.getId(), slot, "Rebooked"));
        int notified = eventCount.get();
        appointments.removeListener(listener);
        Appointment another = appointments.createAppointment(savedPatient.getId(), savedDoctor.getId(),
                slot.plusDays(1), "Follow-up");
        check("Observer removal", () -> eventCount.get() == notified);

        appointments.confirmAppointment(another.getId());
        Bill bill = billing.generateBillForAppointment(another.getId(), BigDecimal.ZERO);
        check("Bill factory creates consultation bill", () -> bill instanceof ConsultationBill);
        check("BillSummary is generated", () -> bill.generateBill().getTotalAmount().signum() > 0);
        Bill procedureBill = BillFactory.create(BillFactory.BillType.PROCEDURE, 999, another.getId(),
                new BigDecimal("500.00"), new BigDecimal("0.18"), BigDecimal.ZERO);
        check("Bill polymorphism", () -> procedureBill.generateBill().getTotalAmount()
                .compareTo(bill.generateBill().getTotalAmount()) > 0);

        Path temp = Files.createTempDirectory("meditrack-tests");
        Path doctorCsv = temp.resolve("doctors.csv");
        Doctor csvDoctor = new Doctor(77, "Jane", "Doe", 38, "555-0107",
                "jane@example.com", "12 Elm Street, Apt 4", Specialization.ENT,
                "MD, PhD", 9, new BigDecimal("175.50"), List.of(slot));
        CsvDoctorRepository csvDoctorRepository = new CsvDoctorRepository(doctorCsv);
        csvDoctorRepository.addDoctor(csvDoctor);
        Doctor csvReloaded = new CsvDoctorRepository(doctorCsv).getDoctorById(77).orElseThrow();
        check("Doctor CSV round-trip with comma values", () ->
                csvReloaded.getAddress().equals("12 Elm Street, Apt 4")
                        && csvReloaded.getQualification().equals("MD, PhD")
                        && csvReloaded.getAvailableSlots().equals(List.of(slot)));

        Path patientCsv = temp.resolve("patients.csv");
        patients.saveToCsv(patientCsv);
        PatientService reloadedPatients = new PatientService(new DataStore<>());
        reloadedPatients.loadFromCsv(patientCsv);
        check("Patient CSV round-trip", () -> reloadedPatients.getAllPatients().size() == 1
                && reloadedPatients.getPatientById(savedPatient.getId()).isPresent());
        Path appointmentCsv = temp.resolve("appointments.csv");
        appointments.saveToCsv(appointmentCsv);
        AppointmentService reloadedAppointments = new AppointmentService(new DataStore<>(), reloadedPatients, doctors);
        reloadedAppointments.loadFromCsv(appointmentCsv);
        check("Appointment CSV round-trip", () -> reloadedAppointments.getAllAppointments().size() == 3);

        DataStore<Patient> genericStore = new DataStore<>();
        genericStore.save(1, savedPatient.copyWithId(1));
        List<Patient> snapshot = genericStore.findAll();
        snapshot.clear();
        check("DataStore defensive list", () -> genericStore.size() == 1);

        check("Lazy AppConfig Singleton", () -> AppConfig.getInstance() == AppConfig.getInstance()
                && AppConfig.getInstance().getDataDirectory().isAbsolute());
        String report = new ClinicOverviewReport(doctors.getAllDoctors().size(), patients.size(),
                appointments.getAllAppointments().size(), patients.getAverageAge(),
                doctors.getAverageConsultationFee(), appointments.appointmentsPerDoctor().appointmentCounts())
                .render();
        check("Template Method report generation", () -> report.contains("MediTrack Clinic Overview")
                && report.contains("Doctors: 1") && report.contains("Generated:"));

        appointments.cancelReminders();
        System.out.printf("\nRESULT: %d passed, %d failed.%n", passed, failed);
        if (failed > 0) System.exit(1);
    }

    private static <T> T check(String name, ThrowingSupplier<T> action) {
        try {
            T result = action.get();
            passed++;
            System.out.println("[PASS] " + name);
            return result;
        } catch (Throwable ex) {
            failed++;
            System.out.println("[FAIL] " + name + " -> " + ex.getMessage());
            return null;
        }
    }

    private static void check(String name, ThrowingBoolean action) {
        check(name, () -> {
            if (!action.get()) throw new AssertionError("Assertion returned false");
            return Boolean.TRUE;
        });
    }

    private static void expectInvalid(Runnable action) {
        try { action.run(); throw new AssertionError("Expected InvalidDataException"); }
        catch (InvalidDataException expected) { /* expected */ }
    }

    @FunctionalInterface private interface ThrowingSupplier<T> { T get() throws Exception; }
    @FunctionalInterface private interface ThrowingBoolean { boolean get() throws Exception; }
}
