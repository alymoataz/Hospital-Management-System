package careflow.storage;

import java.io.IOException;
import java.util.List;

// Where the Pharmacy and Billing services keep their records.
// The services only know this interface (Dependency Inversion), so the file version below can be
// swapped for the team's StorageEngine with a small adapter, and the tests can use a store in memory.
public interface PharmacyBillingStore<T> {

    // Returns every saved record, or an empty list when nothing was saved yet.
    List<T> loadAll() throws IOException;

    // Replaces the saved records with this list.
    void saveAll(List<T> records) throws IOException;
}