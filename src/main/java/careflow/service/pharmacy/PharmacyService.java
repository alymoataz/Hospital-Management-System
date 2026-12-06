package careflow.service.pharmacy;

import careflow.model.Medication;
import careflow.model.Prescription;
import careflow.util.Result;

import java.math.BigDecimal;
import java.util.List;

// What the pharmacist's screen needs (Module 6). Role: Pharmacist.
// The screen only knows this interface, so Aly's Proxy can stand in front of the real
// service to check the role (Scenario 1: unauthorized operation).
public interface PharmacyService {

    List<Prescription> getPendingPrescriptions();

    // One quantity per prescription item, in the same order as the items (0 = not given).
    Result<Prescription> dispense(String prescriptionId, List<Integer> quantities);

    Result<Prescription> reject(String prescriptionId, String reason);

    List<Medication> getInventory();

    // Also used by Aly's dashboard ("low-stock medication").
    List<Medication> getLowStockMedications();

    Result<Medication> addMedication(String name, BigDecimal unitPrice, int stock, int reorderLevel);

    Result<Medication> addStock(String medicationId, int quantity);
}
