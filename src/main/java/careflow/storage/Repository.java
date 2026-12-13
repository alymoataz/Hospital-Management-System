package careflow.storage;

import careflow.model.Identifiable;
import careflow.util.Result;
import careflow.util.StorageException;

import java.util.*;
import java.util.function.Predicate;
import java.util.regex.Pattern;

// Keeps one kind of record (medications, prescriptions or invoices) in memory and
// Generic, so the same class works for all three: Repository<Medication>, Repository<Invoice>, ...
public class Repository<T extends Identifiable> {

    private static final Pattern DIGITS = Pattern.compile("\\d{1,9}");

    private final DataStore store;
    private final String fileName;
    private final Class<T> type;
    private final Map<String, T> records = new LinkedHashMap<>();

    public Repository(DataStore store, String fileName, Class<T> type) {
        this.store = store;
        this.fileName = fileName;
        this.type = type;
    }

    // Reads all records from the file. Called once when the application starts.
    public void load() throws StorageException {
        List<T> loaded = store.load(fileName, type);
        records.clear();
        for (T record : loaded) {
            records.put(record.getId(), record);
        }
    }

    // Writes all records to the file.
    public void save() throws StorageException {
        store.save(fileName, new ArrayList<>(records.values()));
    }

    public Optional<T> findById(String id) {
        return Optional.ofNullable(records.get(id));
    }

    public List<T> findAll() {
        return new ArrayList<>(records.values());
    }

    public List<T> findWhere(Predicate<T> condition) {
        List<T> matches = new ArrayList<>();
        for (T record : records.values()) {
            if (condition.test(record)) {
                matches.add(record);
            }
        }
        return matches;
    }

    // Adds the record, or replaces the one with the same id. Memory only: call save() after.
    public void put(T record) {
        records.put(record.getId(), record);
    }

    // Stores a changed record and saves the file in one step.
    // If saving fails, the record that was there before (or nothing) is put back, so memory
    // never keeps a change that is not in the file, and the user gets a clear message.
    // Rule: 'change' must hold a COPY of the stored record, never the stored object itself,
    // otherwise there would be no untouched original to put back.
    public Result<T> saveChange(Result<T> change) {
        if (!change.isSuccess()) {
            return change;  // the change was refused, so there is nothing to save
        }
        T record = change.getValue();
        T previous = records.put(record.getId(), record);
        try {
            save();
            return change;
        } catch (StorageException e) {
            // Undo the change in memory.
            if (previous == null) {
                records.remove(record.getId());
            } else {
                records.put(record.getId(), previous);
            }
            return Result.fail("Could not save, so nothing was changed. " + e.getMessage());
        }
    }

    // Next free id with this prefix
    // Based on the ids already stored, so it stays unique after the program restarts.
    public String nextId(String prefix) {
        int highest = 0;
        for (String id : records.keySet()) {
            String number = id.startsWith(prefix) ? id.substring(prefix.length()) : "";
            if (DIGITS.matcher(number).matches()) {
                highest = Math.max(highest, Integer.parseInt(number));
            }
        }
        return String.format("%s%04d", prefix, highest + 1);
    }
}