package careflow.storage;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

// Saves a list of records to one binary .ser file (Java serialization).
public class PharmacyBillingFileStore<T extends Serializable> implements PharmacyBillingStore<T> {

    private final Path file;

    public PharmacyBillingFileStore(Path file) {
        this.file = Objects.requireNonNull(file);
    }

    @Override
    public List<T> loadAll() throws IOException {
        if (Files.notExists(file)) {
            return new ArrayList<>();
        }
        try (ObjectInputStream in = new ObjectInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            Object data = in.readObject();
            if (!(data instanceof List<?>)) {
                throw new IOException("the file does not hold a list");
            }
            @SuppressWarnings("unchecked")
            List<T> records = (List<T>) data;
            return new ArrayList<>(records);
        } catch (IOException | ClassNotFoundException e) {
            throw new IOException(file + " could not be read (the file may be damaged).", e);
        }
    }

    @Override
    public void saveAll(List<T> records) throws IOException {
        try {
            Path folder = file.toAbsolutePath().getParent();
            if (folder != null) {
                Files.createDirectories(folder);
            }
            // Write to a temporary file first, then replace the old file,
            // so a failed save never leaves a half-written file behind.
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            try (ObjectOutputStream out = new ObjectOutputStream(new BufferedOutputStream(Files.newOutputStream(temp)))) {
                out.writeObject(new ArrayList<>(records));
            }
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IOException(file + " could not be saved.", e);
        }
    }
}