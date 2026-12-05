package careflow.storage;

import careflow.model.Identifiable;
import careflow.util.StorageException;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public class Repository<T extends Identifiable & Serializable> {
    private final String filePath;
    private List<T> items = new ArrayList<>();

    public Repository(String name) {
        this.filePath = "data/" + name + ".ser";
        load();
    }

    public void save(T item) {
        if (item == null || !isValidId(item.getId()))
            throw new IllegalArgumentException("Item and its ID are required.");

        List<T> backup = new ArrayList<>(items);
        boolean replaced = false;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getId().equals(item.getId())) {
                items.set(i, item);
                replaced = true;
                break;
            }
        }
        if (!replaced) items.add(item);
        persist(backup);
    }

    public boolean delete(String id) {
        if (!isValidId(id)) return false;
        List<T> backup = new ArrayList<>(items);
        boolean removed = items.removeIf(item -> item.getId().equals(id));
        if (removed) persist(backup);
        return removed;
    }

    public Optional<T> findById(String id) {
        if (!isValidId(id)) return Optional.empty();
        for (T item : items) {
            if (item.getId().equals(id)) return Optional.of(item);
        }
        return Optional.empty();
    }

    public List<T> findAll() {
        return new ArrayList<>(items);
    }

    private boolean isValidId(String id) {
        return id != null && !id.isBlank();
    }

    // write the file; if that fails, restore the list so memory and file agree
    private void persist(List<T> backup) {
        try {
            File temp = new File(filePath + ".tmp");
            new File("data").mkdirs();
            try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(temp))) {
                out.writeObject(new ArrayList<>(items));
            }
            Files.move(temp.toPath(), Paths.get(filePath), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            items = backup;
            throw new StorageException("Could not save " + filePath, e);
        }
    }

    @SuppressWarnings("unchecked")
    private void load() {
        File file = new File(filePath);
        if (!file.exists()) return;                 // first run: start empty
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(file))) {
            items = (List<T>) in.readObject();
        } catch (IOException | ClassNotFoundException e) {
            throw new StorageException("Could not read " + filePath, e);
        }
    }
}