# MediTrack — Appointment & Billing Module Implementation Guide

**Owner:** Team Member 3 / Integration Owner  
**Branch:** `feature/appointment-module`  
**Primary packages:** `com.airtribe.meditrack.entity`, `com.airtribe.meditrack.service`, `com.airtribe.meditrack.interfaces`, `com.airtribe.meditrack.constants`, `com.airtribe.meditrack.util`, `com.airtribe.meditrack.exception`

## 1. Purpose and scope

Implement appointment scheduling and lifecycle management, appointment notifications, billing, and final application integration. This contributor owns the relationship among Doctor, Patient, Appointment, and Bill. Also coordinate the shared ID generator, constants, `Main.java`, and final `TestRunner.java` so the three modules can be demonstrated together.

The required application is a menu-driven Core Java clinic system. It must create, view, and cancel appointments; use `AppointmentStatus`; calculate billing/tax; and demonstrate the agreed OOP, collections, exceptions, patterns, and file-persistence behavior.

## 2. Files owned by this contributor

| File | Responsibility |
|---|---|
| `entity/Appointment.java` | Appointment entity with Doctor and Patient references; status and deep clone |
| `entity/AppointmentStatus.java` | `PENDING`, `CONFIRMED`, `CANCELLED` enum |
| `entity/Bill.java` | Base/abstract billing entity and `generateBill()` contract |
| `entity/BillSummary.java` | Immutable final billing summary |
| `entity/ConsultationBill.java` / `entity/ProcedureBill.java` | Optional concrete bill types that override `generateBill()` |
| `service/AppointmentService.java` | Create, view, cancel, list, conflict checks, sub-queries, billing orchestration |
| `interfaces/Payable.java` | Shared payment/billing contract |
| `util/IdGenerator.java` | Eager Singleton with AtomicInteger counters for doctor/patient/appointment/bill IDs |
| `util/AppConfig.java` (optional) | Lazy-holder Singleton example for read-only app configuration |
| `constants/Constants.java` | Shared file paths, configurable tax rate, menu/config constants |
| `exception/AppointmentNotFoundException.java` | Custom missing-appointment exception |
| `service/BillingStrategy.java` and implementations | Optional Strategy pattern for tax/discount calculation |
| `service/BillFactory.java` | Factory that creates the selected Bill subtype |
| `event/AppointmentListener.java`, `event/ConsoleAppointmentListener.java` | Observer contract and console notification listener |
| `Main.java` | Integrated menu-driven entry point; `--loadData` option |
| `test/TestRunner.java` | Consolidated manual test runner (no JUnit) |
| `test/AppointmentModuleTest.java` (optional) | Focused appointment/billing checks |

**Shared-file rule:** Patient owns `MedicalEntity`, `Person`, `Patient`, `DataStore<T>`, `Validator`, `DateUtil`, `CSVUtil`, and `InvalidDataException`. Doctor owns `Doctor`, `Specialization`, `DoctorService`, and `Searchable`. Consume their contracts; do not copy those classes.

## 3. `AppointmentStatus` enum

Package: `com.airtribe.meditrack.entity`

```java
public enum AppointmentStatus {
    PENDING,
    CONFIRMED,
    CANCELLED
}
```

Use the enum in Appointment, service logic, search/filtering, console display, and persistence. Never use arbitrary status strings. Invalid command-line or CSV values must become `InvalidDataException` (or a clearly reported import error).

## 4. `Appointment` entity

Package: `com.airtribe.meditrack.entity`

Recommended fields:

| Field | Type | Description |
|---|---|---|
| `id` | `int` | Immutable appointment identifier from IdGenerator |
| `patient` | `Patient` | Patient associated with the appointment |
| `doctor` | `Doctor` | Doctor selected for the appointment |
| `appointmentDateTime` | `LocalDateTime` | Scheduled date/time |
| `status` | `AppointmentStatus` | Initially `PENDING` or `CONFIRMED` according to the agreed workflow |
| `reason` | `String` | Optional short reason entered by user; demo text only |
| `createdAt` | `LocalDateTime` | Immutable creation time |

Implementation rules:

- Keep fields private; appointment ID and creation timestamp should not be mutable after construction.
- Require non-null Doctor and Patient references and a valid future appointment time (unless the group explicitly allows historic records during loading).
- Use constructors that call `super(id)` because the agreed design is for Appointment to extend `MedicalEntity` (not Person); implement `getDisplayName()` as an appointment label because MedicalEntity declares it abstract.
- Keep status changes in explicit methods such as `confirm()` and `cancel()`; enforce valid state transitions and do not permit a cancelled appointment to be confirmed again unless a new booking is created.
- Return a defensive or unmodifiable representation of nested mutable state.
- Override `toString()` for useful console output.

## 5. Deep clone requirement

Appointment must implement `Cloneable` and provide deep-copy semantics. A shallow clone would still share the same Patient and Doctor references, so it does not satisfy the requirement.

Recommended approach:

```java
@Override
public Appointment clone() {
    try {
        Appointment copy = (Appointment) super.clone();
        copy.patient = this.patient.clone();
        copy.doctor = this.doctor.copy(); // agree this signature with Doctor owner
        // LocalDateTime and enum are immutable and can be reused.
        return copy;
    } catch (CloneNotSupportedException ex) {
        throw new AssertionError(ex);
    }
}
```

This depends on the Patient contributor implementing a deep `Patient.clone()` and Doctor contributor supplying `Doctor.copy()` (or another agreed deep-copy method). If the exact API differs, update the method call only after agreement. Treat a clone as a detached snapshot that preserves the original IDs for comparison/testing; do not insert it as a second record in DataStore. If the application needs a new persisted appointment, construct it with fresh IDs through the service instead of storing a clone.

Test it by cloning an appointment, mutating the cloned Patient's list fields and Doctor's available-slot list, and proving the original appointment's nested objects are unchanged.

## 6. `AppointmentService` responsibilities

Package: `com.airtribe.meditrack.service`

Inject stores/services through the constructor; avoid reaching into private collections.

Recommended operations:

```java
Appointment createAppointment(int patientId, int doctorId,
                              LocalDateTime slot, String reason);
Optional<Appointment> getAppointmentById(int appointmentId);
List<Appointment> getAllAppointments();
List<Appointment> getAppointmentsByPatient(int patientId);
List<Appointment> getAppointmentsByDoctor(int doctorId);
Appointment cancelAppointment(int appointmentId);
Appointment confirmAppointment(int appointmentId); // useful if created PENDING
List<LocalDateTime> suggestAvailableSlots(int doctorId, LocalDate date);
BillSummary generateBill(int appointmentId);
```

### Booking rules

1. Confirm that both Patient and Doctor exist.
2. Validate the date/time with shared `DateUtil` and check that it is in the future for a new booking.
3. Confirm that the Doctor offers the requested slot if doctor availability is modeled.
4. Reject a conflict when the same Doctor already has a `PENDING` or `CONFIRMED` appointment at the same slot.
5. Reject a conflict when the same Patient already has a `PENDING` or `CONFIRMED` appointment at the same slot.
6. A `CANCELLED` appointment does not block the slot.
7. Make conflict-check plus save atomic at service level (for this single-process learning app, a synchronized `createAppointment` is adequate when all calls go through the same service instance).
8. Set initial status consistently. Recommended workflow: create as `PENDING`; an explicit confirmation action sets `CONFIRMED`. If the UI does not expose a confirmation action, document why creation directly sets `CONFIRMED`.
9. On cancellation, update status to `CANCELLED`; do not physically delete the appointment because history is useful for reporting.
10. Notify registered observers after successful creation, confirmation, and cancellation.

### Search and listing

- Use ArrayList/List for returned result collections and the shared `DataStore<Appointment>` for storage.
- Filter by patient, doctor, date, and status using streams/lambdas where appropriate.
- Provide a Comparator for sorting by date/time.
- Analytics can show appointments per doctor using `groupingBy` and `counting` streams.

## 7. Billing design

Billing is in scope because the project summary includes billing and the detailed requirements require a Bill, an immutable BillSummary, a Payable interface, tax calculations, and optional Strategy/Factory patterns.

### 7.1 `Payable` interface

Package: `com.airtribe.meditrack.interfaces` (not `interface`; see Java package note below).

Proposed contract:

```java
public interface Payable {
    BillSummary generateBill();
    boolean isPaid();
    void markPaid();
}
```

Keep payment state separate from immutable monetary calculations where possible. If `markPaid()` changes state, document that the Bill is mutable while BillSummary remains immutable.

### 7.2 `Bill` and `BillSummary`

- `Bill` represents a bill associated with an appointment and implements `Payable`.
- `BillSummary` must be `final`, have only `private final` fields, no setters, and defensive handling for mutable fields. Prefer `BigDecimal` for all currency values.
- Suggested BillSummary fields: `billId`, `appointmentId`, `baseAmount`, `taxRate`, `taxAmount`, `totalAmount`, `generatedAt`.
- Compute tax as `baseAmount.multiply(taxRate)` and round to two decimal places using an explicit `RoundingMode`.
- Keep the configured tax rate in `Constants`; the sample value is a demonstration configuration only and must be confirmed by the group/instructor. Do not represent the sample rate as legal or real-world tax advice.

### 7.3 Demonstrate overriding `generateBill()`

Create concrete billing variants (for example `ConsultationBill` and `ProcedureBill`) that extend `Bill` and override `generateBill()` with their own base-amount calculation. Keep the variants small and explain the difference in JavaDoc. If the assignment does not require procedure charges, use two clearly named demo bill types with simple calculation differences and document that these are sample rules only.

### 7.4 Strategy and Factory patterns (Bonus B)

- `BillingStrategy` encapsulates calculation of tax/discount/final amount.
- Provide at least two strategies that can be selected at runtime (e.g., `StandardBillingStrategy` and `NoTaxDemoStrategy`; label the latter as a demonstration, not a real tax treatment).
- `BillFactory` selects and constructs the appropriate Bill subclass from a simple bill type enum/string validated at the boundary.
- The caller depends on `Bill`/`Payable`, not concrete billing classes. Adding a new bill type should not require rewriting AppointmentService.

## 8. Observer pattern for appointment reminders (Bonus B)

Create a small observer contract:

```java
public interface AppointmentListener {
    void onAppointmentEvent(String eventType, Appointment appointment);
}
```

AppointmentService maintains listeners and exposes `addListener` / `removeListener`. Notify them after successful state changes. Implement `ConsoleAppointmentListener` that prints a reminder-like message for booking/confirmation/cancellation.

Demonstrate in Main:

1. Register ConsoleAppointmentListener.
2. Create or confirm an appointment and show notification.
3. Remove the listener.
4. Cancel another appointment and show that the removed listener receives no notification.

Do not put console printing inside Appointment entity or core validation methods.

### TimerTask / concurrency demonstration

Add `event/AppointmentReminderTask.java extends TimerTask` as a small learning demonstration. It should hold an `Appointment` snapshot and an `AppointmentListener`, call the listener from `run()`, and be scheduled with a daemon `Timer` in a short demo (for example, a few seconds after booking). Cancel the Timer/TimerTask when the demo exits. Clearly label this as an in-memory demonstration: a production reminder scheduler would need durable scheduling and restart recovery. Use `AtomicInteger` in IdGenerator and synchronized storage/booking operations to demonstrate the other introductory concurrency topics; do not create unbounded threads.

## 9. Shared utilities owned by this contributor

### 9.1 `IdGenerator`

Use `AtomicInteger` counters for doctor, patient, appointment, and bill IDs, wrapped in an eager Singleton instance:

```java
public final class IdGenerator {
    private static final IdGenerator INSTANCE = new IdGenerator();
    private final AtomicInteger doctor = new AtomicInteger(1);
    private final AtomicInteger patient = new AtomicInteger(1);
    private final AtomicInteger appointment = new AtomicInteger(1);
    private final AtomicInteger bill = new AtomicInteger(1);

    private IdGenerator() { }
    public static IdGenerator getInstance() { return INSTANCE; }
    public int nextDoctorId() { return doctor.getAndIncrement(); }
    public int nextPatientId() { return patient.getAndIncrement(); }
    public int nextAppointmentId() { return appointment.getAndIncrement(); }
    public int nextBillId() { return bill.getAndIncrement(); }
}
```

If loading data from CSV, add methods to advance each counter beyond the maximum loaded ID to avoid collisions. Demonstrate `AtomicInteger` and static initialization. The code above is an eager Singleton. A lazy-holder Singleton for AppConfig is described below as the optional lazy example; do not add competing ID generators. All other modules must call the singleton instance (`IdGenerator.getInstance().nextPatientId()`, `nextDoctorId()`, etc.), not static counter methods.

#### Optional lazy Singleton: `AppConfig`

If the grading discussion expects both eager and lazy examples, add `util/AppConfig.java` using the Initialization-on-demand holder idiom. Keep it read-only after initialization. `IdGenerator` remains the eager Singleton; do not make ID allocation depend on two alternative generators.

```java
public final class AppConfig {
    private AppConfig() { }
    private static class Holder {
        private static final AppConfig INSTANCE = new AppConfig();
    }
    public static AppConfig getInstance() { return Holder.INSTANCE; }
}
```

## 9.2 `Constants`

Define `public static final` file paths and application settings. Use a static initialization block to initialize derived paths/configuration (for example, data directory and file paths) so the static-block requirement is visible; document why it runs once at class initialization. Include a configurable tax rate used by billing. Keep all file paths centralized.

## 10. Persistence and command-line integration (Bonus A)

Patient contributor owns CSVUtil. Each entity module owns its own row mapping and file name:

- Doctor contributor: Doctor CSV mapper.
- Patient contributor: Patient CSV mapper.
- Appointment contributor: Appointment CSV mapper.

Appointment row should store IDs for nested references rather than duplicate full Doctor/Patient records:

```text
id,patientId,doctorId,appointmentDateTime,status,reason,createdAt
```

On load, load Doctors and Patients first, then appointments, and resolve patientId/doctorId against their stores. Reject or report rows whose referenced IDs do not exist.

`Main.main(String[] args)` must check for `--loadData`. When present, load persisted files in dependency order before displaying the menu. Keep command-line parsing in Main, not in services. Use try-with-resources through CSVUtil and report I/O errors clearly.

## 11. `Main.java` menu and integration flow

Suggested menu:

```text
===== MediTrack =====
1. Add Doctor
2. List/Search Doctors
3. Add Patient
4. List/Search Patients
5. Book Appointment
6. View Appointments
7. Cancel Appointment
8. Generate Bill
9. Save Data
0. Exit
```

Main responsibilities:

- Create shared stores and services once and inject dependencies.
- Register appointment observers.
- Parse menu choices and user input; delegate validation and business logic to services.
- Use `Scanner` carefully (avoid nextInt/nextLine newline bugs); close it once at program exit.
- Catch expected custom exceptions at the UI boundary and print readable messages.
- Never duplicate business rules in Main.
- On save/exit, persist all three datasets if Bonus A is enabled.
- Support `--loadData` as specified.

## 12. Package correction and final structure

The supplied brief lists a package folder named `interface`. This is not a legal Java package segment because `interface` is a reserved keyword. Use `interfaces` instead:

```text
src/main/java/com/airtribe/meditrack/
├── Main.java
├── constants/Constants.java
├── entity/MedicalEntity.java
├── entity/Person.java
├── entity/Doctor.java
├── entity/Patient.java
├── entity/Appointment.java
├── entity/AppointmentStatus.java
├── entity/Specialization.java
├── entity/Bill.java
├── entity/BillSummary.java
├── service/DoctorService.java
├── service/PatientService.java
├── service/AppointmentService.java
├── service/BillingStrategy.java
├── service/BillFactory.java
├── util/Validator.java
├── util/DateUtil.java
├── util/CSVUtil.java
├── util/IdGenerator.java
├── util/AppConfig.java (optional lazy Singleton)
├── util/DataStore.java
├── interfaces/Searchable.java
├── interfaces/Payable.java
├── exception/AppointmentNotFoundException.java
├── exception/InvalidDataException.java
├── event/AppointmentListener.java
├── event/ConsoleAppointmentListener.java
├── event/AppointmentReminderTask.java
├── util/AbstractCsvImporter.java (optional Template Method)
├── entity/ConsultationBill.java (if using concrete bill subtype)
├── entity/ProcedureBill.java (if using concrete bill subtype)
└── test/TestRunner.java
```

If Maven is used, keep source under `src/main/java` and tests under `src/test/java` or follow the instructor's required layout. The supplied brief shows `test/TestRunner.java` under the base source tree; follow the agreed repository layout consistently.

## 13. Manual test checklist

- Create appointment for valid existing Doctor and Patient.
- Reject unknown Doctor ID and Patient ID.
- Reject invalid/past appointment time.
- Reject overlapping active appointments for the same Doctor.
- Reject overlapping active appointments for the same Patient.
- Verify cancelled appointments do not block the slot.
- Retrieve by ID, list all, filter by patient/doctor/status/date.
- Cancel appointment and verify status is `CANCELLED`; verify history remains.
- Reject unknown appointment ID with `AppointmentNotFoundException`.
- Deep-clone Appointment; prove nested Patient lists and Doctor available slots are independent.
- Generate bill and verify base, tax, total, scale, and rounding.
- Verify BillSummary is immutable (no setters; final class/fields).
- Verify different Bill subclasses override `generateBill()` and dynamic dispatch works through `Bill` or `Payable` references.
- Switch BillingStrategy and verify the selected strategy is applied.
- Verify BillFactory creates the expected subtype.
- Register/remove observer and confirm notifications stop after removal.
- Save/load appointments and resolve doctor/patient references by ID.
- Run Main with and without `--loadData`.
- Verify ID counters continue beyond IDs restored from saved data.

## 14. Consolidated manual `TestRunner`

The final TestRunner is owned by this contributor but must include test cases supplied by all three contributors. It should print `PASS` or `FAIL` for each requirement and a final count. It must not require JUnit.

Suggested groups:

- Doctor: create/search/specialization/fee/availability/validation.
- Patient: CRUD/overloaded search/deep clone/CSV/validation.
- Appointment: scheduling conflicts/status transitions/deep clone/billing/observer/persistence.
- Shared: inheritance, dynamic dispatch, enum parsing, DataStore generic behavior, exception chaining, AtomicInteger uniqueness.

Use synthetic data only. Do not put real patient details in sample logs, repository fixtures, or walkthrough videos.

## 15. Integration contract and ownership boundaries

Required dependencies from the other contributors:

```java
// Doctor contributor
Optional<Doctor> getDoctorById(int doctorId);
Doctor copy();
List<Doctor> findAvailableDoctors(LocalDateTime slot);

// Patient contributor
Optional<Patient> getPatientById(int patientId);
Patient clone();

// Shared storage from Patient contributor
DataStore<Appointment> can be constructed with the same save/find/list/update/delete contract.

// Shared utilities from Patient contributor
DateUtil.parseDateTime(...);
CSVUtil.readLines(...);
CSVUtil.writeLines(...);
Validator.requireNotBlank(...);
```

This contributor must publish the `Appointment` and `AppointmentService` signatures early. Doctor/Patient deletion should coordinate with active appointments; do not allow broken object references.

## 16. Git and handoff checklist

- Work on `feature/appointment-module`.
- Build against stable Doctor/Patient contracts; use temporary test doubles only on the branch and remove them before merge.
- Commit Appointment entity/status, service scheduling, billing, observer, shared ID/config, Main, and TestRunner in separate commits.
- Do not modify Doctor.java or Patient.java directly. Request changes through their owners.
- Merge the other module PRs before final integration; resolve conflicts in Main/TestRunner only with the group.
- Record design choices in `docs/Design_Decisions.md`.

## 17. Definition of done

- Appointment create/view/cancel and status transitions work.
- Scheduling validates both patient and doctor and prevents active-slot conflicts.
- Appointment deep cloning copies nested Patient and Doctor data.
- Billing uses BigDecimal and generates immutable BillSummary.
- `generateBill()` overriding/dynamic dispatch is demonstrated.
- At least two patterns are demonstrably used; recommended: Singleton (IdGenerator), Factory (BillFactory), Strategy (BillingStrategy), and Observer (appointment notifications). For a Template Method demonstration, optionally create an `AbstractCsvImporter<T>` whose final `load()` method sequences read/header-check/row-parse/validation while entity-specific importers override `parseRow()`.
- Main is menu-driven and supports `--loadData` when persistence is enabled.
- Consolidated TestRunner covers all three modules; README/demo instructions and sample output are ready.

## 18. Project-wide deliverables assigned to this contributor

As integration owner, complete and assemble:

- `docs/Design_Decisions.md`: package correction (`interfaces`), inheritance hierarchy, shared DataStore design, selected patterns (Singleton, Factory, Strategy, Observer), persistence format, cloning decisions, and trade-offs.
- Final `README.md`: combine Doctor and Patient sections supplied by the other contributors with Appointment/billing behavior, build/run instructions, menu guide, sample run outputs, and the selected bonus features.
- Final `test/TestRunner.java`: call all module APIs and print clear `PASS`/`FAIL` results without JUnit.
- Optional group extras: UML class diagram and 2–3 minute walkthrough video.

The group will target these two primary bonus features: **A. File I/O & persistence** and **B. Design Patterns**. Use streams/lambdas in Doctor, Patient, and Appointment queries as required by the Java 8+ learning objectives; treat the full analytics set under Bonus D (including appointment counts per doctor) as a stretch goal if time permits.

## 19. Recommended group integration sequence

1. **Contract freeze:** all three contributors agree package names, entity constructors, IDs, service signatures, enum values, and exception behavior before implementation diverges.
2. **Foundation first:** Patient contributor publishes `MedicalEntity`, `Person`, `DataStore<T>`, `Validator`, `DateUtil`, `CSVUtil`, and `InvalidDataException` signatures. This unblocks Doctor and Appointment work.
3. **Doctor and Patient modules:** Doctor and Patient contributors finish their own entities/services against the shared contracts and merge their branches.
4. **Appointment integration:** Appointment contributor wires DoctorService, PatientService, AppointmentService, billing, observers, ID generation, and Main.
5. **Persistence:** all three CSV mappers are connected. Load Doctors and Patients before Appointments because Appointment rows refer to Doctor and Patient IDs.
6. **Regression:** run the consolidated TestRunner; fix failing boundary cases before polishing documentation.
7. **Release:** update README, JVM/setup/design docs, sample outputs, and create a tagged final commit.

## 20. Final group acceptance checklist

- [ ] Package root is `com.airtribe.meditrack`; source folders and package declarations match.
- [ ] Use `interfaces`, not `interface`, as the package name because `interface` is a Java keyword.
- [ ] `MedicalEntity → Person → Doctor/Patient` inheritance compiles and demonstrates dynamic dispatch.
- [ ] Doctor and Patient CRUD and required search operations work.
- [ ] Appointment create/view/cancel works with `AppointmentStatus` and prevents conflicting active bookings.
- [ ] Billing produces an immutable `BillSummary` using BigDecimal and demonstrates `generateBill()` overriding.
- [ ] `DataStore<T>` is used by all three services; ArrayList and HashMap use is visible and purposeful.
- [ ] Patient and Appointment deep-copy tests prove nested mutable objects are not shared.
- [ ] Invalid data and missing appointments use the agreed custom exceptions.
- [ ] At least two selected bonus areas (persistence and design patterns) are complete and demonstrated.
- [ ] README, JVM report, setup instructions with screenshots, design decisions, and manual TestRunner are present.
- [ ] Git history shows three feature branches and readable commits; no credentials or real patient data are committed.
