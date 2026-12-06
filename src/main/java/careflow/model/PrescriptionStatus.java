package careflow.model;

// Life cycle of a prescription at the pharmacy.
public enum PrescriptionStatus {
    PENDING,              // waiting at the pharmacy
    DISPENSED,            // every medication handed over in full
    PARTIALLY_DISPENSED,  // handed over what was possible, the rest was not available
    REJECTED              // the pharmacist refused it (a reason is recorded)
}
