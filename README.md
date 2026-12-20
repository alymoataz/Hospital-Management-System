# CareFlow — Smart Hospital Management System

**Programming II, Fall 2026**  
**Alexandria University, Faculty of Engineering**  
**Department of Computer and Communication Engineering**  
**Specialized Scientific Programs (SSP)**

---

## Table of Contents

1. [System Description](#1-system-description)
2. [System Users & Role-Based Access Control (RBAC)](#2-system-users--role-based-access-control-rbac)
3. [Detailed Module Breakdown](#3-detailed-module-breakdown)
   - [3.1 Authentication & User Management](#31-authentication--user-management)
   - [3.2 Patient Directory](#32-patient-directory)
   - [3.3 Doctors & Departments](#33-doctors--departments)
   - [3.4 Appointment Scheduling](#34-appointment-scheduling)
   - [3.5 Patient Check-In & Live Queue](#35-patient-check-in--live-queue)
   - [3.6 Medical Consultations & Prescriptions](#36-medical-consultations--prescriptions)
   - [3.7 Pharmacy & Inventory Management](#37-pharmacy--inventory-management)
   - [3.8 Billing, Invoices & Payments](#38-billing-invoices--payments)
   - [3.9 Dashboard & Reports](#39-dashboard--reports)
4. [End-to-End Outpatient Workflow](#4-end-to-end-outpatient-workflow)
5. [State Machines & Lifecycles](#5-state-machines--lifecycles)
   - [5.1 Appointment Lifecycle](#51-appointment-lifecycle)
   - [5.2 Invoice Lifecycle](#52-invoice-lifecycle)
   - [5.3 Queue & Prescription Lifecycles](#53-queue--prescription-lifecycles)
6. [Architecture & Package Structure](#6-architecture--package-structure)
7. [Object-Oriented Programming (OOP) Principles](#7-object-oriented-programming-oop-principles)
8. [SOLID Principles in Code](#8-solid-principles-in-code)
9. [Design Patterns Used](#9-design-patterns-used)
10. [Requirements](#10-requirements)
11. [Compile and Run](#11-compile-and-run)
12. [Login Credentials](#12-login-credentials)
13. [Data Storage & Persistence](#13-data-storage--persistence)
14. [Validation Rules & Edge Cases](#14-validation-rules--edge-cases)
15. [Exception Handling & Failure Recovery](#15-exception-handling--failure-recovery)
16. [UML Diagrams](#16-uml-diagrams)

---

## 1. System Description

**CareFlow** is a desktop **Smart Hospital Management System** built with **Java 21**, **JavaFX 21**, and **Maven**. It simulates the complete daily outpatient operations of a modern hospital through a unified, role-based graphical user interface. Hospital staff sign in with their role credentials and manage patients, doctors, departments, weekly schedules, appointments, prioritized waiting queues, medical consultations, prescriptions, pharmacy inventory, billing, and operational reports.

The project is engineered around clean layered architecture and maintainability rather than simple button-driven scripting:
- **Presentation Layer (`careflow.gui` & `resources/careflow`):** JavaFX FXML views, programmatic screens, controllers, dialogs, and a centralized stylesheet (`theme.css`).
- **Business Logic Layer (`careflow.service`):** Services, role-based protection proxy, appointment and invoice state machines, and cross-module handoffs.
- **Domain Model Layer (`careflow.model`):** Encapsulated entities, enums, validated builders, and exact currency handling (`BigDecimal` via `Money`).
- **Data Persistence Layer (`careflow.storage`):** Automatic Java binary serialization (`.ser`) with atomic rollback on save failure and clean recovery on read errors.
- **Cross-Cutting Utilities (`careflow.util`):** Custom domain exceptions and the event-driven observer mechanism (`VisitNotifier`, `VisitFinishedEvent`, `VisitFinishedListener`).

---

## 2. System Users & Role-Based Access Control (RBAC)

CareFlow enforces strict role-based navigation and authorization. Upon login, `MainController` builds the sidebar dynamically so each staff member sees only the modules relevant to their role. In addition, privileged user-management operations are enforced in the service layer via `UserServiceProxy`.

| Role | Accessible Screens | Responsibilities |
| :--- | :--- | :--- |
| **ADMIN** | Overview, Users, Doctors, Patients, Appointments, Patient Queue, Consultations, Pharmacy, Billing, Reports | Full administrative access: manage staff accounts, departments, doctors, system operations, and KPI reports. |
| **RECEPTIONIST** | Patients, Appointments, Patient Queue | Register and update patients, book/reschedule/cancel appointments, check patients in, and manage the live waiting queue. |
| **DOCTOR** | Appointments, Patient Queue, Consultations, Patients | View schedules and patients, call patients, run consultations, record vitals/diagnoses/notes, create prescriptions, and complete visits. |
| **PHARMACIST** | Pharmacy | Review pending prescriptions, check live stock availability, dispense in full or partially, reject prescriptions with a reason, and manage inventory. |
| **ACCOUNTANT** | Billing, Reports | Review auto-generated invoices, record full or partial payments, apply discounts, add extra charges, and monitor revenue/balances. |

---

## 3. Detailed Module Breakdown

### 3.1 Authentication & User Management
- **Screens:** `login-view.fxml` (`LoginController`), `users-view.fxml` (`UsersController`)
- **Services:** `AuthService`, `UserService`, `UserServiceImpl`, `UserServiceProxy`
- Staff authenticate using a username and password. Blank credentials or deactivated accounts are rejected immediately with clear inline error messages.
- Admins can add new staff users (roles: `RECEPTIONIST`, `DOCTOR`, `PHARMACIST`, `ACCOUNTANT`), reset passwords, deactivate accounts, and reactivate accounts.
- `CareFlowApp` passes only the `UserServiceProxy` to UI controllers so non-admin users cannot bypass the UI to invoke privileged user-management methods.

### 3.2 Patient Directory
- **Screen:** `PatientScreen`
- **Service & Model:** `PatientService`, `Patient` (using `Patient.Builder`)
- Displays all registered patients with ID, name, phone number, calculated age (using `Period.between`), and active/inactive status.
- Supports real-time search/filtering by patient ID, name, or phone number.
- Supports registering new patients, editing existing records, and soft-deactivating/reactivating patients. Patients are never permanently deleted, ensuring historical appointments, consultations, and invoices remain intact.

### 3.3 Doctors & Departments
- **Screens:** `DoctorDepartmentScreen` (tabbed container), `DoctorPane`, `DepartmentPane`
- **Services & Models:** `DoctorService`, `DepartmentService`, `Doctor`, `Department`, `WorkingSchedule`
- **Departments tab:** Add, rename, deactivate, and reactivate departments. On first run, 7 sample departments are seeded automatically: *Cardiology, Pediatrics, Dermatology, Neurology, Orthopedics, General Medicine, and Dentistry*.
- **Doctors tab:** Add, edit, and deactivate/reactivate doctors with their name, specialty, assigned department, consultation fee (in EGP), working days (`DayOfWeek`), start/end times (`06:00`–`23:30`), and slot duration (`10, 15, 20, 30, 45, or 60` minutes).
- `WorkingSchedule.generateSlots(LocalDate)` dynamically computes valid appointment start times for any date, and `isWorkingTime(LocalDate, LocalTime)` prevents out-of-hours bookings.
- Switching between the Doctors and Departments tabs automatically refreshes both views so renames and deactivations stay synchronized.

### 3.4 Appointment Scheduling
- **Screen:** `AppointmentScreen`
- **Service & Model:** `AppointmentService`, `Appointment`, `AppointmentStatus`, `AppointmentState` (and subclasses)
- Displays a doctor's day as a slot table showing every generated time slot, the assigned patient (if booked), and the slot status (`Free` or the appointment's current status).
- Supports booking free slots, rescheduling booked appointments (automatically excluding the appointment's own slot so it cannot clash with itself), cancelling appointments (which immediately frees the slot), and marking no-shows.
- Prevents booking for inactive patients/doctors, booking in the past, booking outside working hours, or double-booking occupied slots.

### 3.5 Patient Check-In & Live Queue
- **Screen:** `QueueScreen`
- **Service & Model:** `QueueService`, `QueueEntry`, `QueueStatus`, `Priority`
- Displays live summary cards for **Waiting**, **Called**, and **In Consultation** counts alongside the full queue table (Token, Patient, Doctor, Priority, Status).
- **Check-In:** Verifies the patient has a `BOOKED` appointment with the selected doctor for today (`LocalDate.now()`) and is not already checked in, then transitions the appointment to `CHECKED_IN` and issues a queue token with priority (`HIGH`, `NORMAL`, or `LOW`).
- **Actions:** Doctors/receptionists can **Call Next**, **Start Consultation** (which automatically opens the `ConsultationScreen` for that patient and transitions the appointment to `IN_PROGRESS`), or mark a patient as **No Show**.

### 3.6 Medical Consultations & Prescriptions
- **Screen:** `ConsultationScreen`
- **Service & Model:** `ConsultationService`, `Consultation`, `VitalSigns`, `Prescription`, `PrescriptionItem`
- `MainController` keeps a single shared `ConsultationScreen` instance so an active consultation survives switching tabs.
- Organized into five tabs: **Symptoms**, **Vitals** (temperature, heart rate, blood pressure, weight), **Diagnosis**, **Notes**, and **Prescription** (medication, dosage, frequency, duration, instructions, quantity).
- Clicking **Complete Visit** locks the consultation against further edits, saves the finished state, and fires a `VisitFinishedEvent` through `VisitNotifier`.

### 3.7 Pharmacy & Inventory Management
- **Screen:** `PharmacyScreen` (Prescriptions & Inventory tabs)
- **Service & Model:** `PharmacyService`, `PharmacyServiceImpl`, `Medication`, `PharmacyPrescription`, `PharmacyPrescriptionItem`, `StockCheck`, `DispenseStatus`
- **Prescriptions tab:** Lists pending prescriptions received from completed visits (with a toggle to view dispensed/rejected history). Selecting a prescription runs a live **Stock Check** classifying each medicine as `AVAILABLE`, `NOT_ENOUGH`, `OUT_OF_STOCK`, or `NOT_IN_INVENTORY`.
- **Dispensing options:**
  - *Dispense all:* Deducts stock and marks the prescription `DISPENSED` only if every medicine has sufficient stock.
  - *Dispense available:* Gives whatever quantity is currently in stock and marks the prescription `PARTIALLY_DISPENSED`.
  - *Reject:* Records a rejection reason and marks the prescription `REJECTED`.
- **Inventory tab:** Displays all medications with ID, name, unit price, current stock, reorder level, and stock level indicator (`OK`, `Low`, `Out of stock`). Supports restocking existing medications, adding new medications, and highlighting low-stock warnings.

### 3.8 Billing, Invoices & Payments
- **Screen:** `BillingScreen`
- **Service & Model:** `BillingService`, `BillingServiceImpl`, `InvoiceCreator`, `VisitInvoiceListener`, `Invoice`, `InvoiceItem`, `Payment`, `Money`, `InvoiceStatus`, `InvoiceState` (and subclasses)
- Displays all invoices (or filtered by a specific patient ID) with Invoice ID, Patient, Description, Date, Total, Paid, Balance, and Status, plus aggregate totals for **collected** and **still owed**.
- Selecting an invoice displays its line items and payment history.
- **Supported actions:** Record a custom partial/full payment, click **Pay full balance**, apply a discount (allowed only on `UNPAID` invoices before the first payment), or add extra charges (e.g., lab tests).
- Uses `BigDecimal` with scale 2 and `RoundingMode.HALF_UP` via `Money` to eliminate floating-point rounding errors.

### 3.9 Dashboard & Reports
- **Screens:** `dashboard-view.fxml` (`DashboardController`), `reports-view.fxml` (`ReportsController`)
- **Service:** `ReportService`
- **Dashboard (`Overview`):** Syncs modules and displays live KPI cards (waiting patients, active consultations, pending prescriptions, collected revenue, outstanding balances, low-stock count) plus tables for low-stock medications and the active queue.
- **Reports:** Displays collected vs. outstanding revenue totals alongside detailed tables for all invoices, low-stock medications, and pending prescriptions.

---

## 4. End-to-End Outpatient Workflow

1. **System Setup:** On first launch, the default Admin account is created and 7 departments are seeded. The Admin adds staff accounts and configures doctors with their specialties, fees, and working schedules.
2. **Registration & Booking:** A Receptionist registers a patient (`Patient.Builder`) and books an available slot matching a doctor's `WorkingSchedule` (`BOOKED`).
3. **Arrival & Check-In:** On the appointment date, the Receptionist checks the patient in. The appointment transitions `BOOKED` → `CHECKED_IN` and a queue entry is created with a token and priority.
4. **Consultation:** The Doctor calls the next patient and starts the consultation (`CHECKED_IN` → `IN_PROGRESS`), opening `ConsultationScreen`. The Doctor records symptoms, vitals, diagnosis, notes, and any prescription items, then clicks **Complete Visit**.
5. **Automated Handoff (`VisitNotifier`):** Finishing the consultation publishes a `VisitFinishedEvent` to all registered listeners:
   - `QueueService` updates the queue entry to `COMPLETED`.
   - `AppointmentService` transitions the appointment from `IN_PROGRESS` → `COMPLETED`.
   - Pharmacy receives pending prescriptions for fulfillment.
   - Billing (`VisitInvoiceListener`) creates an `UNPAID` visit invoice.
6. **Pharmacy Fulfillment:** The Pharmacist checks stock and either dispenses in full, dispenses available quantities, or rejects the prescription. Dispensed items automatically generate a pharmacy invoice.
7. **Payment Collection:** The Accountant views the patient's invoices, optionally applies a discount (while `UNPAID`) or adds extra charges, and records full or partial payments until the invoice reaches `PAID`.

---

## 5. State Machines & Lifecycles

### 5.1 Appointment Lifecycle

Implemented with the **State Pattern** via `AppointmentState`:

| Current State | Allowed Actions & Next State |
| :--- | :--- |
| **BOOKED** | `reschedule()` → `BOOKED` · `checkIn()` → `CHECKED_IN` · `cancel()` → `CANCELLED` · `markNoShow()` → `NO_SHOW` |
| **CHECKED_IN** | `startConsultation()` → `IN_PROGRESS` · `markNoShow()` → `NO_SHOW` |
| **IN_PROGRESS** | `complete()` → `COMPLETED` |
| **COMPLETED** | *(Final state — all further transitions refused)* |
| **CANCELLED** | *(Final state — frees the slot; all further transitions refused)* |
| **NO_SHOW** | *(Final state — all further transitions refused)* |

### 5.2 Invoice Lifecycle

Implemented with the **State Pattern** via `InvoiceState`:

| Current State | Allowed Actions & Transitions |
| :--- | :--- |
| **UNPAID** | `addItem()` → `UNPAID` · `applyDiscount()` → `UNPAID` (or `PAID` if discount equals balance) · `pay(amount < balance)` → `PARTIALLY_PAID` · `pay(amount == balance)` → `PAID` |
| **PARTIALLY_PAID** | `addItem()` → `PARTIALLY_PAID` · `pay(amount < balance)` → `PARTIALLY_PAID` · `pay(amount == balance)` → `PAID` · `applyDiscount()` refused |
| **PAID** | *(Final state — `pay()`, `applyDiscount()`, and `addItem()` are all refused)* |

### 5.3 Queue & Prescription Lifecycles
- **Queue (`QueueStatus`):** `WAITING` → `CALLED` → `IN_CONSULTATION` → `COMPLETED` (or `NO_SHOW`).
- **Prescription (`DispenseStatus`):** `PENDING` → `DISPENSED` | `PARTIALLY_DISPENSED` | `REJECTED`. Once handled, a prescription cannot be dispensed or rejected again.

---

## 6. Architecture & Package Structure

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
    │   ├── Main.java                             # Entry point launching CareFlowApp
    │   ├── CareFlowApp.java                      # Service wiring, listener registration, Scene setup
    │   ├── Controller.java                       # Default template controller
    │   ├── gui/                                  # Presentation layer (JavaFX screens & controllers)
    │   │   ├── LoginController.java              # Login screen logic
    │   │   ├── MainController.java               # Role-based sidebar & screen switching
    │   │   ├── DashboardController.java          # Live KPI overview dashboard
    │   │   ├── ReportsController.java            # Financial & inventory reports
    │   │   ├── UsersController.java              # Admin user management
    │   │   ├── PatientScreen.java                # Patient directory & add/edit dialog
    │   │   ├── DoctorDepartmentScreen.java       # Tabbed host for doctors & departments
    │   │   ├── DoctorPane.java                   # Doctor CRUD & working schedule form
    │   │   ├── DepartmentPane.java               # Department CRUD
    │   │   ├── AppointmentScreen.java            # Daily slot view & booking/rescheduling
    │   │   ├── QueueScreen.java                  # Check-in, tokens, Call Next, No Show
    │   │   ├── ConsultationScreen.java           # Symptoms, vitals, diagnosis, notes, Rx
    │   │   ├── PharmacyScreen.java               # Prescriptions stock check, dispense & inventory
    │   │   ├── BillingScreen.java                # Invoices, line items, payments, discounts
    │   │   ├── PharmacyBillingScreens.java       # Safe loader with error fallback
    │   │   ├── PharmacyBillingUi.java            # Shared table/card/button UI helpers
    │   │   ├── ScreenHelper.java                 # Shared error & label helpers
    │   │   └── Dialogs.java                      # Standard error, success & confirm alerts
    │   ├── model/                                # Domain entities & enums
    │   │   ├── Identifiable.java                 # Serializable contract (getId/setId)
    │   │   ├── User.java, Role.java
    │   │   ├── Patient.java                      # Uses Patient.Builder
    │   │   ├── Department.java, Doctor.java, WorkingSchedule.java
    │   │   ├── Appointment.java, AppointmentStatus.java
    │   │   ├── QueueEntry.java, QueueStatus.java, Priority.java
    │   │   ├── Consultation.java, VitalSigns.java, Prescription.java, PrescriptionItem.java
    │   │   ├── billing/                          # BillingException, Invoice, InvoiceItem, InvoiceState,
    │   │   │                                     # InvoiceStatus, Money, OpenInvoiceState, PaidState,
    │   │   │                                     # PartiallyPaidState, Payment, UnpaidState
    │   │   └── pharmacy/                         # DispenseStatus, Medication, PharmacyException,
    │   │                                         # PharmacyPrescription, PharmacyPrescriptionItem, StockCheck
    │   ├── service/                              # Business logic & state classes
    │   │   ├── AuthService.java
    │   │   ├── UserService.java, UserServiceImpl.java, UserServiceProxy.java
    │   │   ├── PatientService.java, DepartmentService.java, DoctorService.java
    │   │   ├── AppointmentService.java, AppointmentState.java
    │   │   ├── BookedState.java, CheckedInState.java, InProgressState.java,
    │   │   │   CompletedState.java, CancelledState.java, NoShowState.java
    │   │   ├── QueueService.java, ConsultationService.java, ReportService.java
    │   │   ├── PharmacyBillingModule.java, PharmacyBillingHandoff.java
    │   │   ├── billing/                          # BillingService, BillingServiceImpl, InvoiceCreator, VisitInvoiceListener
    │   │   └── pharmacy/                         # PharmacyService, PharmacyServiceImpl
    │   ├── storage/                              # File persistence layer
    │   │   ├── FileHandler.java                  # Generic .ser load/save & nextId() generator
    │   │   ├── PharmacyBillingStore.java         # Persistence interface for pharmacy & billing
    │   │   └── PharmacyBillingFileStore.java     # Concrete .ser store implementation
    │   └── util/                                 # Cross-cutting exceptions & observer events
    │       ├── StorageException.java
    │       ├── UnauthorizedException.java
    │       ├── VisitFinishedEvent.java
    │       ├── VisitFinishedListener.java
    │       └── VisitNotifier.java
    └── resources/careflow/
        ├── login-view.fxml
        ├── main-view.fxml
        ├── dashboard-view.fxml
        ├── reports-view.fxml
        ├── users-view.fxml
        └── theme.css
```

---

## 7. Object-Oriented Programming (OOP) Principles

- **Encapsulation:** All entity fields are `private` and exposed only through getters and validated setters or domain methods (e.g., `Patient.setPhoneNumber(...)`, `Doctor.setConsultationFee(...)`, `Medication.removeStock(...)`, `Invoice.pay(...)`).
- **Abstraction:** Core contracts are defined via interfaces and abstract classes (`Identifiable`, `UserService`, `BillingService`, `PharmacyService`, `AppointmentState`, `InvoiceState`, `OpenInvoiceState`, `VisitFinishedListener`, `PharmacyBillingStore`).
- **Inheritance:** State subclasses inherit default refusal behavior from `AppointmentState` (`CancelledState`, `CompletedState`, `NoShowState`), and `UnpaidState` / `PartiallyPaidState` inherit shared payment and charge logic from `OpenInvoiceState`.
- **Polymorphism:** `AppointmentService` invokes `checkIn()`, `start()`, `complete()`, `cancel()`, and `markNoShow()` on the active `AppointmentState` object, and `Invoice` delegates `pay()`, `applyDiscount()`, and `addItem()` to `status.state()`.

---

## 8. SOLID Principles in Code

- **Single Responsibility Principle (SRP):** UI screens only handle interaction and rendering; services own business rules and validation orchestration; models enforce field invariants and state transitions; `FileHandler` and `PharmacyBillingFileStore` handle disk I/O.
- **Open/Closed Principle (OCP):** Adding a new `AppointmentStatus` or `InvoiceStatus` only requires adding a new `AppointmentState` / `InvoiceState` subclass without modifying existing state classes or writing large switch/if-else chains inside `Invoice` or `AppointmentService`.
- **Liskov Substitution Principle (LSP):** `UserServiceProxy` and `UserServiceImpl` are completely substitutable behind the `UserService` interface.
- **Interface Segregation Principle (ISP):** Focused interfaces like `Identifiable`, `VisitFinishedListener`, and `PharmacyBillingStore` ensure classes only depend on the methods they actually need.
- **Dependency Inversion Principle (DIP):** High-level services and controllers depend on abstractions (`UserService`, `BillingService`, `PharmacyService`, `VisitFinishedListener`, `PharmacyBillingStore`) rather than concrete file or UI implementations.

---

## 9. Design Patterns Used

| Pattern | Category | Classes Involved | Problem Solved |
| :--- | :--- | :--- | :--- |
| **Builder** | Creational | `Patient.Builder`, `PharmacyPrescription.Builder` | Separates step-by-step construction and full validation from instantiation so half-filled or invalid patients/prescriptions can never exist. |
| **Protection Proxy** | Structural | `UserServiceProxy`, `UserServiceImpl`, `UserService` | Intercepts user-management calls to enforce admin-only authorization checks without cluttering core persistence/service logic. |
| **State** | Behavioral | `AppointmentState` (+ 6 states), `InvoiceState` (+ `OpenInvoiceState`, `UnpaidState`, `PartiallyPaidState`, `PaidState`) | Encapsulates valid transitions and allowed operations for every appointment and invoice lifecycle state. |
| **Observer** | Behavioral | `VisitNotifier`, `VisitFinishedEvent`, `VisitFinishedListener` | Decouples `ConsultationService` from `QueueService`, `AppointmentService`, Pharmacy, and Billing when a visit is completed. |

---

## 10. Requirements

- **JDK 21** or later (configured via `<maven.compiler.release>21</maven.compiler.release>` in `pom.xml`)
- **JavaFX 21.0.1** (`javafx-controls` and `javafx-fxml` are fetched automatically by Maven)
- No global Maven installation is required — the repository includes `mvnw` and `mvnw.cmd`

---

## 11. Compile and Run

Open a terminal in the project root directory (the folder containing `pom.xml`) and run:

```bash
# Windows (PowerShell or Command Prompt)
.\mvnw.cmd javafx:run

# macOS / Linux
./mvnw javafx:run
```

Alternatively, open the repository as a **Maven project** in **IntelliJ IDEA** (or another Java IDE) and either run `careflow.Main` or execute the Maven `javafx:run` goal.

> **Important:** Always launch the application from the same working directory so it reads and writes the same `.ser` data files.

---

## 12. Login Credentials

On the first run, `UserServiceImpl.createDefaultAdmin()` automatically creates a default **ADMIN** account if no users file exists. Once signed in as Admin, open the **Users** screen to create accounts for `RECEPTIONIST`, `DOCTOR`, `PHARMACIST`, and `ACCOUNTANT` roles.

---

## 13. Data Storage & Persistence

- **Format:** Java object serialization (`.ser` binary files) managed by `careflow.storage.FileHandler` and `PharmacyBillingFileStore`.
- **Location:** Written directly in the application's working directory.
- **Auto-Save & Load:** Data is loaded on startup and saved automatically after every creation, edit, status transition, dispensing operation, or payment.
- **First Launch:** Missing `.ser` files start cleanly as empty collections. `DepartmentService` seeds 7 default departments, and `UserServiceImpl` creates the default Admin account.
- **Unique ID Generation:** `FileHandler.nextId(prefix, list)` generates sequential prefixed IDs (e.g., `D`, `DR`, `A`, `CON`, `PRE`) that continue cleanly across restarts.
- **Safe Rollback:** Services mutate copies or save old field values before calling `FileHandler.save(...)`. If saving fails (`StorageException`), changes are reverted in memory so no inconsistent state remains.
- **Reset:** Delete the generated `.ser` files from the working directory to reset the application to a clean initial state.

---

## 14. Validation Rules & Edge Cases

- **Authentication & Users:** Blank usernames/passwords and deactivated accounts are rejected at login. Unauthorized calls to `UserServiceProxy` throw `UnauthorizedException`.
- **Patients:** Name is required, phone must be exactly 11 digits (`\d{11}`), and date of birth is required and cannot be in the future. Inactive patients cannot book appointments.
- **Doctors & Departments:** Department and doctor names and specialties cannot be blank; duplicate department names are rejected (case- and whitespace-normalized). Consultation fees must be positive numbers (`> 0`). Working schedules require at least one day, `startTime < endTime`, and hours long enough to fit at least one slot. Departments with active doctors cannot be deactivated.
- **Appointments:** Cannot book in the past, outside a doctor's working schedule, for an inactive doctor/patient, or into an occupied slot. Cancelled appointments release their slot; completed, cancelled, and no-show appointments reject further changes.
- **Queue & Consultations:** Check-in requires a `BOOKED` appointment for that patient and doctor on the current day and blocks duplicate check-ins. Vital signs must fall within valid bounds (`temperature: 30–45 °C`, `heart rate: 20–250 bpm`, `blood pressure: 40–300`, `weight: > 0`), and prescription quantities must be positive whole numbers. Finished consultations cannot be re-completed.
- **Pharmacy:** Medication prices must be positive with at most 2 decimal places; stock and reorder levels cannot be negative. Dispensing quantities must be at least 1 and cannot exceed available stock. Rejections require a non-empty reason, and handled prescriptions cannot be processed again.
- **Billing:** All amounts use `BigDecimal` rounded to 2 decimal places via `Money` (rejecting inputs with more than 2 decimal places). Payments and discounts must be greater than `0` and cannot exceed the remaining balance. Discounts are permitted only on `UNPAID` invoices. `PAID` invoices reject all further payments, discounts, and charges.

---

## 15. Exception Handling & Failure Recovery

- **`StorageException`:** Raised when reading or writing `.ser` files fails. Caught in `CareFlowApp` on startup and in services during updates to trigger rollback and display user-friendly `Dialogs.showError(...)` alerts without crashing.
- **`UnauthorizedException`:** Raised by `UserServiceProxy` when a non-admin attempts restricted user-management actions.
- **`BillingException` & `PharmacyException`:** Unchecked domain exceptions (extending `IllegalStateException`) used to surface invalid billing/pharmacy state transitions cleanly to the GUI layer.
- **Graceful UI Fallbacks:** `PharmacyBillingScreens` catches runtime load failures and displays an inline error message instead of crashing the main window.

---

## 16. UML Diagrams

Editable draw.io diagrams are included in the repository root and match the implemented codebase:
- `UML Package Diagram.drawio` — Layered package dependencies (`careflow.gui`, `careflow.service`, `careflow.model`, `careflow.storage`, `careflow.util`)
- `Project UML Appointment State Diagram.drawio` — Appointment lifecycle states and transition methods
- `Invoice State Diagram.drawio` — Invoice states, payment guards, and allowed actions
- `Visit Billing Sequence Diagram.drawio` — Sequence from clicking **Complete Visit** in `ConsultationScreen` to saving the generated `Invoice`
