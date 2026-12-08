# Hospital Management System — Project Documentation

> **Core Java 17 • MVC Architecture • Generic Repository • JSON File Persistence • Console Application**  
> **GitHub Repository:** <https://github.com/Souvojit/HospitalManagementSystem>

---

## Table of Contents

1. [Project Overview](#1-project-overview)
2. [Folder Structure](#2-folder-structure)
3. [Architecture & Design](#3-architecture--design)
4. [Step-by-Step File & Package Explanation](#4-step-by-step-file--package-explanation)
5. [Step-by-Step Execution Flows](#5-step-by-step-execution-flows)
6. [Local JSON Storage Format](#6-local-json-storage-format)
7. [Validation Rules & Error Handling](#7-validation-rules--error-handling)
8. [Java & OOP Concepts Demonstrated](#8-java--oop-concepts-demonstrated)
9. [How to Compile and Run](#9-how-to-compile-and-run)
10. [Known Limitations & Possible Extensions](#10-known-limitations--possible-extensions)

---

## 1. Project Overview

The **Hospital Management System** is a single-user, menu-driven console application built in **Core Java 17** without any external frameworks or databases. It manages master records for **Patients** and **Doctors**, supporting full **CRUD** (Create, Read, Update, Delete) operations with insertion-ordered in-memory caching synchronized to local JSON files (`data/patients.json` and `data/doctors.json`).

| Attribute | Details |
| :--- | :--- |
| **Language** | Core Java 17 or later (verified on OpenJDK 17.0.21.1 LTS) |
| **Architecture** | Model–View–Controller (MVC) + Generic Repository Pattern |
| **Storage** | `LinkedHashMap<ID, T>` backed by JSON files (`data/patients.json`, `data/doctors.json`) |
| **Interface** | Interactive Console UI (`System.in` via `Scanner`, `System.out`) |
| **Dependencies** | Standard Java SE API only (`java.util.*`, `java.nio.file.*`, `java.util.function.Function`) |

> **Educational Disclaimer:** This application is designed for learning Java OOP, MVC, Generics, Collections, and file persistence. It has no authentication, encryption, or clinical workflow controls. Do not enter real patient data.

---

## 2. Folder Structure

```text
Hospital/
├── .gitignore                                 # Excludes out/ and *.class from Git
├── doc.md                                     # Project documentation
├── Hospital_Management_System_Documentation.docx
├── data/
│   ├── doctors.json                           # Persisted Doctor records (JSON array)
│   └── patients.json                          # Persisted Patient records (JSON array)
├── out/                                       # Compiled .class files (created by javac -d out)
└── src/
    └── hospital/
        ├── Main.java                          # Application entry point & dependency wiring
        ├── controller/
        │   └── HospitalController.java        # Coordinates use-cases between View & Repositories
        ├── exceptions/
        │   ├── DuplicateRecordException.java  # Unchecked exception for duplicate record IDs
        │   └── RecordNotFoundException.java   # Unchecked exception for missing record IDs
        ├── interfaces/
        │   └── IRepository.java               # Generic CRUD contract
        ├── model/
        │   ├── Person.java                    # Abstract base class for Patient and Doctor
        │   ├── Patient.java                   # Patient domain model
        │   └── Doctor.java                    # Doctor domain model
        ├── repository/
        │   ├── InMemoryRepository.java        # Generic LinkedHashMap-backed CRUD repository
        │   ├── JsonCodec.java                 # Zero-dependency JSON array serializer/parser
        │   ├── JsonFileRepository.java        # Generic repository syncing changes to JSON files
        │   ├── PatientRepository.java         # Typed Patient repository -> data/patients.json
        │   └── DoctorRepository.java          # Typed Doctor repository -> data/doctors.json
        └── view/
            └── ConsoleView.java               # Menu-driven console input/output layer
```

---

## 3. Architecture & Design

The project separates responsibilities across distinct layers so changes in the console UI, business rules, or storage strategy remain localized.

```mermaid
flowchart LR
    Main["Main (Composition Root)"] --> View["ConsoleView (View)"]
    Main --> Controller["HospitalController (Controller)"]
    View --> Controller
    Controller --> PatientRepo["PatientRepository"]
    Controller --> DoctorRepo["DoctorRepository"]
    PatientRepo --> JsonRepo["JsonFileRepository&lt;T, ID&gt;"]
    DoctorRepo --> JsonRepo
    JsonRepo --> InMem["InMemoryRepository&lt;T, ID&gt;"]
    JsonRepo --> Codec["JsonCodec"]
    JsonRepo --> DataFiles["data/patients.json &amp; data/doctors.json"]
    InMem -. implements .-> IRepo["IRepository&lt;T, ID&gt;"]
    Patient["Patient"] -- extends --> Person["Person (abstract)"]
    Doctor["Doctor"] -- extends --> Person
```

### Layer Responsibilities

| Layer | Package / Class | Responsibility | Must Avoid |
| :--- | :--- | :--- | :--- |
| **Composition Root** | `hospital.Main` | Instantiates repositories, controller, `Scanner`, and `ConsoleView` | Domain logic or menu rendering |
| **View** | `hospital.view.ConsoleView` | Prints menus, reads/parses console input, prints records & errors | Accessing repositories, maps, or files directly |
| **Controller** | `hospital.controller.HospitalController` | Dispatches CRUD actions and converts empty `Optional`s into exceptions | `System.out` / `Scanner` or storage internals |
| **Model** | `hospital.model` (`Person`, `Patient`, `Doctor`) | Holds domain state, validates field invariants, formats `summary()` | Console I/O or file operations |
| **Interface** | `hospital.interfaces.IRepository` | Defines storage-agnostic CRUD methods (`save`, `findAll`, `findById`, `update`, `delete`) | Concrete collection or file details |
| **Repository** | `hospital.repository` (`InMemoryRepository`, `JsonFileRepository`, `JsonCodec`, `PatientRepository`, `DoctorRepository`) | Manages `LinkedHashMap<ID, T>` CRUD and synchronizes with `data/*.json` | Console I/O |
| **Exceptions** | `hospital.exceptions` | Models domain failures (`DuplicateRecordException`, `RecordNotFoundException`) | Generic silent failures |
| **Data Store** | `data/patients.json`, `data/doctors.json` | Persists patient and doctor records across runs as UTF-8 JSON arrays | Manual corruption of JSON syntax |

---

## 4. Step-by-Step File & Package Explanation

Below is a walkthrough of all 14 Java source files and 2 data files ordered from foundational contracts and models up to the entry point.

### Step 1: Generic Storage Contract (`hospital.interfaces`)

- **`src/hospital/interfaces/IRepository.java`**  
  Defines `public interface IRepository<T, ID>` with five CRUD operations:
  - `void save(T entity)`
  - `List<T> findAll()`
  - `Optional<T> findById(ID id)`
  - `void update(ID id, T entity)`
  - `void delete(ID id)`

### Step 2: Custom Domain Exceptions (`hospital.exceptions`)

- **`src/hospital/exceptions/DuplicateRecordException.java`**  
  Extends `RuntimeException` with constructor `DuplicateRecordException(String message)`. Thrown when attempting to save an entity whose ID already exists.
- **`src/hospital/exceptions/RecordNotFoundException.java`**  
  Extends `RuntimeException` with constructor `RecordNotFoundException(String message)`. Thrown when looking up, updating, or deleting a non-existent ID.

### Step 3: Domain Models (`hospital.model`)

- **`src/hospital/model/Person.java`**  
  `public abstract class Person` defines shared fields and validation:
  - `private final int id` (immutable after construction; read via `getId()`)
  - `private String name`, `private int age`, `private String phone`
  - Protected constructor `Person(int id, String name, int age, String phone)` delegates to `setName`, `setAge`, and `setPhone` so construction enforces all validation rules.
  - Declares `public abstract String getRole()` and implements `public String summary()` returning `"<ROLE> | ID: <id> | Name: <name> | Age: <age> | Phone: <phone>"`.
- **`src/hospital/model/Patient.java`**  
  `public class Patient extends Person` adds:
  - `private String ailment` and `private String bloodGroup`
  - Validated setters `setAilment(String)` and `setBloodGroup(String)` (stored uppercase via `bloodGroup.toUpperCase()`)
  - Overrides `getRole()` to return `"PATIENT"` and `summary()` to append `" | Ailment: " + ailment + " | Blood: " + bloodGroup`.
- **`src/hospital/model/Doctor.java`**  
  `public class Doctor extends Person` adds:
  - `private String specialization` and `private String roomNumber`
  - Validated setters `setSpecialization(String)` and `setRoomNumber(String)`
  - Overrides `getRole()` to return `"DOCTOR"` and `summary()` to append `" | Specialization: " + specialization + " | Room: " + roomNumber`.

### Step 4: Repository & JSON Persistence (`hospital.repository` + `data/`)

- **`src/hospital/repository/InMemoryRepository.java`**  
  `public class InMemoryRepository<T, ID> implements IRepository<T, ID>` stores records in `private final Map<ID, T> records = new LinkedHashMap<>()` and uses `private final Function<T, ID> idExtractor`:
  - `save(T entity)`: extracts `id`, throws `DuplicateRecordException` if `records.containsKey(id)`, otherwise inserts into `records`.
  - `findAll()`: returns `new ArrayList<>(records.values())` (defensive copy preserving insertion order).
  - `findById(ID id)`: returns `Optional.ofNullable(records.get(id))`.
  - `update(ID id, T entity)`: throws `RecordNotFoundException` if missing, throws `IllegalArgumentException` if `!id.equals(idExtractor.apply(entity))`, then updates `records`.
  - `delete(ID id)`: removes by key and throws `RecordNotFoundException` if `records.remove(id) == null`.
- **`src/hospital/repository/JsonCodec.java`**  
  Zero-dependency utility class providing:
  - `toJsonArray(List<Map<String, Object>>)`: formats a list of ordered field maps as indented JSON with proper string escaping (`\"`, `\\`, `\n`, `\r`, `\t`, etc.).
  - `parseObjectArray(String)`: recursive character-level parser that converts a JSON array of flat objects into `List<Map<String, String>>`.
- **`src/hospital/repository/JsonFileRepository.java`**  
  `public class JsonFileRepository<T, ID> extends InMemoryRepository<T, ID>` adds file synchronization:
  - Loads existing records from `Path filePath` on startup via `loadFromFile()`.
  - Overrides `save`, `update`, and `delete` to delegate to `super` first (so failed validations/exceptions do not alter disk state) and then write all records via `persistToFile()` (creating parent directories if needed).
- **`src/hospital/repository/PatientRepository.java`**  
  `public class PatientRepository extends JsonFileRepository<Patient, Integer>` defaults to `Path.of("data", "patients.json")` (also exposes `PatientRepository(Path)`), wiring `Patient::getId`, `toMap`, and `fromMap`.
- **`src/hospital/repository/DoctorRepository.java`**  
  `public class DoctorRepository extends JsonFileRepository<Doctor, Integer>` defaults to `Path.of("data", "doctors.json")` (also exposes `DoctorRepository(Path)`), wiring `Doctor::getId`, `toMap`, and `fromMap`.
- **`data/patients.json` & `data/doctors.json`**  
  UTF-8 JSON array files storing serialized `Patient` and `Doctor` objects across application restarts.

### Step 5: Controller (`hospital.controller`)

- **`src/hospital/controller/HospitalController.java`**  
  Holds `private final PatientRepository patients` and `private final DoctorRepository doctors`, injected via `HospitalController(PatientRepository p, DoctorRepository d)`.
  - Exposes `addPatient`, `getPatients`, `getPatient`, `updatePatient`, `deletePatient`, `addDoctor`, `getDoctors`, `getDoctor`, `updateDoctor`, and `deleteDoctor`.
  - `getPatient(int id)` and `getDoctor(int id)` unwrap `Optional` using `.orElseThrow(() -> new RecordNotFoundException(...))`.

### Step 6: Console View (`hospital.view`)

- **`src/hospital/view/ConsoleView.java`**  
  Holds `HospitalController` and `Scanner`:
  - `start()`: prints the banner and loops the Main Menu (`1. Patient Management`, `2. Doctor Management`, `0. Exit`).
  - `patientMenu()` and `doctorMenu()`: run submenu loops (`1. Add`, `2. View all`, `3. Search by ID`, `4. Update`, `5. Delete`, `0. Back`), catching `RuntimeException` to display `"Error: " + ex.getMessage()`.
  - `readInt(String)` and `readText(String)`: loop until valid whole numbers or non-blank text are entered.

### Step 7: Entry Point (`hospital.Main`)

- **`src/hospital/Main.java`**  
  Instantiates `PatientRepository`, `DoctorRepository`, and `HospitalController`, opens `Scanner(System.in)` inside `try-with-resources`, and calls `new ConsoleView(controller, scanner).start()`.

---

## 5. Step-by-Step Execution Flows

### 5.1 Application Startup & Hydration
1. `Main.main` creates `PatientRepository` (`data/patients.json`) and `DoctorRepository` (`data/doctors.json`).
2. Each `JsonFileRepository` checks whether its JSON file exists; if present, it reads UTF-8 text, parses objects via `JsonCodec.parseObjectArray`, constructs validated domain instances, and populates the in-memory `LinkedHashMap`.
3. `Main.main` injects both repositories into `HospitalController`, opens `Scanner(System.in)`, and starts `ConsoleView.start()`.

### 5.2 Create (Add Patient / Doctor)
1. User chooses `1` (Patient Management) or `2` (Doctor Management), then `1` (Add).
2. `ConsoleView` collects `id` and `age` via `readInt(...)`, and text fields via `readText(...)`.
3. `new Patient(...)` / `new Doctor(...)` validates every field in its constructor/setters.
4. `HospitalController` calls `repository.save(entity)`.
5. `JsonFileRepository.save` calls `super.save(entity)` (checking duplicate IDs) and then writes the updated list to `data/patients.json` or `data/doctors.json`.
6. `ConsoleView` prints `"Patient added successfully."` or `"Doctor added successfully."`.

### 5.3 Read (View All & Search by ID)
- **View All (`2`):** `ConsoleView` calls `controller.getPatients()` / `getDoctors()`, receiving an `ArrayList` copy in insertion order, and prints each `.summary()` (or `"No patient records."` / `"No doctor records."`).
- **Search by ID (`3`):** `ConsoleView` calls `controller.getPatient(id)` / `getDoctor(id)`. Missing IDs throw `RecordNotFoundException`, which the menu catches and prints.

### 5.4 Update
1. User chooses `4` (Update) and enters an existing ID.
2. `ConsoleView` fetches and prints `"Current: " + summary()` (throwing `RecordNotFoundException` early if absent).
3. `ConsoleView` collects replacement fields, builds a new `Patient(id, ...)` / `Doctor(id, ...)`, and calls `controller.updatePatient` / `updateDoctor`.
4. `JsonFileRepository.update` delegates validation/update to `super.update` and rewrites the JSON file.

### 5.5 Delete
1. User chooses `5` (Delete) and enters the ID to delete.
2. `JsonFileRepository.delete` removes the key via `super.delete` (throwing `RecordNotFoundException` if absent) and rewrites the JSON file.
3. `ConsoleView` prints `"Patient deleted."` / `"Doctor deleted."`.

---

## 6. Local JSON Storage Format

All patient and doctor records are stored locally as UTF-8 encoded JSON arrays under the `data/` directory. When no records exist, each file contains an empty array (`[]`).

### 6.1 Storage Files & Lifecycle
- **`data/patients.json`** — Managed by `PatientRepository` (via `JsonFileRepository<Patient, Integer>`).
- **`data/doctors.json`** — Managed by `DoctorRepository` (via `JsonFileRepository<Doctor, Integer>`).
- **Startup Load:** On repository construction, `JsonFileRepository.loadFromFile()` reads the file if it exists, parses each JSON object via `JsonCodec.parseObjectArray(...)`, constructs validated `Patient`/`Doctor` instances, and inserts them into the `LinkedHashMap` in file order.
- **Mutation Sync:** On every successful `save`, `update`, or `delete`, `JsonFileRepository.persistToFile()` creates the `data/` directory if missing and writes the full insertion-ordered JSON array back to disk. Failed validations or duplicate/missing-ID exceptions abort before writing, leaving the JSON file unchanged.
- **String Escaping:** `JsonCodec` escapes `"`, `\`, control characters (`\b`, `\f`, `\n`, `\r`, `\t`, `\uXXXX`), and unescapes them when reading back.

### 6.2 `data/patients.json` Schema & Example

| Key | JSON Type | Constraints / Notes |
| :--- | :--- | :--- |
| `id` | Number (`int`) | Unique patient identifier (`Person.id`) |
| `name` | String | Non-blank, trimmed |
| `age` | Number (`int`) | Integer from `0` to `120` |
| `phone` | String | Exactly 10 numeric digits (`[0-9]{10}`) |
| `ailment` | String | Non-blank, trimmed |
| `bloodGroup` | String | Uppercase `A+`, `A-`, `B+`, `B-`, `AB+`, `AB-`, `O+`, or `O-` |

```json
[
  {
    "id": 101,
    "name": "Riya Sen",
    "age": 28,
    "phone": "9876543210",
    "ailment": "Fever",
    "bloodGroup": "B+"
  }
]
```

### 6.3 `data/doctors.json` Schema & Example

| Key | JSON Type | Constraints / Notes |
| :--- | :--- | :--- |
| `id` | Number (`int`) | Unique doctor identifier (`Person.id`) |
| `name` | String | Non-blank, trimmed |
| `age` | Number (`int`) | Integer from `0` to `120` |
| `phone` | String | Exactly 10 numeric digits (`[0-9]{10}`) |
| `specialization` | String | Non-blank, trimmed |
| `roomNumber` | String | Non-blank, trimmed |

```json
[
  {
    "id": 201,
    "name": "Dr. Mehta",
    "age": 45,
    "phone": "9876543211",
    "specialization": "Cardiology",
    "roomNumber": "Room 101"
  }
]
```

---

## 7. Validation Rules & Error Handling

### 7.1 Domain, Repository & I/O Validation

| Component | Field / Check | Rule | Exception & Message |
| :--- | :--- | :--- | :--- |
| `Person.setName` | `name` | Must not be `null` or `isBlank()`; trimmed | `IllegalArgumentException`: `"Name cannot be blank."` |
| `Person.setAge` | `age` | Must satisfy `0 <= age <= 120` | `IllegalArgumentException`: `"Age must be between 0 and 120."` |
| `Person.setPhone` | `phone` | Must match `[0-9]{10}` (exactly 10 digits) | `IllegalArgumentException`: `"Phone must contain exactly 10 digits."` |
| `Patient.setAilment` | `ailment` | Must not be `null` or `isBlank()`; trimmed | `IllegalArgumentException`: `"Ailment cannot be blank."` |
| `Patient.setBloodGroup` | `bloodGroup` | Matches `(?i)A\+|A-|B\+|B-|AB\+|AB-|O\+|O-`; stored uppercase | `IllegalArgumentException`: `"Enter a valid blood group."` |
| `Doctor.setSpecialization` | `value` | Must not be `null` or `isBlank()`; trimmed | `IllegalArgumentException`: `"Specialization cannot be blank."` |
| `Doctor.setRoomNumber` | `value` | Must not be `null` or `isBlank()`; trimmed | `IllegalArgumentException`: `"Room cannot be blank."` |
| `InMemoryRepository.save` | Duplicate ID | `records.containsKey(id)` must be `false` | `DuplicateRecordException`: `"ID <id> already exists."` |
| `InMemoryRepository.update` | Missing ID | `records.containsKey(id)` must be `true` | `RecordNotFoundException`: `"No record found with ID <id>."` |
| `InMemoryRepository.update` | ID mismatch | `id.equals(idExtractor.apply(entity))` must be `true` | `IllegalArgumentException`: `"Entity ID must match searched ID."` |
| `InMemoryRepository.delete` | Missing ID | `records.remove(id)` must not be `null` | `RecordNotFoundException`: `"No record found with ID <id>."` |
| `HospitalController` | Lookup ID | `findById(id)` must be present | `RecordNotFoundException`: `"Patient ID <id> was not found."` / `"Doctor ID <id> was not found."` |
| `JsonFileRepository` | File I/O | Reads/writes UTF-8 cleanly | `UncheckedIOException`: `"Failed to read/write repository file: ..."` |
| `JsonCodec` | JSON syntax | Valid JSON array of flat objects | `IllegalStateException` describing unexpected/unterminated token |

### 7.2 Console Input & Exception Recovery
- **`readInt(String prompt)`** catches `NumberFormatException` from `Integer.parseInt(...)`, prints `"Enter a valid whole number."`, and re-prompts.
- **`readText(String prompt)`** trims input; if empty, prints `"This field cannot be blank."` and re-prompts.
- **Menu `try / catch (RuntimeException ex)`** in `start()`, `patientMenu()`, and `doctorMenu()` prints `"Error: " + ex.getMessage()`, keeping the interactive loop alive.

---

## 8. Java & OOP Concepts Demonstrated

| Concept | Where Used in the Project |
| :--- | :--- |
| **Classes & Objects** | `Patient` and `Doctor` instances constructed in `ConsoleView` and `PatientRepository`/`DoctorRepository` |
| **Encapsulation** | `private` fields in `Person`, `Patient`, `Doctor`, and `InMemoryRepository` accessed via getters/setters |
| **Immutability (`final`)** | `private final int id` in `Person`; `private final` dependencies across controller, repositories, and view |
| **Abstraction** | `abstract class Person` with `abstract String getRole()`, plus `IRepository<T, ID>` contract |
| **Inheritance** | `Patient`/`Doctor extends Person`; `JsonFileRepository extends InMemoryRepository`; typed subclasses extend `JsonFileRepository` |
| **Polymorphism** | Overridden `getRole()` and `summary()` in `Patient` and `Doctor`; overridden `save`/`update`/`delete` in `JsonFileRepository` |
| **Interfaces** | `IRepository<T, ID>` defining the storage-independent CRUD contract |
| **Generics** | `IRepository<T, ID>`, `InMemoryRepository<T, ID>`, and `JsonFileRepository<T, ID>` |
| **Functional Interfaces & Method References** | `Function<T, ID>`, `Function<T, Map<String, Object>>`, and `Function<Map<String, String>, T>` (`Patient::getId`, `PatientRepository::toMap`, etc.) |
| **Collections Framework** | `LinkedHashMap<ID, T>` for O(1) lookup + insertion order; `ArrayList<T>` returned by `findAll()` |
| **Java NIO File I/O** | `java.nio.file.Path` and `Files.readString` / `Files.writeString` / `Files.createDirectories` |
| **`Optional<T>`** | `findById(ID)` returns `Optional.ofNullable(...)`; controller unwraps via `orElseThrow(...)` |
| **Exception Handling & Custom Exceptions** | `try/catch` for `NumberFormatException` and `RuntimeException`; custom `DuplicateRecordException` & `RecordNotFoundException` |
| **Modern Java Syntax (Java 17)** | Arrow `switch` expressions in `ConsoleView` & `JsonCodec`; `String.isBlank()`; `try`-with-resources |

---

## 9. How to Compile and Run

### Prerequisites
- **JDK 17 or later** installed with `java` and `javac` available on `PATH` (verified locally with OpenJDK `17.0.21.1`).

### Windows PowerShell (from `c:\Hospital`)

```powershell
$files = Get-ChildItem -Recurse src -Filter *.java | ForEach-Object { $_.FullName }
javac -d out $files
java -cp out hospital.Main
```

> **Tip:** Run from the project root (`c:\Hospital`) so relative paths `data\patients.json` and `data\doctors.json` resolve inside `c:\Hospital\data\`. See [Section 6](#6-local-json-storage-format) for the JSON file format.

### macOS / Linux / Git Bash (from project root)

```bash
javac -d out $(find src -name "*.java")
java -cp out hospital.Main
```

---

## 10. Known Limitations & Possible Extensions

### Known Limitations
- **Single-process file I/O:** Rewrites the full JSON array on each mutation; not designed for concurrent multi-user writes or large datasets.
- **No security or clinical workflows:** Single console operator; no authentication, role-based access control, encryption, appointments, billing, or audit logs.
- **Concrete repository types in controller:** `HospitalController` accepts `PatientRepository` and `DoctorRepository` directly rather than `IRepository<Patient, Integer>` / `IRepository<Doctor, Integer>`.

### Possible Extensions
1. **Appointments module:** Add an `Appointment` model (`LocalDate`, patient ID, doctor ID), `AppointmentStatus` enum, and `data/appointments.json`.
2. **Database persistence:** Add a `JdbcRepository<T, ID>` implementing `IRepository<T, ID>` for SQLite/PostgreSQL without altering `ConsoleView`.
3. **Dependency Inversion:** Refactor `HospitalController` to depend on `IRepository<Patient, Integer>` and `IRepository<Doctor, Integer>`.
4. **Search & Sorting:** Add case-insensitive name search, sorting by age/name, and duplicate room-number checks for doctors.
5. **Confirmation & Reporting:** Prompt for confirmation before deletion and print patient/doctor count reports.
6. **Automated Testing:** Add JUnit 5 unit tests for models, `JsonCodec`, `JsonFileRepository`, and validation edge cases.
