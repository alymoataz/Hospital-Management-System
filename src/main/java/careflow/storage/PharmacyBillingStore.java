package careflow.storage;

import java.util.List;

// Where the Pharmacy and Billing services keep their records.
// The services only know this interface (Dependency Inversion), so they don't care how records are saved,
// and the tests can use a store that keeps everything in memory.
// Both methods throw the team's careflow.util.StorageException when the file can't be read or written.
public interface PharmacyBillingStore<T> {

    // Returns every saved record, or an empty list when nothing was saved yet.
    List<T> loadAll();

    // Replaces the saved records with this list.
    void saveAll(List<T> records);
}