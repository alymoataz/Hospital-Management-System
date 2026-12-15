package careflow.storage;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

// Adapter pattern (structural).
// Person 1's FileHandler saves and loads lists with static methods. This class adapts it to the
// PharmacyBillingStore interface that the Pharmacy and Billing services use, so all of Person 4's
// data is saved by the team's own storage, as <fileName>.ser.
public class PharmacyBillingFileStore<T extends Serializable> implements PharmacyBillingStore<T> {

    private final String fileName;

    public PharmacyBillingFileStore(String fileName) {
        this.fileName = Objects.requireNonNull(fileName);
    }

    @Override
    public List<T> loadAll() {
        return new ArrayList<>(FileHandler.<T>load(fileName));
    }

    @Override
    public void saveAll(List<T> records) {
        FileHandler.save(fileName, new ArrayList<>(records));
    }
}