# MediTrack — Clinic & Appointment Management System

MediTrack is a menu-driven clinic management application implemented with Core Java 17. It manages patients, doctors, appointments and bills. The project is intentionally framework-free and demonstrates object-oriented programming, generic collections, custom exceptions, CSV persistence, cloning, concurrency primitives, streams, lambdas and design patterns.

> **Learning-project notice:** Use synthetic data only. This console application is not a production electronic medical record system and does not provide clinical decision support, access control, encryption, audit-grade retention or regulatory compliance.

## Features

- Patient CRUD and overloaded search by ID, name/contact text, and inclusive age range.
- Doctor CRUD, specialization search, availability lookup and fee analytics.
- Appointment booking, confirmation, cancellation, completion, doctor/patient conflict checks and observer notifications.
- Billing with an immutable `BillSummary`, `BigDecimal` arithmetic, a factory and polymorphic bill implementations.
- Deep cloning of Patient and Appointment objects.
- Generic, synchronized `DataStore<T>` backed by a `HashMap`.
- CSV persistence for doctors, patients and appointments. Existing records are restored when the application is launched with `--loadData`.
- Manual integration test runner that does not require JUnit or an LLM/network connection.

## Technology and prerequisites

- JDK 17 or newer
- Apache Maven 3.9 or newer
- IntelliJ IDEA, Eclipse, VS Code or another Java IDE

The Maven compiler is configured with `--release 17`. The source compiles with JDK 17 and later. Set `-Dmeditrack.dataDir=/path/to/data` to override the default CSV data directory.

## Build and run

From the project root:

```bash
mvn clean test
mvn package
java -jar target/meditrack-1.0-SNAPSHOT.jar
```

To restore data saved in the `data/` directory:

```bash
java -jar target/meditrack-1.0-SNAPSHOT.jar --loadData
```

The application saves the current doctor, patient and appointment datasets to CSV files when the user selects **0 — Save and exit**. If you start without `--loadData`, the in-memory session starts fresh and its data replaces the saved snapshot when you exit.

## Manual integration tests

The project includes a manual runner under `src/main/java`:

```bash
mvn package
java -cp target/classes com.airtribe.meditrack.test.TestRunner
```

It checks Patient CRUD/search/validation/deep-copy, Doctor operations, appointment booking and conflict detection, status transitions, Observer and TimerTask notifications, bill factory/strategy/polymorphism, CSV round-trips, the lazy Singleton, Template Method reporting and generic-store behavior. The current manual runner has 33 checks. It uses synthetic test data and needs no external services.

## Console menu

The menu supports:

| Menu item | Operation |
|---|---|
| 1–5 | Add, list, search, update and delete patients |
| 6–8 | Add, list and search doctors |
| 9–12 | Book, list, cancel and confirm appointments |
| 13–14 | Generate and list bills |
| 15–16 | Update and delete doctors |
| 17 | Clinic analytics (Template Method report) |
| 18 | Schedule a one-shot 5-second appointment reminder demo |
| 0 | Save and exit |

A new appointment starts in `PENDING`. Confirm it before generating a bill. Active appointments prevent another overlapping booking for the same doctor or patient. A cancelled appointment releases the slot.

Appointment time input uses `yyyy-MM-dd HH:mm`, for example `2027-01-14 10:30`.

## Project structure

```text
src/main/java/com/airtribe/meditrack/
├── App.java                         # Backward-compatible executable entry
├── Main.java                        # Menu and dependency composition
├── constants/Constants.java
├── entity/
│   ├── MedicalEntity.java           # Abstract root
│   ├── Person.java                  # Shared person attributes
│   ├── Doctor.java
│   ├── Patient.java
│   ├── Specialization.java
│   ├── Appointment.java
│   ├── AppointmentStatus.java
│   ├── Bill.java
│   ├── ConsultationBill.java
│   ├── ProcedureBill.java
│   └── BillSummary.java             # Immutable value object
├── event/
│   ├── AppointmentListener.java
│   ├── ConsoleAppointmentListener.java
│   └── AppointmentReminderTask.java
├── exception/
│   ├── InvalidDataException.java
│   └── AppointmentNotFoundException.java
├── interfaces/                      # 'interface' is a Java keyword
│   ├── Searchable.java
│   └── Payable.java
├── report/
│   ├── ReportTemplate.java            # Template Method
│   └── ClinicOverviewReport.java
├── repository/
│   ├── DoctorRepository.java
│   ├── InMemoryDoctorRepository.java
│   └── CsvDoctorRepository.java
├── service/
│   ├── DoctorService.java
│   ├── PatientService.java
│   ├── AppointmentService.java
│   ├── BillingService.java
│   └── BillFactory.java
├── test/TestRunner.java              # Manual integration tests
└── util/
    ├── DataStore.java
    ├── Validator.java
    ├── DateUtil.java
    ├── CSVUtil.java
    └── IdGenerator.java

docs/
├── Setup_Instructions.md
├── JVM_Report.md
├── Design_Decisions.md
├── DOCTOR_MODULE.md
├── PATIENT_MODULE.md
└── APPOINTMENT_MODULE.md
```

## Architecture and design patterns

- **Inheritance:** `MedicalEntity → Person → Doctor/Patient`; `MedicalEntity → Appointment/Bill`.
- **Abstraction:** `MedicalEntity`, `Person`, `DoctorRepository`, `Searchable` and `Payable` separate common contracts from implementations.
- **Singleton:** `IdGenerator` is an eager singleton with `AtomicInteger` ID sequences; `AppConfig` demonstrates the lazy initialization-on-demand holder idiom.
- **Factory:** `BillFactory` creates the consultation or procedure bill implementation.
- **Strategy:** `StandardBillingStrategy` and `ProcedureBillingStrategy` encapsulate different bill calculations.
- **Observer:** `AppointmentService` notifies registered `AppointmentListener` instances when an appointment is created, confirmed or cancelled; a `TimerTask` demonstrates a scheduled reminder.
- **Template Method:** `ReportTemplate.render()` fixes the report-generation sequence while `ClinicOverviewReport` supplies its report-specific body.
- **Polymorphism:** `ConsultationBill` and `ProcedureBill` override `generateBill()`; callers use the `Bill` abstraction.
- **Streams and lambdas:** used for patient searches, doctor specialization/fee queries, appointment lists and analytics.

## Persistence format

- `data/doctors.csv` — doctor records (including offered slots).
- `data/patients.csv` — patient records. Allergies and medical-history items are separated by semicolons.
- `data/appointments.csv` — appointment IDs and foreign-key IDs for doctor/patient references. Load Patients and Doctors before Appointments.

`CSVUtil` uses `String.split(",", -1)` and preserves trailing columns. In the Patient and Appointment files, module mappers sanitize commas inside fields; this is a deliberately simple learning-project CSV format. `CsvDoctorRepository` uses a quote-aware parser to round-trip doctor address/qualification values containing commas.

## Team ownership

The three detailed module implementation guides are included in `docs/`:

- `DOCTOR_MODULE.md`
- `PATIENT_MODULE.md`
- `APPOINTMENT_MODULE.md`

Use separate feature branches for module work, agree shared public signatures before development, and merge the Patient/shared foundation before completing Appointment integration. The integrated project in this archive is the consolidated working version.
