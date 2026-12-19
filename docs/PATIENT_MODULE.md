# MediTrack — Patient Module Implementation Guide

**Owner:** Team Member 2  
**Branch:** `feature/patient-module`  
**Primary packages:** `com.airtribe.meditrack.entity`, `com.airtribe.meditrack.service`, `com.airtribe.meditrack.util`, `com.airtribe.meditrack.exception`

## 1. Purpose and scope

Implement the patient domain and the shared foundation that Doctor and Appointment modules depend on: the `MedicalEntity → Person → Patient` hierarchy, patient CRUD/search, centralized validation and date helpers, generic in-memory storage, and shared CSV utilities. This contributor is the owner of the shared base entity contracts and must publish those signatures early so the other two contributors can work in parallel.

MediTrack is a Core Java clinic and appointment management system. Keep this module independent of frameworks and use only the agreed JDK APIs.

## 2. Files owned by this contributor

| File | Responsibility |
|---|---|
| `entity/MedicalEntity.java` | Abstract root entity with common identity/creation metadata |
| `entity/Person.java` | Abstract person class extending MedicalEntity; common person details |
| `entity/Patient.java` | Patient entity, patient-specific information and deep clone |
| `service/PatientService.java` | Patient CRUD, overloaded search and query operations |
| `util/DataStore.java` | Generic shared in-memory store; used by all three services |
| `util/Validator.java` | Central shared validation methods |
| `util/DateUtil.java` | Shared date parsing and age/date helper methods |
| `util/CSVUtil.java` | Shared file read/write and basic CSV parsing helpers |
| `exception/InvalidDataException.java` | Shared custom exception for invalid input/data |
| `test/PatientModuleTest.java` (optional) | Focused Patient and shared-utility manual tests |

**Shared-file rule:** Doctor and Appointment contributors must consume these public contracts rather than create duplicate copies. Changes to public signatures require group agreement and a coordinated commit.

## 3. Shared entity hierarchy

The detailed requirements call for `Person → Doctor, Patient` and an abstract `MedicalEntity` for common behavior. Use this hierarchy to satisfy both:

```text
          MedicalEntity (abstract)
                   |
             Person (abstract)
               /       \
           Doctor     Patient
```

### 3.1 `MedicalEntity`

Package: `com.airtribe.meditrack.entity`

Recommended shared fields:

| Field | Type | Rule |
|---|---|---|
| `id` | `int` | Immutable, unique within the application |
| `createdAt` | `LocalDateTime` | Immutable creation timestamp |

Recommended behavior:

```java
public abstract class MedicalEntity {
    private final int id;
    private final LocalDateTime createdAt;

    protected MedicalEntity(int id) { /* assign ID and timestamp */ }
    public int getId() { return id; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public abstract String getDisplayName();
}
```

Use `protected` constructors and private fields. Do not make the ID mutable. `LocalDateTime` is immutable, so it may be safely reused by a copy constructor.

### 3.2 `Person`

Package: `com.airtribe.meditrack.entity`

`Person` extends `MedicalEntity` and holds fields common to Doctor and Patient. Recommended initial fields:

- `name` (`String`, non-blank)
- `age` (`int`, non-negative; for this assignment age is entered directly unless the group chooses DOB instead)
- `phone` (`String`, validated format but not restricted to one country code)
- `email` (`String`, basic format validation)
- `address` (`String`)

All fields must be private. Provide getters and setters for mutable fields; every setter must call the shared Validator (the ID has no setter). The Person constructor must call `super(id)`. Implement `getDisplayName()` or leave it abstract if the group wants Doctor and Patient to provide role-specific names.

Use constructor chaining (`this(...)`) where an overload supplies optional fields. Avoid duplicating validation logic in Doctor and Patient.

## 4. `Patient` entity

Package: `com.airtribe.meditrack.entity`

Patient extends `Person` and implements the shared `Searchable` interface. Its `matches(String query)` implementation should match patient name and other approved searchable fields. Suggested patient-specific fields:

| Field | Type | Rule |
|---|---|---|
| `bloodGroup` | `String` or `BloodGroup` enum | Optional; validate allowed values if enum is chosen |
| `allergies` | `List<String>` | Optional; defensive copy on input/output |
| `medicalHistory` | `List<String>` | Optional; defensive copy on input/output |
| `emergencyContact` | `String` | Optional, validate if supplied |

Do not add diagnosis or prescription behavior: this assignment is a clinic-management learning project, not a clinical decision-support system. Use synthetic demo data only.

### Deep vs shallow copy

Implement `Cloneable` and override `clone()` (or use a documented copy constructor as an internal helper). The clone must not share mutable nested collections with the original.

```java
@Override
public Patient clone() {
    try {
        Patient copy = (Patient) super.clone();
        copy.allergies = new ArrayList<>(this.allergies);
        copy.medicalHistory = new ArrayList<>(this.medicalHistory);
        return copy;
    } catch (CloneNotSupportedException ex) {
        throw new AssertionError(ex);
    }
}
```

Adjust the implementation to your actual field visibility and constructors. A test must mutate the cloned lists and prove that the original lists are unchanged. Strings and other immutable values may be reused.

Also implement `equals()` and `hashCode()` consistently, preferably using the immutable patient ID as identity. If Doctor uses the same identity rule, align the approach across both subclasses.

## 5. `DataStore<T>` generic class (shared)

Package: `com.airtribe.meditrack.util`

Build one reusable storage class so each service does not create a different storage implementation. Recommended contract:

```java
public class DataStore<T> {
    private final Map<Integer, T> records = new HashMap<>();

    public synchronized void save(int id, T value);
    public synchronized Optional<T> findById(int id);
    public synchronized List<T> findAll();
    public synchronized void update(int id, T value); // requires an existing ID
    public synchronized boolean delete(int id);
    public synchronized int size();
}
```

Design requirements:

- Use `HashMap<Integer,T>` for ID lookup.
- Return a new `ArrayList<T>` from `findAll()` so callers cannot mutate the internal map through a returned collection.
- Reject null values and duplicate IDs in `save`; expose `update(id, value)` as a separate operation that requires the ID to exist.
- Keep the method contract consistent across DoctorStore, PatientStore, and AppointmentStore.
- `synchronized` methods are sufficient for this introductory project if every access is made through the DataStore. Do not claim a transaction across multiple stores.
- Use generics properly; do not cast from `Object` or maintain separate raw collections.

The services may each receive a `DataStore<Patient>`, `DataStore<Doctor>`, or `DataStore<Appointment>` by constructor injection.

## 6. `Validator` and `DateUtil`

### 6.1 Validator

Package: `com.airtribe.meditrack.util`

Create reusable methods such as:

```java
public final class Validator {
    public static void requireNotBlank(String value, String fieldName);
    public static void requireNonNegative(int value, String fieldName);
    public static void requireValidPhone(String phone);
    public static void requireValidEmail(String email);
    public static void requirePositiveOrZero(BigDecimal amount, String fieldName);
}
```

- Throw `InvalidDataException` with a useful message that identifies the invalid field.
- Validate at service/entity boundaries, not only in menu input code.
- Keep validation deterministic and easy to test.
- Avoid overly restrictive phone-number rules that accept only one national format.

### 6.2 DateUtil

Provide methods agreed with Appointment owner:

```java
LocalDate parseDate(String value);
LocalDateTime parseDateTime(String value);
int calculateAge(LocalDate dateOfBirth, LocalDate onDate);
boolean isFutureDateTime(LocalDateTime value);
```

Use `java.time` (`LocalDate`, `LocalDateTime`, `DateTimeFormatter`) and catch `DateTimeParseException`, translating it into `InvalidDataException` where appropriate. AppointmentService must use the same date/time parsing rules rather than implementing its own formatter.

## 7. `PatientService` responsibilities

Package: `com.airtribe.meditrack.service`

Inject `DataStore<Patient>` through the constructor. Recommended operations:

```java
Patient addPatient(Patient patient);
Patient updatePatient(Patient patient);
boolean deletePatient(int patientId);
Optional<Patient> getPatientById(int patientId);
List<Patient> getAllPatients();
List<Patient> searchPatient(int patientId);
List<Patient> searchPatient(String name);
List<Patient> searchPatient(int minAge, int maxAge);
```

The requirement asks for overloaded `searchPatient()` by ID, name, and age. Java cannot overload `searchPatient(int)` twice for both ID and age because those signatures would be identical. Use the agreed overloads above: ID (`int`), name (`String`), and age range (`int, int`). Document that the third overload is an inclusive age range; callers can pass the same value twice for an exact-age search.

Behavior:

1. **Create:** Main/the composition layer obtains an ID through `IdGenerator.getInstance().nextPatientId()` before constructing the Patient. PatientService validates the completed object, rejects duplicate IDs, and saves it.
2. **Read:** return `Optional<Patient>`; never return `null`.
3. **Update:** require an existing patient and preserve the immutable ID.
4. **Delete:** remove the patient. Coordinate with AppointmentService: recommended behavior is to block deletion while active appointments exist, or cancel/archive them through an agreed workflow rather than leaving broken references.
5. **Search by ID:** return zero or one result in a `List<Patient>` to keep overload return types consistent.
6. **Search by name:** support case-insensitive partial matching.
7. **Search by age:** validate the range and use inclusive min/max age bounds.
8. Use streams/lambdas where useful, while keeping basic loops understandable for learners. Demonstrate an `Iterator<Patient>` when traversing a search result or when safely removing from a temporary result list; do not structurally modify a collection inside an enhanced for-loop. For primitive/casting evidence, calculate average age using an explicit widening cast (for example, `(double) totalAge / patientCount`) and handle an empty list.

## 8. Persistence contribution — Bonus A

This contributor owns shared `CSVUtil`; Doctor and Appointment contributors own their respective entity-to-row mappings and call this shared utility.

Proposed methods:

```java
public final class CSVUtil {
    public static List<String> readLines(Path path) throws IOException;
    public static void writeLines(Path path, List<String> lines) throws IOException;
    public static String[] splitRow(String line);
}
```

Implementation requirements:

- Use `Files.newBufferedReader` / `Files.newBufferedWriter` or `BufferedReader` / `BufferedWriter` with try-with-resources.
- Use `String.split(",", -1)` as requested in the learning brief; the `-1` preserves trailing empty fields.
- Document that this simple parser does not support arbitrary quoted commas unless the group implements and tests an escaping rule. For a simple assignment dataset, reject/sanitize commas in fields rather than silently corrupting data.
- Create parent directories when appropriate.
- Distinguish a missing file (first run) from malformed content.
- Do not hard-code paths in services; consume `Constants` owned by Appointment contributor.
- PatientService should expose save/load methods or delegate to a Patient CSV mapper. Ensure loaded rows go through validation.
- The command-line `--loadData` behavior is wired by Main; do not let a service parse command-line arguments.

Suggested patient CSV columns:

```text
id,name,age,phone,email,address,bloodGroup,allergies,medicalHistory,emergencyContact
```

Use a consistent encoding for list fields (for example `;` inside one CSV field) and document it.

## 9. Exception handling

Create `InvalidDataException extends RuntimeException` with message and message-plus-cause constructors. Use exception chaining when wrapping parse/I/O failures:

```java
throw new InvalidDataException("Invalid patient CSV row " + rowNumber, cause);
```

Do not catch broad exceptions and continue with partial patient data. If loading fails, report the file and row and avoid silently persisting an incomplete state.

## 10. Concepts and evidence

| Requirement | Patient/shared-foundation evidence |
|---|---|
| Encapsulation | Private fields, getters, validated update methods |
| Inheritance | `MedicalEntity → Person → Patient` |
| Abstraction | Abstract `MedicalEntity` and `Person` |
| Cloning | Patient implements Cloneable; deep-copy list fields |
| Immutability | ID/creation timestamp final; do not expose mutable nested collections |
| Collections/generics | `DataStore<T>`, HashMap, ArrayList, List |
| equals/hashCode | Patient identity based on immutable ID |
| Exceptions | `InvalidDataException`, exception chaining |
| File I/O | CSVUtil, try-with-resources, row validation |
| Streams/lambdas | Patient search by name/age; optional age statistics |
| Concurrency | synchronized DataStore methods |
| Primitive types / casting | `int` IDs/ages and a documented widening cast in age analytics |
| Iterators | Explicit `Iterator<Patient>` in a search/report demonstration |

## 11. Manual test checklist

- Add patient with valid data, retrieve by ID, list all.
- Reject blank name, negative age, invalid phone/email, and invalid optional fields.
- Update an existing patient and reject a duplicate/new ID mismatch according to the chosen update contract.
- Delete a patient and verify store count decreases.
- Search by ID, partial name, exact age via `(age, age)`, and age range.
- Verify invalid age range (`minAge > maxAge`) is rejected.
- Deep clone Patient; mutate clone's allergies/history and verify original is unaffected.
- Verify Patient `equals()` and `hashCode()` are consistent for same/different IDs.
- Exercise DataStore with Patient and at least one other entity type to prove it is generic.
- Verify `findAll()` is a defensive list copy.
- Save and load patients with CSV; test missing file, empty file, bad row, invalid integer, and malformed list values.
- Verify CSV file handles are closed and can be reopened/deleted after operations.

## 12. Integration contract and dependency order

Publish these contracts to the team first:

```java
// Shared base classes
int getId();
String getDisplayName();

// DataStore<T>
void save(int id, T value);
Optional<T> findById(int id);
List<T> findAll();
void update(int id, T value);
boolean delete(int id);
int size();

// PatientService
Optional<Patient> getPatientById(int patientId);
List<Patient> getAllPatients();

// Patient copy support for Appointment.clone()
@Override Patient clone();

// Shared utilities
Validator.requireNotBlank(...);
DateUtil.parseDateTime(...);
CSVUtil.readLines(...);
CSVUtil.writeLines(...);
```

Doctor and Appointment contributors should use these exact types/signatures or submit a coordinated change request.

**Dependency order:** publish `MedicalEntity`, `Person`, `DataStore<T>`, `Validator`, and `DateUtil` signatures on day one. Doctor and Appointment work can proceed against these stable contracts while Patient fields/service are completed.

## 13. Git and handoff checklist

- Work on `feature/patient-module`.
- Commit in logical units: base classes, DataStore, validation/date utilities, Patient entity/clone, PatientService, CSV, tests.
- Do not modify Doctor.java, Appointment.java, Main.java, or TestRunner.java.
- Send the team the exact Person constructor and Patient clone signature early.
- Open a pull request with manual test output and examples of deep-copy behavior.

## 14. Definition of done

- MedicalEntity and Person are stable shared foundations.
- Patient CRUD and the three required search overloads work.
- DataStore<T>, Validator, DateUtil, CSVUtil and InvalidDataException are reusable by all modules.
- Patient deep cloning proves independent mutable collections.
- Persistence and `--loadData` can be wired by Main.
- Public APIs have JavaDoc; all invalid-input paths provide useful errors.

## 15. Project-wide deliverables assigned to this contributor

In addition to the Patient module and shared foundation, own:

- `docs/Setup_Instructions.md`: JDK/JRE installation and verification, IDE/project setup, compile/run instructions, `--loadData` usage, and screenshots requested by the assignment.
- Add the Patient, validation, and persistence sections to the main README, including sample Patient CRUD/search and CSV behavior.
- Provide the group with the agreed shared `DataStore<T>`, `Validator`, `DateUtil`, `CSVUtil`, `MedicalEntity`, and `Person` API signatures before the other contributors finish their service implementations.

The PDF brief also requires `docs/JVM_Report.md`, `docs/Design_Decisions.md`, and a README with setup/usage/demo/sample output. Those are coordinated group deliverables; this contributor owns the setup guide and Patient/shared-utility sections. For the Java serialization/deserialization learning objective, CSV is the selected persistence implementation for the primary submission; add an ObjectOutputStream/ObjectInputStream demo only if the group has time and documents the Serializable object graph.
