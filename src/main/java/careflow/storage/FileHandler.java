package careflow.storage;

import careflow.model.Identifiable;
import careflow.util.StorageException;

import java.io.*;
import java.util.ArrayList;

public class FileHandler {

    public static <T extends Serializable> void save(String fileName, ArrayList<T> list) {
        File file = new File(fileName + ".ser");
        File backup = new File("backup_" + fileName + ".ser");

        // save the old file to the backup before saving
        if (file.exists()) {
            backup.delete();
            file.renameTo(backup);
        }

        try {
            FileOutputStream fileOut = new FileOutputStream(file);
            ObjectOutputStream objectOut = new ObjectOutputStream(fileOut);
            objectOut.writeObject(list);
            objectOut.close();
            fileOut.close();
            backup.delete();
        } catch (IOException e) {
            file.delete();
            backup.renameTo(file);
            throw new StorageException("Could not save " + fileName, e);
        }
    }

    @SuppressWarnings("unchecked")
    public static <T extends Serializable> ArrayList<T> load(String fileName) {
        File file = new File(fileName + ".ser");
        if (!file.exists()) {
            return new ArrayList<T>();
        }
        try {
            FileInputStream fileIn = new FileInputStream(file);
            ObjectInputStream objectIn = new ObjectInputStream(fileIn);
            ArrayList<T> list = (ArrayList<T>) objectIn.readObject();
            objectIn.close();
            fileIn.close();
            return list;
        } catch (IOException e) {
            throw new StorageException("Could not read " + fileName, e);
        } catch (ClassNotFoundException e) {
            throw new StorageException("Could not read " + fileName, e);
        }
    }

    public static <T extends Identifiable> String nextId(String prefix, ArrayList<T> list) {
        int max = 0;
        for (T item : list) {
            String id = item.getId();
            int dash = id.lastIndexOf("-");
            String numberPart = id.substring(dash + 1);
            int n = Integer.parseInt(numberPart);
            if (n > max) {
                max = n;
            }
        }
        return prefix + "-" + (max + 1);
    }
}