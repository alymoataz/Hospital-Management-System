package careflow.service.pharmacy;

import careflow.model.pharmacy.Medication;
import careflow.model.pharmacy.PharmacyPrescription;
import careflow.model.pharmacy.StockCheck;

import java.math.BigDecimal;
import java.util.List;

// Everything the pharmacy screen can do.
// Every change is saved. If saving fails, the change is undone and a PharmacyException explains what happened.
public interface PharmacyService {

    // ---- Prescriptions (handoff: Person 3 creates them, the pharmacy dispenses them) ----

    void receivePrescription(PharmacyPrescription prescription);

    // True when the pharmacy already received the prescription with this ID.
    boolean hasPrescription(String prescriptionId);

    List<PharmacyPrescription> getPendingPrescriptions();

    List<PharmacyPrescription> getAllPrescriptions();

    // How much of each medicine on the prescription can be given right now.
    List<StockCheck> checkStock(String prescriptionId);

    // Gives everything. Refused if any medicine is unavailable or short.
    PharmacyPrescription dispense(String prescriptionId);

    // Gives only what is in stock (partial dispensing).
    PharmacyPrescription dispenseAvailable(String prescriptionId);

    PharmacyPrescription reject(String prescriptionId, String reason);

    // ---- Inventory ----

    List<Medication> getInventory();

    List<Medication> getLowStockMedications();

    Medication addMedication(String name, BigDecimal unitPrice, int stock, int reorderLevel);

    Medication restock(String medicationId, int quantity);
}