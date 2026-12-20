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

**CareFlow** is a desktop **Smart Hospital Management System** built with **Java 21**, **JavaFX 21.0.1**, and **Maven**. It simulates daily outpatient hospital operations through a unified, role-based graphical user interface. Staff sign in with role credentials to manage patients, doctors, departments, weekly schedules, appointments, prioritized waiting queues, medical consultations, prescriptions, pharmacy inventory, billing, and operational reports.

- **Presentation Layer (`careflow.gui` & `resources/careflow`):** JavaFX FXML views, programmatic screens, controllers, dialogs, and a centralized stylesheet (`theme.css`).
- **Business Logic Layer (`careflow.service`):** Core services, role-based protection proxy, reporting facade, appointment and invoice state machines, and cross-module handoffs.
- **Domain Model Layer (`careflow.model`):** Encapsulated entities, enums, validated builders, and exact currency handling (`BigDecimal` via `Money`).
- **Data Persistence Layer (`careflow.storage`):** Automatic Java binary serialization (`.ser`) with atomic rollback on save failure and clean recovery on read errors.
- **Cross-Cutting Utilities (`careflow.util`):** Custom domain exceptions and the event-driven observer mechanism (`VisitNotifier`, `VisitFinishedEvent`, `VisitFinishedListener`).

---

## 2. System Users & Role-Based Access Control (RBAC)

CareFlow enforces role-based navigation and authorization. Upon login, `MainController` builds the sidebar dynamically so each staff member sees only the modules allowed for their role. Privileged user-management operations are also enforced in the service layer via `UserServiceProxy`.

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
- Blank credentials or deactivated accounts are rejected immediately with inline error messages.
- Admins can add staff users (`RECEPTIONIST`, `DOCTOR`, `PHARMACIST`, `ACCOUNTANT`), reset passwords, deactivate accounts, and reactivate accounts.
- `CareFlowApp` passes only the `UserServiceProxy` to UI controllers so non-admin users cannot bypass the UI to call privileged methods.

### 3.2 Patient Directory
- **Screen:** `PatientScreen`
- **Service & Model:** `PatientService`, `Patient` (using `Patient.Builder`)
- Displays patients with ID, name, phone number, calculated age (`Period.between`), and active/inactive status.
- Supports real-time search/filtering by ID, name, or phone number, registering new patients, editing records, and soft-deactivating/reactivating patients (never permanently deleted).

### 3.3 Doctors & Departments
- **Screens:** `DoctorDepartmentScreen`, `DoctorPane`, `DepartmentPane`
- **Services & Models:** `DoctorService`, `DepartmentService`, `Doctor`, `Department`, `WorkingSchedule`
- **Departments tab:** Add, rename, deactivate, and reactivate departments. On first run, 7 sample departments are seeded automatically.
- **Doctors tab:** Add, edit, and deactivate/reactivate doctors with name, specialty, department, consultation fee (EGP), working days (`DayOfWeek`), start/end times (`06:00`–`23:30`), and slot duration (`10, 15, 20, 30, 45, or 60` minutes).
- `WorkingSchedule.generateSlots(LocalDate)` computes valid appointment start times, and switching between tabs automatically refreshes both views.

### 3.4 Appointment Scheduling
- **Screen:** `AppointmentScreen`
- **Service & Model:** `AppointmentService`, `Appointment`, `AppointmentStatus`, `AppointmentState`
- Displays a doctor's day as a slot table showing each generated time slot, assigned patient (if booked), and status (`Free` or current appointment status).
- Supports booking free slots, rescheduling, cancelling (immediately frees the slot), and marking no-shows. Prevents past bookings, out-of-hours bookings, inactive patient/doctor bookings, and double-booking.

### 3.5 Patient Check-In & Live Queue
- **Screen:** `QueueScreen`
- **Service & Model:** `QueueService`, `QueueEntry`, `QueueStatus`, `Priority`
- Shows live summary cards for **Waiting**, **Called**, and **In Consultation** alongside the full queue table.
- **Check-In:** Verifies a `BOOKED` appointment for that patient and doctor today (`LocalDate.now()`), prevents duplicate check-ins, transitions the appointment to `CHECKED_IN`, and issues a prioritized queue token (`HIGH`, `NORMAL`, `LOW`).
- **Actions:** **Call Next**, **Start Consultation** (opens `ConsultationScreen` and transitions the appointment to `IN_PROGRESS`), and **No Show**.

### 3.6 Medical Consultations & Prescriptions
- **Screen:** `ConsultationScreen`
- **Service & Model:** `ConsultationService`, `Consultation`, `VitalSigns`, `Prescription`, `PrescriptionItem`
- `MainController` retains a single shared `ConsultationScreen` instance so an active consultation survives tab switches.
- Five tabs: **Symptoms**, **Vitals** (temperature, heart rate, blood pressure, weight), **Diagnosis**, **Notes**, and **Prescription**.
- **Complete Visit** locks the consultation against further edits and publishes a `VisitFinishedEvent` via `VisitNotifier`.

### 3.7 Pharmacy & Inventory Management
- **Screen:** `PharmacyScreen` (Prescriptions & Inventory tabs)
- **Service & Model:** `PharmacyService`, `PharmacyServiceImpl`, `Medication`, `PharmacyPrescription`, `PharmacyPrescriptionItem`, `StockCheck`, `DispenseStatus`
- **Prescriptions tab:** Lists pending prescriptions (with a toggle for dispensed/rejected history) and runs live stock checks (`AVAILABLE`, `NOT_ENOUGH`, `OUT_OF_STOCK`, `NOT_IN_INVENTORY`). Supports **Dispense all**, **Dispense available** (partial), and **Reject** with a reason.
- **Inventory tab:** Lists all medications with ID, name, unit price, stock, reorder level, and stock indicator (`OK`, `Low`, `Out of stock`). Supports restocking and adding new medications.

### 3.8 Billing, Invoices & Payments
- **Screen:** `BillingScreen`
- **Service & Model:** `BillingService`, `BillingServiceImpl`, `InvoiceCreator`, `VisitInvoiceListener`, `Invoice`, `InvoiceItem`, `Payment`, `Money`, `InvoiceStatus`, `InvoiceState`
- Displays all invoices (or filtered by patient ID) with line items, payment history, and aggregate **collected** vs. **still owed** totals.
- Supports partial/full payments, **Pay full balance**, discounts (only on `UNPAID` invoices before the first payment), and extra charges.
- Uses `BigDecimal` rounded to 2 decimal places (`RoundingMode.HALF_UP`) via `Money`.

### 3.9 Dashboard & Reports
- **Screens:** `dashboard-view.fxml` (`DashboardController`), `reports-view.fxml` (`ReportsController`)
- **Service:** `ReportService`
- Acts as a **Facade** hiding cross-module coordination (`syncModules()` and aggregated KPI/table queries) from `DashboardController` and `ReportsController`.
- **Dashboard (`Overview`):** Calls `reportService.syncModules()` and renders live KPI cards (waiting patients, active consultations, pending prescriptions, collected revenue, outstanding balances, low-stock count) plus low-stock and active queue tables.
- **Reports:** Displays collected vs. outstanding revenue totals alongside detailed tables for all invoices, low-stock medications, and pending prescriptions.

---

## 4. End-to-End Outpatient Workflow

1. **Setup:** On first run, the default `ADMIN` account is created and 7 departments are seeded. Admin adds staff accounts and configures doctors.
2. **Registration & Booking:** Receptionist registers a patient (`Patient.Builder`) and books a slot (`BOOKED`).
3. **Check-In:** On the appointment date, Receptionist checks the patient in (`BOOKED` → `CHECKED_IN`) and creates a prioritized queue entry.
4. **Consultation:** Doctor calls the next patient and starts the consultation (`CHECKED_IN` → `IN_PROGRESS`), records clinical data and prescriptions, and clicks **Complete Visit**.
5. **Event Notification & Handoff:**
   - `VisitNotifier` directly notifies `QueueService` (`COMPLETED`) and `AppointmentService` (`IN_PROGRESS` → `COMPLETED`).
   - Finished visits are imported into Pharmacy and Billing via `PharmacyBillingModule.importFinishedVisits()` when opening or refreshing **Pharmacy**, **Billing**, **Overview**, or **Reports** (`ReportService.syncModules()`).
6. **Pharmacy Fulfillment:** Pharmacist checks stock and dispenses in full, dispenses available quantities, or rejects. Dispensed items automatically generate a pharmacy invoice.
7. **Payment Collection:** Accountant views invoices, optionally applies a discount (`UNPAID` only) or adds extra charges, and records payments until the invoice reaches `PAID`.

---

## 5. State Machines & Lifecycles

### 5.1 Appointment Lifecycle (`AppointmentState`)

| Current State | Allowed Actions & Next State |
| :--- | :--- |
| **BOOKED** | `reschedule()` → `BOOKED` · `checkIn()` → `CHECKED_IN` · `cancel()` → `CANCELLED` · `markNoShow()` → `NO_SHOW` |
| **CHECKED_IN** | `startConsultation()` → `IN_PROGRESS` · `markNoShow()` → `NO_SHOW` |
| **IN_PROGRESS** | `complete()` → `COMPLETED` |
| **COMPLETED** | *(Final state — all further transitions refused)* |
| **CANCELLED** | *(Final state — frees the slot; all further transitions refused)* |
| **NO_SHOW** | *(Final state — all further transitions refused)* |

### 5.2 Invoice Lifecycle (`InvoiceState`)

| Current State | Allowed Actions & Transitions |
| :--- | :--- |
| **UNPAID** | `addItem()` → `UNPAID` · `applyDiscount()` → `UNPAID` (or `PAID` if discount equals balance) · `pay(amount < balance)` → `PARTIALLY_PAID` · `pay(amount == balance)` → `PAID` |
| **PARTIALLY_PAID** | `addItem()` → `PARTIALLY_PAID` · `pay(amount < balance)` → `PARTIALLY_PAID` · `pay(amount == balance)` → `PAID` · `applyDiscount()` refused |
| **PAID** | *(Final state — `pay()`, `applyDiscount()`, and `addItem()` are all refused)* |

### 5.3 Queue & Prescription Lifecycles
- **Queue (`QueueStatus`):** `WAITING` → `CALLED` → `IN_CONSULTATION` → `COMPLETED` (or `NO_SHOW`).
- **Prescription (`DispenseStatus`):** `PENDING` → `DISPENSED` | `PARTIALLY_DISPENSED` | `REJECTED`.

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
    │   ├── model/                                # Domain entities, enums, billing & pharmacy models
    │   ├── service/                              # Business logic, state classes, facade, billing & pharmacy services
    │   ├── storage/                              # File persistence (FileHandler, PharmacyBillingFileStore)
    │   └── util/                                 # Exceptions & VisitNotifier observer classes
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

- **Encapsulation:** Entity fields are `private`, exposed through getters and validated setters/domain methods.
- **Abstraction:** Contracts are defined via interfaces and abstract classes (`Identifiable`, `UserService`, `BillingService`, `PharmacyService`, `AppointmentState`, `InvoiceState`, `OpenInvoiceState`, `VisitFinishedListener`, `PharmacyBillingStore`).
- **Inheritance:** State subclasses inherit shared default behavior from `AppointmentState` and `OpenInvoiceState`.
- **Polymorphism:** `AppointmentService` and `Invoice` delegate transitions dynamically to the active state object without status `switch` chains.

---

## 8. SOLID Principles in Code

- **SRP:** UI screens handle display/input; services orchestrate rules; models enforce invariants and transitions; `storage` handles disk I/O.
- **OCP:** Adding a new `AppointmentStatus` or `InvoiceStatus` only requires a new state subclass and enum constant.
- **LSP:** `UserServiceProxy` and `UserServiceImpl` are fully substitutable behind `UserService`.
- **ISP:** Focused interfaces (`Identifiable`, `VisitFinishedListener`, `PharmacyBillingStore`) keep dependencies minimal.
- **DIP:** Controllers and services depend on interfaces (`UserService`, `BillingService`, `PharmacyService`, `VisitFinishedListener`, `PharmacyBillingStore`).

---

## 9. Design Patterns Used

| Pattern | Category | Classes Involved | Problem Solved |
| :--- | :--- | :--- | :--- |
| **Builder** | Creational | `Patient.Builder`, `PharmacyPrescription.Builder` | Separates step-by-step construction and validation from instantiation. |
| **Protection Proxy** | Structural | `UserServiceProxy`, `UserServiceImpl`, `UserService` | Enforces admin-only authorization checks without cluttering core service logic. |
| **Facade** | Structural | `ReportService` | Provides a single simplified interface over `QueueService`, `ConsultationService`, `PharmacyService`, `BillingService`, and `PharmacyBillingModule` so the dashboard and reports controllers do not coordinate multiple subsystems directly. |
| **State** | Behavioral | `AppointmentState` (+ 6 states), `InvoiceState` (+ `OpenInvoiceState`, `UnpaidState`, `PartiallyPaidState`, `PaidState`) | Encapsulates valid transitions and allowed operations per lifecycle state. |
| **Observer** | Behavioral | `VisitNotifier`, `VisitFinishedEvent`, `VisitFinishedListener` | Decouples `ConsultationService` from `QueueService`, `AppointmentService`, Pharmacy, and Billing. |

---

## 10. Requirements

- **JDK 21** or later (`<maven.compiler.release>21</maven.compiler.release>`)
- **JavaFX 21.0.1** (fetched automatically by Maven)
- No global Maven install required (`mvnw` and `mvnw.cmd` are included)

---

## 11. Compile and Run

Open a terminal in the project root directory (the folder containing `pom.xml`) and run:

```bash
# Windows (PowerShell or Command Prompt)
.\mvnw.cmd javafx:run

# macOS / Linux
./mvnw javafx:run
```

> **Note:** `pom.xml` currently lists `<mainClass>Main</mainClass>` instead of `careflow.Main`. If `javafx:run` reports that `Main` cannot be found, either update `<mainClass>careflow.Main</mainClass>` in `pom.xml` or run `careflow.Main` directly from IntelliJ IDEA.

Always launch the application from the same working directory so it reads and writes the same `.ser` data files.

---

## 12. Login Credentials

On first run, `UserServiceImpl.createDefaultAdmin()` automatically creates a default **ADMIN** account if no users file exists. Sign in as Admin and use the **Users** screen to create `RECEPTIONIST`, `DOCTOR`, `PHARMACIST`, and `ACCOUNTANT` accounts.

---

## 13. Data Storage & Persistence

- **Format:** Java binary serialization (`.ser`) via `FileHandler` and `PharmacyBillingFileStore`.
- **Location:** Written directly in the application's working directory.
- **Auto-Save & Load:** Loaded on startup (or lazily for Pharmacy/Billing) and saved on every mutation.
- **Safe Rollback:** Services mutate copies or store old values before saving; if `StorageException` is thrown, changes are reverted in memory.
- **Reset:** Delete the generated `.ser` files from the working directory.

---

## 14. Validation Rules & Edge Cases

- **Authentication & Users:** Blank usernames/passwords and deactivated accounts are rejected. Non-admin calls to `UserServiceProxy` throw `UnauthorizedException`.
- **Patients:** Name required; phone must be 11 digits (`\d{11}`); date of birth required and not in the future. Inactive patients cannot book appointments.
- **Doctors & Departments:** Names/specialties required; duplicate department names rejected; fee `> 0`; working schedules require at least one day, `startTime < endTime`, and space for at least one slot. Departments with active doctors cannot be deactivated.
- **Appointments:** No past, out-of-hours, inactive-entity, or double-booked slots. Cancelled appointments free their slot; final states refuse changes.
- **Queue & Consultations:** Check-in requires a `BOOKED` appointment for today and blocks duplicates. Vitals bounds: temperature `30–45 °C`, heart rate `20–250 bpm`, blood pressure `40–300`, weight `> 0`. Prescription quantities must be positive integers.
- **Pharmacy:** Prices `> 0` with max 2 decimals; stock and reorder levels `>= 0`. Dispense quantities `>= 1` and `<=` stock. Rejections require a non-empty reason.
- **Billing:** `BigDecimal` rounded to 2 decimals via `Money`. Payments and discounts must be `> 0` and `<=` remaining balance. Discounts allowed only on `UNPAID` invoices.

---

## 15. Exception Handling & Failure Recovery

- **`StorageException`:** Caught on startup and during service saves to trigger rollback and display user-friendly `Dialogs.showError(...)` alerts.
- **`UnauthorizedException`:** Thrown by `UserServiceProxy` for unauthorized admin actions.
- **`BillingException` & `PharmacyException`:** Unchecked exceptions (extending `IllegalStateException`) caught by the GUI layer and shown cleanly in dialogs.
- **Graceful UI Fallbacks:** `PharmacyBillingScreens` catches load failures and displays an inline error label instead of crashing the window.

---

## 16. UML Diagrams

Editable draw.io diagrams are included in the repository root:
- `Project Use case diagram.drawio` — System actors and use cases across all roles
- `Project UML class diagram.drawio` — Complete class diagram of the CareFlow system
- `UML Package Diagram.drawio` — Layered package dependencies (`careflow.gui`, `careflow.service`, `careflow.model`, `careflow.storage`, `careflow.util`)
- `Project UML Appointment State Diagram.drawio` — Appointment lifecycle states and transitions
- `Project UML Booking Sequence Diagram.drawio` — Appointment booking sequence flow
- `Invoice State Diagram.drawio` — Invoice states, payment guards, and allowed actions *(note: references legacy `Result.fail` label; current code throws `BillingException`)*
- `Visit Billing Sequence Diagram.drawio` — Consultation completion to invoice sequence *(note: references legacy `Repository<Invoice>` and `Result<Invoice>` labels; current code uses `PharmacyBillingStore` and unchecked exceptions)*[cite: 17]
