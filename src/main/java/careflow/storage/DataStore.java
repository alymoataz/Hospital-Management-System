package careflow.storage;

import careflow.util.StorageException;

import java.util.List;


public interface DataStore {

    // Returns the saved records, or an empty list if the file does not exist yet.
    <T> List<T> load(String fileName, Class<T> type) throws StorageException;

    // Replaces the content of the file with these records.
    <T> void save(String fileName, List<T> records) throws StorageException;
}