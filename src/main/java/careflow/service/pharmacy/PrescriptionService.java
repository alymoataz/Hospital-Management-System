package careflow.service.pharmacy;

import careflow.model.Medication;
import careflow.model.Prescription;
import careflow.model.PrescriptionItem;
import careflow.util.Result;

import java.util.List;

// What the doctor's consultation screen (P3) needs from the pharmacy. Role: Doctor.
// Kept apart from PharmacyService (Interface Segregation): P3 sees only these three methods,
// and the pharmacist's operations stay hidden from the doctor.
public interface PrescriptionService {

    // The medications the doctor can choose from (to start a PrescriptionItem.Builder).
    List<Medication> getMedicationCatalog();

    // Handoff P3 -> P4: the doctor creates the prescription, it appears in the pharmacy's pending list.
    Result<Prescription> createPrescription(String patientId, String patientName, String doctorName,
                                            List<PrescriptionItem> items);

    // Previous prescriptions, for the patient's medical file.
    List<Prescription> getPrescriptionsForPatient(String patientId);
}
