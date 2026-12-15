package careflow.storage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

// A store that keeps records in memory, for the tests.
// It can be told to fail, to test that a failed save undoes the change.
public class PharmacyBillingMemoryStore<T> implements PharmacyBillingStore<T> {

    private List<T> saved = new ArrayList<>();
    private boolean failSaves;
    private boolean failLoad;
    private int saveCount;

    @Override
    public List<T> loadAll() throws IOException {
        if (failLoad) {
            throw new IOException("test file is damaged");
        }
        return new ArrayList<>(saved);
    }

    @Override
    public void saveAll(List<T> records) throws IOException {
        if (failSaves) {
            throw new IOException("test disk is full");
        }
        saved = new ArrayList<>(records);
        saveCount++;
    }

    public List<T> getSaved() {
        return saved;
    }

    public int getSaveCount() {
        return saveCount;
    }

    public void setFailSaves(boolean failSaves) {
        this.failSaves = failSaves;
    }

    public void setFailLoad(boolean failLoad) {
        this.failLoad = failLoad;
    }
}