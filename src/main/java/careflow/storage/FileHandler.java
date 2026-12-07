package careflow.storage;

import careflow.model.Identifiable;
import careflow.util.StorageException;

import java.io.*;
import java.util.ArrayList;

public class FileHandler {

    public static <T extends Serializable> void save(String fileName, ArrayList<T> list) {
        File file = new File(fileName + ".ser");
        File temp = new File("temp_" + fileName + ".ser");

        // 1. write the new data into the temp file, the real file is not touched yet
        try {
            FileOutputStream fileOut = new FileOutputStream(temp);
            ObjectOutputStream objectOut = new ObjectOutputStream(fileOut);
            objectOut.writeObject(list);
            objectOut.close();
            fileOut.close();
        } catch (IOException e) {
            temp.delete();
            throw new StorageException("Could not save " + fileName, e);
        }

        // 2. the new data is complete, so replace the old file with it
        if (file.exists() && !file.delete()) {
            temp.delete();
            throw new StorageException("Could not save " + fileName, null);
        }
        if (!temp.renameTo(file)) {
            throw new StorageException("Could not save " + fileName, null);
        }
    }

    @SuppressWarnings("unchecked")
    public static <T extends Serializable> ArrayList<T> load(String fileName) {
        File file = new File(fileName + ".ser");
        if (!file.exists()) {
            return new ArrayList<T>();          // first run: nothing saved yet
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