# CareFlow — Smart Hospital Management System

**Programming II, Fall 2026**  
**Alexandria University, Faculty of Engineering**  
**Computer and Communication Engineering, Specialized Scientific Programs (SSP)**

---

## 1. System Description

**CareFlow** is a desktop Smart Hospital Management System built with **Java 21**, **JavaFX 21**, and **Maven**. It simulates the daily outpatient operations of a modern hospital through a single, role-based graphical interface covering patient registration, doctor and department scheduling, appointment booking, priority queue triage, medical consultations, pharmacy dispensing, automated billing, and live reporting.

The application separates presentation (`careflow.gui`), business logic (`careflow.service`), domain models (`careflow.model`), file persistence (`careflow.storage`), and cross-cutting utilities (`careflow.util`) into distinct packages. Business logic has no direct dependency on JavaFX UI screens.

### Features
- **Login & Role-Based Access Control (RBAC):** Secure login screen (`AuthService`) with dynamic sidebar navigation based on the logged-in staff member's role. User management actions are protected via `UserServiceProxy`.
- **Dashboard & Reports:** Live KPI overview displaying waiting patients, active consultations, pending prescriptions, collected revenue, outstanding balances, and low-stock medications.
- **User Management (Admin):** Create staff accounts, assign roles, activate/deactivate accounts, and reset passwords.
- **Patient Directory:** Register patients with auto-generated unique IDs, edit details, search by ID, name, or phone, and soft-deactivate/reactivate records without losing history.
- **Doctors & Departments:** Add, edit, and deactivate/reactivate departments and doctors. Configure each doctor's specialty, department, consultation fee (EGP), and weekly working schedule (days, start/end hours, and slot duration).
- **Appointment Scheduling:** View daily doctor schedules as free/booked slots. Book, reschedule, cancel, and mark appointments as no-shows with strict status-transition and conflict enforcement.
- **Patient Check-In & Queue:** Check in patients who have a booked appointment for the day, assign queue tokens and priorities (`HIGH`, `NORMAL`, `LOW`), call the next patient, start consultations, or mark no-shows.
- **Medical Consultations:** Record symptoms, vital signs (temperature, heart rate, blood pressure, weight), diagnosis, clinical notes, and structured prescriptions (`PrescriptionItem`). Completing a visit automatically notifies downstream modules.
- **Pharmacy & Inventory:** View pending prescriptions sent from completed consultations, run live stock checks (`AVAILABLE`, `NOT_ENOUGH`, `OUT_OF_STOCK`, `NOT_IN_INVENTORY`), dispense in full, partially dispense available stock, or reject with a reason. Manage inventory, add new medications, restock existing items, and track low-stock alerts.
- **Billing & Payments:** Automatically generate invoices for completed visits and dispensed prescriptions using exact `BigDecimal` currency math (`Money`). Record full or partial payments, apply discounts (before the first payment only), add extra charges, and view payment history and remaining balances.
- **Automatic Persistence & Error Handling:** Changes are saved immediately to local `.ser` files and reloaded on startup. Corrupted files, failed saves, and invalid operations produce clear user dialogs instead of crashing or leaving partial state.

---

### System Users & Role Matrix

Each role sees only the modules relevant to its responsibilities:

| Role | Accessible Screens | Responsibilities |
| :--- | :--- | :--- |
| **ADMIN** | Overview, Users, Doctors, Patients, Appointments, Patient Queue, Consultations, Pharmacy, Billing, Reports | Manage staff accounts, departments, doctors, system operations, and reports. |
| **RECEPTIONIST** | Patients, Appointments, Patient Queue | Register/update patients, book/reschedule/cancel appointments, check patients in, and manage the queue. |
| **DOCTOR** | Appointments, Patient Queue, Consultations, Patients | View schedules and patients, start/complete consultations, record vitals/diagnoses/notes, and prescribe medication. |
| **PHARMACIST** | Pharmacy | Review pending prescriptions, check stock, dispense (full/partial) or reject prescriptions, and manage inventory. |
| **ACCOUNTANT** | Billing, Reports | Manage invoices, record full/partial payments, apply discounts, add extra charges, and view billing reports. |

---

### End-to-End Outpatient Workflow

1. **Setup:** The Admin creates staff accounts; sample departments are seeded automatically on first launch.
2. **Registration & Booking:** A Receptionist registers a patient (`Patient.Builder`) and books an appointment in an open slot matching a doctor's `WorkingSchedule` (`BOOKED`).
3. **Check-In & Queue:** On the appointment date, the Receptionist checks the patient in, creating a prioritized queue token and transitioning the appointment (`BOOKED` → `CHECKED_IN`).
4. **Consultation:** The Doctor calls the patient, starts the consultation (`CHECKED_IN` → `IN_PROGRESS`), logs symptoms, vitals, diagnosis, notes, and prescriptions, and clicks **Complete Visit**.
5. **Event Handoff (`VisitNotifier`):** Finishing a consultation fires a `VisitFinishedEvent`, which automatically updates the queue entry to `COMPLETED`, transitions the appointment to `COMPLETED`, hands off prescriptions to **Pharmacy**, and triggers visit invoice creation in **Billing**.
6. **Pharmacy & Billing:** The Pharmacist dispenses or rejects prescriptions (generating a pharmacy invoice for dispensed items), and the Accountant collects full/partial payments and monitors balances.

---

### OOP Principles & SOLID Design

- **Encapsulation:** Domain fields are kept `private` and modified through validated setters or controlled state transitions (e.g., `Patient`, `Doctor`, `Invoice`).
- **Abstraction:** Interfaces and abstract base classes define contracts such as `Identifiable`, `UserService`, `BillingService`, `PharmacyService`, `AppointmentState`, and `InvoiceState`.
- **Inheritance:** Concrete state classes (`BookedState`, `CheckedInState`, `InProgressState`, `CompletedState`, `CancelledState`, `NoShowState`, `OpenInvoiceState`, `UnpaidState`, `PartiallyPaidState`, `PaidState`) inherit shared default rules from their base types.
- **Polymorphism:** Services call state methods (`cancel()`, `pay()`, `applyDiscount()`, `addItem()`) polymorphically without `if/else` chains on status enums.
- **SOLID Principles:**
  - *Single Responsibility:* GUI controllers handle only UI events, services enforce business rules, models hold domain state and validation, and `careflow.storage` handles file I/O.
  - *Open/Closed:* Adding a new appointment or invoice state requires adding a new `AppointmentState` / `InvoiceState` subclass rather than rewriting existing transition logic.
  - *Liskov Substitution:* `UserServiceProxy` and `UserServiceImpl` are interchangeable behind `UserService`.
  - *Interface Segregation & Dependency Inversion:* Small focused interfaces (`Identifiable`, `VisitFinishedListener`, `PharmacyBillingStore`) decouple high-level services from concrete implementations.

---

### Design Patterns Used

| Pattern | Category | Implementation | Purpose |
| :--- | :--- | :--- | :--- |
| **Builder** | Creational | `Patient.Builder`, `PharmacyPrescription.Builder` | Validates required and optional fields before constructing objects so invalid/half-filled records are never created. |
| **Protection Proxy** | Structural | `UserServiceProxy` wrapping `UserServiceImpl` | Enforces admin-only authorization checks before delegating user-management operations. |
| **State** | Behavioral | `AppointmentState` (+ 6 states), `InvoiceState` (+ `OpenInvoiceState`, `UnpaidState`, `PartiallyPaidState`, `PaidState`) | Encapsulates valid lifecycle transitions and allowed actions per status. |
| **Observer** | Behavioral | `VisitNotifier`, `VisitFinishedEvent`, `VisitFinishedListener` | Decouples consultation completion from downstream updates in queue, appointments, pharmacy, and billing. |

---

### Project Structure

```text
alymoataz-hospital-management-system/
├── pom.xml                                       # Maven configuration (Java 21, JavaFX 21.0.1)
├── mvnw / mvnw.cmd                               # Maven wrapper scripts
├── UML Package Diagram.drawio                    # Layered architecture diagram
├── Project UML Appointment State Diagram.drawio  # Appointment lifecycle state diagram
├── Invoice State Diagram.drawio                  # Invoice lifecycle state diagram
├── Visit Billing Sequence Diagram.drawio         # Consultation-to-invoice sequence diagram
└── src/main/
    ├── java/careflow/
    │   ├── Main.java                             # Launches CareFlowApp
    │   ├── CareFlowApp.java                      # Wires services, listeners, scene, and theme.css
    │   ├── gui/                                  # JavaFX controllers, screens, dialogs, UI helpers
    │   ├── model/                                # Core entities (Patient, Doctor, Appointment, Consultation, QueueEntry, User...)
    │   │   ├── billing/                          # Invoice, InvoiceItem, Payment, Money, InvoiceState & subclasses
    │   │   └── pharmacy/                         # Medication, PharmacyPrescription, StockCheck, DispenseStatus
    │   ├── service/                              # Business logic, AuthService, UserServiceProxy, AppointmentState & subclasses
    │   │   ├── billing/                          # BillingService, BillingServiceImpl, InvoiceCreator, VisitInvoiceListener
    │   │   └── pharmacy/                         # PharmacyService, PharmacyServiceImpl
    │   ├── storage/                              # FileHandler, PharmacyBillingStore, PharmacyBillingFileStore
    │   └── util/                                 # StorageException, UnauthorizedException, VisitNotifier & events
    └── resources/careflow/
        ├── login-view.fxml                       # Login screen layout
        ├── main-view.fxml                        # Main shell with sidebar navigation
        ├── dashboard-view.fxml                   # KPI overview dashboard
        ├── reports-view.fxml                     # Financial & inventory reports
        ├── users-view.fxml                       # Admin user management
        └── theme.css                             # Shared application stylesheet
```

---

## 2. Requirements

- **JDK 21** or later (configured via `maven.compiler.release` = `21` in `pom.xml`)
- **JavaFX 21.0.1** (downloaded automatically by Maven)
- No global Maven installation required (wrapper scripts `mvnw` / `mvnw.cmd` are included)

---

## 3. Compile and Run

Open a terminal in the project root folder (the folder containing `pom.xml`) and run:

```bash
# Windows (PowerShell / CMD)
.\mvnw.cmd javafx:run

# macOS / Linux
./mvnw javafx:run
```

Alternatively, open the folder as a Maven project in **IntelliJ IDEA** (or another Java IDE) and run `careflow.Main` or the `javafx:run` Maven goal.

> **Important:** Always run the application from the same working directory so it reads and updates the same `.ser` data files.

---

## 4. Login Credentials

On the first launch, `UserServiceImpl.createDefaultAdmin()` automatically creates a default **ADMIN** account if no users file exists yet. Additional staff accounts (`RECEPTIONIST`, `DOCTOR`, `PHARMACIST`, `ACCOUNTANT`) can be created from the **Users** screen while logged in as an Admin.

---

## 5. Data Storage

- **Format:** Java object serialization (`.ser` binary files) using `careflow.storage.FileHandler` and `PharmacyBillingFileStore`.
- **Location:** Saved in the application's working directory automatically on every add, edit, or status change.
- **First Launch:** If a `.ser` file does not exist yet, the system starts cleanly with an empty list. `DepartmentService` seeds 7 default departments (*Cardiology, Pediatrics, Dermatology, Neurology, Orthopedics, General Medicine, Dentistry*), and `UserServiceImpl` creates the default Admin account.
- **Auto-Incremented IDs:** Generated uniquely via `FileHandler.nextId(...)` and persisted across restarts.
- **Failure Handling & Rollback:** Failed saves throw/catch `StorageException`, revert the in-memory change so no partial state remains, and show an error dialog to the user. Corrupted or unreadable files display an error message instead of crashing.
- **Reset:** Delete the generated `.ser` files in the working directory to reset the system to a fresh state.

---

## 6. Validation Rules & Edge Cases

- **Authentication & Authorization:** Blank usernames/passwords and deactivated accounts are rejected at login. Non-admin access to user management throws `UnauthorizedException` via `UserServiceProxy`.
- **Patients:** Name is required, phone must be exactly 11 digits (`\d{11}`), and date of birth is required and cannot be in the future. Inactive patients cannot book appointments.
- **Doctors & Departments:** Names and specialties cannot be blank; duplicate department names are rejected. Consultation fees must be positive numbers. A working schedule requires at least one working day, `startTime < endTime`, and a duration long enough to fit at least one slot. Departments with active doctors cannot be deactivated.
- **Appointments:** Cannot book in the past, outside a doctor's working schedule, for an inactive doctor/patient, or in an already-booked slot. Cancelled appointments free their slot; completed, cancelled, and no-show appointments cannot be modified.
- **Queue & Consultations:** Check-in requires a `BOOKED` appointment for that patient and doctor on the current day and prevents duplicate check-ins. Vitals must be within valid ranges (temperature `30–45 °C`, heart rate `20–250 bpm`, blood pressure `40–300`, weight `> 0`), and prescription quantities must be positive whole numbers. Finished consultations cannot be re-completed.
- **Pharmacy:** Dispensing quantities must be at least 1 and cannot exceed available stock. Out-of-stock or missing medications cannot be dispensed in full; prescriptions can only be handled once. Rejections require a non-empty reason.
- **Billing:** All monetary amounts use `BigDecimal` rounded to 2 decimal places (`Money`). Payments and discounts must be greater than `0` and cannot exceed the remaining balance. Discounts are only allowed on `UNPAID` invoices; `PAID` invoices reject all further payments, discounts, and charges.