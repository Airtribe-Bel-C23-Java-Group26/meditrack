# MediTrack — Doctor Module Implementation Guide

**Owner:** Team Member 1  
**Branch:** `feature/doctor-module`  
**Primary packages:** `com.airtribe.meditrack.entity`, `com.airtribe.meditrack.service`, `com.airtribe.meditrack.interfaces`

## 1. Purpose and scope

Implement the doctor side of MediTrack: doctor data, specialization, doctor CRUD/search, availability information consumed by appointment scheduling, and doctor-oriented stream operations. The module must integrate with `Patient`, `Appointment`, and the shared `DataStore<T>` without owning or modifying those modules' implementation files.

The overall application is a Core Java clinic and appointment management system. Keep this module framework-free and compatible with the agreed JDK version (JDK 17 is recommended; JDK 8+ language features such as streams and lambdas are part of the learning objectives).

## 2. Files owned by this contributor

| File | Responsibility |
|---|---|
| `entity/Doctor.java` | Doctor entity extending `Person`; encapsulated doctor information and availability |
| `entity/Specialization.java` | Enum of doctor specializations |
| `service/DoctorService.java` | Doctor CRUD, lookup, search, availability queries, stream-based doctor operations |
| `interfaces/Searchable.java` | Shared search contract used by Doctor and Patient; agree its signature with the Patient contributor before implementation |
| `test/DoctorModuleTest.java` (optional) | Focused manual checks for doctor operations; final consolidated runner is owned by the integration owner |

**Shared-file rule:** Do not independently create or edit `Person.java`, `MedicalEntity.java`, `DataStore.java`, `Validator.java`, `DateUtil.java`, `IdGenerator.java`, `Constants.java`, `Main.java`, or `TestRunner.java`. Use the contracts below and raise a change request rather than changing a shared signature unilaterally.

## 3. Agreed class design

### 3.1 `Specialization` enum

Suggested values (extend only after agreement):

```java
public enum Specialization {
    GENERAL_PRACTICE,
    CARDIOLOGY,
    DERMATOLOGY,
    PEDIATRICS,
    ORTHOPEDICS,
    NEUROLOGY,
    GYNECOLOGY,
    ENT
}
```

Store the enum in `entity/Specialization.java`. Do not store specialization as arbitrary free-form strings. Convert console text with `Specialization.valueOf(input.trim().toUpperCase())` and translate invalid values into `InvalidDataException` using the shared validation approach.

### 3.2 `Doctor` entity

Package: `com.airtribe.meditrack.entity`

Inheritance agreed by the group:

```text
MedicalEntity (abstract)
        |
      Person (abstract)
        |
      Doctor
```

`MedicalEntity` and `Person` are shared base classes owned by the Patient contributor. Doctor must extend the agreed `Person` constructor and must not duplicate common fields such as ID, name, age, phone, email, or address.

Recommended Doctor-specific fields:

| Field | Type | Rule |
|---|---|---|
| `specialization` | `Specialization` | Required, non-null |
| `qualification` | `String` | Required, non-blank |
| `yearsOfExperience` | `int` | Zero or greater |
| `consultationFee` | `BigDecimal` | Zero or greater; use `BigDecimal`, not `double`, for money |
| `availableSlots` | `List<LocalDateTime>` | Optional list of offered slots; copy incoming list to avoid leaking mutable state |

Implementation expectations:

- Keep fields `private`; provide getters and only the setters/update methods the team agrees are needed.
- Validate all incoming values through the shared `Validator`; do not spread ad hoc validation through the console menu.
- Use `super(...)` for the inherited `Person` fields and `this(...)` for constructor chaining where useful.
- Override `getDisplayName()` if the base type requires it, and provide a useful `toString()` for console output.
- Do not expose a mutable `availableSlots` list directly. Return an unmodifiable view or defensive copy.
- Provide a copy constructor or `copy()` method that copies the availability list. Appointment deep-copy logic may call this; agree the exact method name with the Appointment contributor.
- Implement `Searchable` and its agreed matching method. Search should cover appropriate doctor fields (name, specialization, qualification), not internal or sensitive fields.

Example constructor shape (adapt to the final shared `Person` signature):

```java
public Doctor(int id, String name, int age, String phone, String email,
              String address, Specialization specialization,
              String qualification, int yearsOfExperience,
              BigDecimal consultationFee,
              List<LocalDateTime> availableSlots) {
    super(id, name, age, phone, email, address);
    // validate and assign doctor-specific fields
}
```

### 3.3 `Searchable` interface (shared)

Package should be `com.airtribe.meditrack.interfaces`.

The assignment brief labels this package `interface`, but `interface` is a reserved Java keyword and cannot be used as a package segment. Use `interfaces` instead and record the correction in `docs/Design_Decisions.md`.

Proposed contract:

```java
public interface Searchable {
    boolean matches(String query);

    default boolean containsIgnoreCase(String value, String query) {
        return value != null && query != null
                && value.toLowerCase().contains(query.toLowerCase());
    }
}
```

Doctor and Patient both implement `matches(String query)`. Confirm this signature with the Patient contributor before coding it. Keep the interface small; do not place persistence or service logic in it.

## 4. `DoctorService` responsibilities

Package: `com.airtribe.meditrack.service`

Inject the shared `DataStore<Doctor>` through the constructor. The service must not instantiate a second doctor collection or access Patient/Appointment internals. For an update, call the agreed `DataStore.update(id, doctor)` method rather than overwriting the underlying map.

Recommended public operations:

```java
Doctor addDoctor(Doctor doctor);
Doctor updateDoctor(Doctor doctor);
boolean deleteDoctor(int doctorId);
Optional<Doctor> getDoctorById(int doctorId);
List<Doctor> getAllDoctors();
List<Doctor> searchDoctor(String query);
List<Doctor> findBySpecialization(Specialization specialization);
List<Doctor> findAvailableDoctors(LocalDateTime slot);
BigDecimal getAverageConsultationFee();
```

Functional expectations:

1. **Create:** Main/the composition layer obtains an ID through `IdGenerator.getInstance().nextDoctorId()` before constructing the Doctor. DoctorService validates the completed object, rejects duplicate IDs, saves it into `DataStore<Doctor>`, and returns it.
2. **Read:** look up by ID and return `Optional<Doctor>` or the team's agreed not-found result. Do not return `null`.
3. **Update:** require an existing doctor; update only permitted fields and preserve the immutable ID.
4. **Delete:** remove the doctor by ID. Agree with Appointment owner whether deletion must be blocked when future confirmed appointments exist; recommended behavior is to block deletion until appointments are cancelled or handled explicitly.
5. **Search:** support partial, case-insensitive matches by name, specialization, and qualification. Return an empty list when there are no matches.
6. **Specialization filter:** use `Specialization` enum equality, not string comparisons.
7. **Availability lookup:** return doctors whose offered slots contain the requested `LocalDateTime`; AppointmentService remains responsible for final conflict validation and booking.
8. **Money:** calculate average fees with `BigDecimal` and a defined scale/rounding policy. Never use binary floating point for amounts.

## 5. OOP and Java concepts to demonstrate

| Requirement | Doctor-module evidence |
|---|---|
| Encapsulation | Private doctor fields, getters, validated updates, defensive copies |
| Inheritance | `Doctor extends Person`; `Person extends MedicalEntity` |
| Constructor chaining | Doctor constructor calls `super(...)`; overload constructors may call `this(...)` |
| Polymorphism / dynamic dispatch | Store and process Doctor through `Person`, `MedicalEntity`, or `Searchable` references; invoke overridden methods |
| Enums | `Specialization` instead of arbitrary strings |
| Collections / generics | Use `DataStore<Doctor>`, `List<Doctor>`, and `List<LocalDateTime>` |
| Comparators | Provide a comparator or sort operation by fee, experience, or name if included in the menu |
| equals/hashCode | If Doctor equality is implemented, base it consistently on stable doctor ID; keep `equals` and `hashCode` aligned |
| Streams and lambdas | Filter by specialization, search by query, calculate average fee, and sort results |
| Cloning / copying | Provide a copy method that defensively copies mutable availability data for Appointment deep-copy use |

Example stream operations to include (adapt to real getters):

```java
List<Doctor> cardiologists = doctorStore.findAll().stream()
        .filter(d -> d.getSpecialization() == Specialization.CARDIOLOGY)
        .toList();

BigDecimal averageFee = doctorStore.findAll().stream()
        .map(Doctor::getConsultationFee)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
```

For an average, divide by the count with an explicit scale and `RoundingMode`; an empty doctor list should return zero or a clearly documented empty result.

## 6. Persistence contribution (Bonus A)

Patient contributor owns the shared `CSVUtil`. Doctor contributor owns the Doctor-to-CSV mapping and coordinates with that contributor on the agreed CSV column order.

Suggested doctor CSV columns:

```text
id,name,age,phone,email,address,specialization,qualification,yearsOfExperience,consultationFee,availableSlots
```

- Implement `toCsvRow()` / `fromCsvRow(...)` in a small Doctor mapper or within DoctorService; do not put file I/O in the entity.
- Use `CSVUtil` and try-with-resources through its public methods.
- Convert enum values and BigDecimal values explicitly; reject invalid rows with a useful `InvalidDataException` and identify the row number.
- Keep the file path in `Constants`, not as a hard-coded string in DoctorService.
- Do not claim fully general CSV support if the shared helper uses `String.split(",")`; document that the learning-project format does not support unescaped commas in values, or implement a small agreed escaping rule.

## 7. Optional AI helper contribution

The optional AI feature may be a deterministic, rule-based doctor recommendation based on symptoms. It is not a real LLM unless the group separately integrates a model API.

Suggested boundary: DoctorService exposes the search/filter methods; `AIHelper` (owned by the group as a shared utility) maps a small, documented set of symptom keywords to likely specializations and asks DoctorService for matching doctors. It must display a disclaimer that recommendations are educational/demo suggestions, not diagnosis or medical advice. Do not infer a diagnosis, prescribe medicine, or use real patient information.

This feature is optional and should not delay required CRUD, validation, or integration work.

## 8. Validation and error handling

- Use `InvalidDataException` for invalid doctor input, invalid specialization, invalid fee, invalid experience, and malformed imported rows.
- Use `Optional<Doctor>` or the team's agreed not-found result for absent doctor IDs.
- Do not catch and silently ignore exceptions in DoctorService.
- Let `Main` handle user-friendly console messages; service methods should preserve meaningful exception details.
- Never store API keys, real patient data, or secrets in source control.

## 9. Manual test checklist

Add test cases (or a focused `DoctorModuleTest`) for:

- Add a valid doctor and retrieve by ID.
- Reject blank name/qualification, null specialization, negative experience, and negative fee.
- Update an existing doctor; reject or report a missing ID consistently.
- Delete an existing doctor; verify it no longer appears in `findAll()`.
- Search by partial name and specialization without case sensitivity.
- Return no results for an unknown specialization/query.
- Filter by a specific available slot.
- Verify fee average for multiple doctors and the empty-store case.
- Mutate the original available-slots list after construction and prove the Doctor's list is unchanged.
- Use a `Searchable` reference and confirm the Doctor implementation is invoked (dynamic dispatch).
- Save/load Doctor CSV rows and reject malformed enum/fee values.

## 10. Integration contract

Agree these signatures before implementation with the Patient and Appointment contributors:

```java
// DoctorService
Optional<Doctor> getDoctorById(int doctorId);
List<Doctor> getAllDoctors();
void update(int id, T value); // shared DataStore<T> contract
List<Doctor> findAvailableDoctors(LocalDateTime slot);

// Doctor copy support for Appointment.clone()
Doctor copy();

// Searchable shared contract
boolean matches(String query);

// Shared ID utility (implemented by Appointment contributor; call before constructing a Doctor)
int allocatedDoctorId = IdGenerator.getInstance().nextDoctorId();
```

AppointmentService may query DoctorService or the shared `DataStore<Doctor>` to verify the selected doctor. Prefer depending on the service contract rather than reaching into internal collections.

## 11. Git and handoff checklist

- Work only on `feature/doctor-module`.
- Commit in small increments: enum/entity, service CRUD, search/streams, tests, CSV mapping, documentation.
- Do not commit changes to `Main.java` unless the integration owner asks for a coordinated change.
- Open a pull request with the test output and any assumptions.
- Provide the Appointment contributor with the exact Doctor constructor and `copy()` signatures before they implement appointment cloning.
- Provide the Patient contributor with the agreed `Searchable.matches(String)` contract.

## 12. Definition of done

- Doctor and Specialization compile against the shared base classes.
- DoctorService supports CRUD, lookup, search, and availability queries.
- Validation, enum use, defensive copying, and streams are demonstrated.
- Doctor tests pass from the manual runner or focused test class.
- CSV mapping works through the shared CSVUtil if Bonus A is selected.
- JavaDoc exists for public classes and methods; no module-owned shared files were modified without agreement.

## 15. Project-wide deliverables assigned to this contributor

In addition to the Doctor module, own the following group deliverables:

- Draft `docs/JVM_Report.md` covering Class Loader, Runtime Data Areas (Heap, Stack, Method Area, PC Register), Execution Engine, Interpreter vs JIT Compiler, and Write Once, Run Anywhere.
- Add the Doctor module section to the main README: features, sample menu flow, and sample output.
- Include a short note in `docs/Design_Decisions.md` explaining the `Specialization` enum and Doctor search strategy; the Appointment owner assembles the final design-decision document.

The Doctor contributor should also show primitive types and casting in the shared demo/report where useful (for example, computing average age with an explicit widening cast); keep currency calculations in `BigDecimal`.

The PDF brief requires `docs/JVM_Report.md`, `docs/Setup_Instructions.md`, `docs/Design_Decisions.md`, a README with setup/usage/demo/sample output, and a manual TestRunner. These are group deliverables, not three additional service modules. The team primary bonus scope is A (CSV persistence) and B (design patterns); use streams/lambdas for the required learning outcome and treat full Bonus D analytics as stretch work.
