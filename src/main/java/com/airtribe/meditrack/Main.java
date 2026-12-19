package com.airtribe.meditrack;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.entity.*;
import com.airtribe.meditrack.event.ConsoleAppointmentListener;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.repository.CsvDoctorRepository;
import com.airtribe.meditrack.repository.InMemoryDoctorRepository;
import com.airtribe.meditrack.report.ClinicOverviewReport;
import com.airtribe.meditrack.service.*;
import com.airtribe.meditrack.util.DataStore;
import com.airtribe.meditrack.util.DateUtil;
import com.airtribe.meditrack.util.IdGenerator;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Scanner;

/** Menu-driven console application. Use --loadData to restore CSV-backed data. */
public final class Main {
    private Main() { }

    public static void main(String[] args) {
        System.out.println("========== " + Constants.APP_NAME + " Clinic Management ==========");
        boolean loadData = List.of(args).contains("--loadData");

        DoctorService doctorService = new DoctorService(loadData
                ? new CsvDoctorRepository(Constants.DOCTORS_FILE)
                : new InMemoryDoctorRepository());
        PatientService patientService = new PatientService(new DataStore<>());
        AppointmentService appointmentService = new AppointmentService(
                new DataStore<>(), patientService, doctorService);
        BillingService billingService = new BillingService(new DataStore<>(), appointmentService, doctorService);
        ConsoleAppointmentListener consoleListener = new ConsoleAppointmentListener();
        appointmentService.addListener(consoleListener);

        if (loadData) {
            patientService.loadFromCsv(Constants.PATIENTS_FILE);
            doctorService.getAllDoctors(); // force lazy load of CsvDoctorRepository first
            appointmentService.loadFromCsv(Constants.APPOINTMENTS_FILE);
            System.out.println("Existing CSV data loaded.");
        }

        try (Scanner scanner = new Scanner(System.in)) {
            boolean running = true;
            while (running) {
                printMenu();
                String choice = read(scanner, "Select option: ");
                try {
                    switch (choice) {
                        case "1" -> addPatient(scanner, patientService);
                        case "2" -> showPatients(patientService.getAllPatients());
                        case "3" -> searchPatients(scanner, patientService);
                        case "4" -> updatePatient(scanner, patientService);
                        case "5" -> deletePatient(scanner, patientService, appointmentService);
                        case "6" -> addDoctor(scanner, doctorService);
                        case "7" -> showDoctors(doctorService.getAllDoctors());
                        case "8" -> searchDoctors(scanner, doctorService);
                        case "9" -> bookAppointment(scanner, appointmentService);
                        case "10" -> showAppointments(appointmentService.getAllAppointments());
                        case "11" -> cancelAppointment(scanner, appointmentService);
                        case "12" -> confirmAppointment(scanner, appointmentService);
                        case "13" -> generateBill(scanner, billingService);
                        case "14" -> showBills(billingService.getAllBillSummaries());
                        case "15" -> updateDoctor(scanner, doctorService);
                        case "16" -> deleteDoctor(scanner, doctorService, appointmentService);
                        case "17" -> showAnalytics(doctorService, patientService, appointmentService);
                        case "18" -> scheduleReminder(scanner, appointmentService);
                        case "0" -> running = false;
                        default -> System.out.println("Please choose a valid menu option.");
                    }
                } catch (RuntimeException ex) {
                    System.out.println("Operation failed: " + ex.getMessage());
                }
            }
        }

        // Persist each module at a single application boundary.
        saveDoctors(doctorService);
        patientService.saveToCsv(Constants.PATIENTS_FILE);
        appointmentService.saveToCsv(Constants.APPOINTMENTS_FILE);
        appointmentService.removeListener(consoleListener);
        appointmentService.cancelReminders();
        System.out.println("Data saved. MediTrack closed.");
    }

    private static void printMenu() {
        System.out.println("\n--- PATIENTS ---\n1 Add patient\n2 List patients\n3 Search patients\n4 Update patient contact\n5 Delete patient");
        System.out.println("--- DOCTORS ---\n6 Add doctor\n7 List doctors\n8 Search doctors\n15 Update doctor\n16 Delete doctor");
        System.out.println("--- APPOINTMENTS & BILLING ---\n9 Book appointment\n10 List appointments\n11 Cancel appointment\n12 Confirm appointment\n13 Generate bill\n14 List bills\n17 Analytics\n18 Schedule 5-second reminder demo\n0 Save and exit");
    }

    private static void addPatient(Scanner sc, PatientService service) {
        String first = read(sc, "First name: ");
        String last = read(sc, "Last name: ");
        int age = readInt(sc, "Age: ");
        String phone = read(sc, "Phone (optional): ");
        String email = read(sc, "Email (optional): ");
        String address = read(sc, "Address (optional): ");
        String blood = read(sc, "Blood group (optional): ");
        String allergies = read(sc, "Allergies separated by ; (optional): ");
        String history = read(sc, "Medical history separated by ; (optional): ");
        String emergency = read(sc, "Emergency contact (optional): ");
        Patient p = new Patient(IdGenerator.getInstance().nextPatientId(), first, last, age,
                emptyToNull(phone), emptyToNull(email), emptyToNull(address), emptyToNull(blood),
                splitSemicolon(allergies), splitSemicolon(history), emptyToNull(emergency));
        System.out.println("Created: " + service.addPatient(p));
    }

    private static void showPatients(List<Patient> patients) {
        if (patients.isEmpty()) { System.out.println("No patients found."); return; }
        patients.forEach(System.out::println);
    }

    private static void searchPatients(Scanner sc, PatientService service) {
        System.out.println("Search by: 1=ID, 2=name/email/phone, 3=age range");
        String mode = read(sc, "Mode: ");
        List<Patient> results = switch (mode) {
            case "1" -> service.searchPatient(readInt(sc, "Patient ID: "));
            case "2" -> service.searchPatient(read(sc, "Search text: "));
            case "3" -> service.searchPatient(readInt(sc, "Minimum age: "), readInt(sc, "Maximum age: "));
            default -> List.of();
        };
        showPatients(results);
    }

    private static void updatePatient(Scanner sc, PatientService service) {
        int id = readInt(sc, "Patient ID: ");
        Patient existing = service.getPatientById(id).orElseThrow(() -> new InvalidDataException("Patient not found: " + id));
        Patient p = existing.clone();
        String phone = read(sc, "New phone (blank to keep): ");
        String email = read(sc, "New email (blank to keep): ");
        if (!phone.isBlank()) p.setPhone(phone);
        if (!email.isBlank()) p.setEmail(email);
        System.out.println("Updated: " + service.updatePatient(p));
    }

    private static void deletePatient(Scanner sc, PatientService service, AppointmentService appointments) {
        int id = readInt(sc, "Patient ID: ");
        if (appointments.hasActiveAppointmentsForPatient(id)) {
            System.out.println("Cannot delete: patient has a non-cancelled appointment.");
            return;
        }
        System.out.println(service.deletePatient(id) ? "Patient deleted." : "Patient not found.");
    }

    private static void addDoctor(Scanner sc, DoctorService service) {
        String first = read(sc, "First name: ");
        String last = read(sc, "Last name: ");
        int age = readInt(sc, "Age: ");
        String phone = read(sc, "Phone (optional): ");
        String email = read(sc, "Email (optional): ");
        String address = read(sc, "Address: ");
        Specialization specialization = Specialization.valueOf(read(sc, "Specialization (" +
                String.join(", ", java.util.Arrays.stream(Specialization.values()).map(Enum::name).toList()) + "): ").trim().toUpperCase());
        String qualification = read(sc, "Qualification: ");
        int experience = readInt(sc, "Years of experience: ");
        BigDecimal fee = new BigDecimal(read(sc, "Consultation fee: "));
        Doctor doctor = new Doctor(0, first, last, age, emptyToNull(phone), emptyToNull(email),
                address, specialization, qualification, experience, fee);
        System.out.println("Created: " + service.addDoctor(doctor));
    }

    private static void showDoctors(List<Doctor> doctors) {
        if (doctors.isEmpty()) { System.out.println("No doctors found."); return; }
        doctors.forEach(System.out::println);
    }

    private static void searchDoctors(Scanner sc, DoctorService service) {
        showDoctors(service.searchDoctor(read(sc, "Search doctor by name/specialization/qualification: ")));
    }


    private static void updateDoctor(Scanner sc, DoctorService service) {
        int id = readInt(sc, "Doctor ID: ");
        Doctor existing = service.getDoctorById(id)
                .orElseThrow(() -> new InvalidDataException("Doctor not found: " + id));
        Doctor replacement = existing.copy();
        String address = read(sc, "New address (blank to keep): ");
        String qualification = read(sc, "New qualification (blank to keep): ");
        String fee = read(sc, "New consultation fee (blank to keep): ");
        if (!address.isBlank()) replacement.setAddress(address);
        if (!qualification.isBlank()) replacement.setQualification(qualification);
        if (!fee.isBlank()) replacement.setConsultationFee(new BigDecimal(fee));
        System.out.println("Updated: " + service.updateDoctor(id, replacement));
    }

    private static void deleteDoctor(Scanner sc, DoctorService service, AppointmentService appointments) {
        int id = readInt(sc, "Doctor ID: ");
        if (appointments.hasActiveAppointmentsForDoctor(id)) {
            System.out.println("Cannot delete: doctor has a non-cancelled appointment.");
            return;
        }
        System.out.println(service.deleteDoctor(id) ? "Doctor deleted." : "Doctor not found.");
    }

    private static void bookAppointment(Scanner sc, AppointmentService service) {
        int patientId = readInt(sc, "Patient ID: ");
        int doctorId = readInt(sc, "Doctor ID: ");
        LocalDateTime slot = DateUtil.parseDateTime(read(sc, "Appointment date/time (yyyy-MM-dd HH:mm): "));
        String reason = read(sc, "Reason (optional): ");
        Appointment a = service.createAppointment(patientId, doctorId, slot, reason);
        System.out.println("Booked: " + a.getSummary());
    }

    private static void showAppointments(List<Appointment> appointments) {
        if (appointments.isEmpty()) { System.out.println("No appointments found."); return; }
        appointments.forEach(a -> System.out.println(a.getSummary()));
    }

    private static void cancelAppointment(Scanner sc, AppointmentService service) {
        Appointment a = service.cancelAppointment(readInt(sc, "Appointment ID: "));
        System.out.println("Cancelled: " + a.getSummary());
    }

    private static void confirmAppointment(Scanner sc, AppointmentService service) {
        Appointment a = service.confirmAppointment(readInt(sc, "Appointment ID: "));
        System.out.println("Confirmed: " + a.getSummary());
    }

    private static void generateBill(Scanner sc, BillingService service) {
        int appointmentId = readInt(sc, "Appointment ID: ");
        BigDecimal discount = new BigDecimal(read(sc, "Discount amount (0 if none): "));
        String typeInput = read(sc, "Bill type (1=CONSULTATION, 2=PROCEDURE): ");
        BillFactory.BillType type = "2".equals(typeInput)
                ? BillFactory.BillType.PROCEDURE : BillFactory.BillType.CONSULTATION;
        Bill bill = service.generateBillForAppointment(appointmentId, BillingService.DEFAULT_TAX_RATE,
                discount, type);
        System.out.println(bill.generateBill().formatLine());
    }

    private static void showBills(List<BillSummary> bills) {
        if (bills.isEmpty()) { System.out.println("No bills found."); return; }
        bills.forEach(b -> System.out.println(b.formatLine()));
    }


    private static void scheduleReminder(Scanner sc, AppointmentService service) {
        int id = readInt(sc, "Appointment ID: ");
        service.scheduleReminder(id, 5_000L);
        System.out.println("One-shot reminder scheduled in 5 seconds (demo only).");
    }

    private static void showAnalytics(DoctorService doctors, PatientService patients, AppointmentService appointments) {
        ClinicOverviewReport report = new ClinicOverviewReport(
                doctors.getAllDoctors().size(), patients.size(), appointments.getAllAppointments().size(),
                patients.getAverageAge(), doctors.getAverageConsultationFee(),
                appointments.appointmentsPerDoctor().appointmentCounts());
        System.out.print(report.render());
    }


    private static void saveDoctors(DoctorService service) {
        CsvDoctorRepository repository = new CsvDoctorRepository(Constants.DOCTORS_FILE);
        // Replace the persisted snapshot so a fresh run without --loadData does not retain stale records.
        for (Doctor previous : repository.getAllDoctors()) repository.deleteDoctor(previous.getId());
        for (Doctor doctor : service.getAllDoctors()) repository.addDoctor(doctor);
    }

    private static String read(Scanner sc, String prompt) { System.out.print(prompt); return sc.nextLine().trim(); }
    private static int readInt(Scanner sc, String prompt) { return Integer.parseInt(read(sc, prompt)); }
    private static String emptyToNull(String value) { return value == null || value.isBlank() ? null : value; }
    private static List<String> splitSemicolon(String value) {
        if (value == null || value.isBlank()) return List.of();
        return java.util.Arrays.stream(value.split(";")).map(String::trim).filter(s -> !s.isBlank()).toList();
    }
}
