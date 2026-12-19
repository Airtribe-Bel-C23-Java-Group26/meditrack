# MediTrack Design Decisions

## 1. Package layout

The root package is `com.airtribe.meditrack`. The assignment sheet labels a package `interface`, but `interface` is a reserved Java keyword and cannot be used as a package segment. The project therefore uses `interfaces` for `Searchable` and `Payable`.

Maven source files live under `src/main/java`; Maven tests live under `src/test/java`. The manual `TestRunner` is in the application source tree so it can be run without JUnit.

## 2. Entity hierarchy

```text
             MedicalEntity (abstract)
               /      |       \
          Person   Appointment   Bill (abstract)
           /  \
       Doctor  Patient
```

`MedicalEntity` holds a stable integer ID and immutable creation timestamp. `Person` centralizes first/last name, age, phone, email and address. Doctor and Patient extend Person. Appointment and Bill are separate MedicalEntity types.

Non-positive IDs are allowed only for transient, not-yet-saved Doctor/Patient objects used by service APIs that assign IDs. `DataStore` refuses non-positive IDs. IDs cannot be changed after construction.

## 3. Shared data store

`DataStore<T extends MedicalEntity>` uses a `HashMap<Integer,T>` and synchronized public methods. It supports save/find/update/delete/list, predicate filtering, and a defensive list snapshot. PatientService and AppointmentService use it directly. `InMemoryDoctorRepository` uses the same generic store behind the `DoctorRepository` abstraction to preserve a swappable in-memory/CSV repository implementation.

The store is thread-safe for individual operations; it does not provide multi-store transactions. AppointmentService synchronizes the booking operation so its validation-and-save flow is atomic within the single application instance.

## 4. Validation and exceptions

`Validator` centralizes text, phone, email, numeric and appointment time-range rules. Service boundaries validate entities before persistence. `InvalidDataException` is unchecked to simplify console/service APIs and supports a cause for exception chaining. `AppointmentNotFoundException` distinguishes missing appointment lookups.

## 5. Patient cloning and data exposure

Patient uses deep cloning for allergies and medical-history lists. Its getters return immutable snapshots and setters copy incoming collections. `equals`/`hashCode` use the stable Patient ID. Patient console `toString()` intentionally avoids printing phone, email, allergies or medical history.

Appointment cloning creates a cloned Patient and copied Doctor. The `LocalDateTime` and enum values are immutable and safely reused. A clone is a detached snapshot and is not automatically inserted into a repository.

## 6. Appointment lifecycle and status

Appointment status is an enum: `PENDING`, `CONFIRMED`, `CANCELLED`, and `COMPLETED`. A new appointment starts pending. The console exposes explicit confirm and cancel operations. Billing requires confirmed/completed status. Cancelled appointments do not block overlapping future slots.

Appointments hold Doctor and Patient object references for a self-contained in-memory domain relationship. CSV persistence stores their IDs and resolves those IDs on load. Load order is Patient and Doctor before Appointment.

## 7. Billing

Money is represented with `BigDecimal` for consultation fee, bill values, tax and discount. `BillSummary` is a final immutable value object. `Bill` is abstract and implements `Payable`; `ConsultationBill` and `ProcedureBill` override `generateBill()`. `BillFactory` chooses the concrete bill type. The procedure bill adds a documented 10% facility component before tax.

## 8. Design patterns and concurrency

- **Singleton (eager):** `IdGenerator` is initialized when its class is loaded and uses independent `AtomicInteger` counters.
- **Singleton (lazy):** `AppConfig` uses the initialization-on-demand holder idiom. The singleton is created only when first requested and remains thread-safe without explicit synchronization.
- **Factory:** `BillFactory` returns a `ConsultationBill` or `ProcedureBill` based on the requested bill type.
- **Strategy:** `StandardBillingStrategy` and `ProcedureBillingStrategy` provide different bill-total algorithms. The selected strategy is injected into each concrete bill.
- **Observer:** `AppointmentService` manages `AppointmentListener` subscribers and emits create/confirm/cancel events.
- **Template Method:** `ReportTemplate.render()` defines the report rendering sequence; `ClinicOverviewReport` implements the title and body steps.
- **Concurrency:** `DataStore` uses synchronized methods, appointment booking is synchronized, `CopyOnWriteArrayList` stores listeners, and `IdGenerator` uses AtomicInteger. `AppointmentReminderTask` demonstrates TimerTask scheduling as a learning helper.

## 9. CSV persistence

The selected persistence bonus is file-based CSV. Patient and Appointment modules use the shared `CSVUtil`; the Doctor module's repository uses a quote-aware parser to round-trip values containing commas. Patient/Appointment mappers sanitize commas in free-text fields and use semicolons for collection-valued Patient fields. This is intentionally a small teaching format, not a full RFC-compliant CSV library.

The `--loadData` argument restores persisted Patient and Appointment rows; Doctor's CSV repository is selected for the load-data mode. On exit, the current data snapshot is written to the `data/` folder.

## 10. Scope limitations

MediTrack is a Core Java learning project. It uses synthetic records, local CSV files and an in-memory store. It is not suitable for real patient data or production clinical workflows. It does not implement authentication, authorization, encryption, audit-grade logging, database transactions, regulatory compliance or medical decision support.
