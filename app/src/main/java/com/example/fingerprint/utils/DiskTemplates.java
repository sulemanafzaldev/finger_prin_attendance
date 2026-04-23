package com.example.fingerprint.utils;

import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;

public class DiskTemplates {

    private static final String TAG = "DiskTemplates";

    public static final int TEMPLATE_LENGTH = 1024;
    public static final int MAX_FINGER_COUNT = 10000;

    private final int COUNT = MAX_FINGER_COUNT;
    private final byte[] templates = new byte[TEMPLATE_LENGTH * COUNT];
    private String dirPath;
    private final ArrayList<String> nameList = new ArrayList<>();


    synchronized int refreshTemplatesFromFile(String filePath) {
        this.dirPath = filePath;
        File file = new File(filePath);
        File[] files = file.listFiles();
        if (files == null) {
            return 0;
        }
        nameList.clear();
        Arrays.fill(templates, (byte) 0);
        int total = Math.min(MAX_FINGER_COUNT,files.length);
        for (int i = 0; i < total; i++) {
            nameList.add(files[i].getName());
            byte[] data = readFile(files[i]);
            System.arraycopy(data, 0, templates, i * TEMPLATE_LENGTH, data.length);
        }
        return total;

    }

    synchronized byte[] getAll() {
        return templates;
    }

    synchronized int count() {
        return nameList.size();
    }


    synchronized boolean put(String name, byte[] data) {
        int size = nameList.size();
        boolean contains = nameList.contains(name);
        if (contains) {
            return false;
        }
        nameList.add(name);
        System.arraycopy(data, 0, templates, size * TEMPLATE_LENGTH, data.length);
        writeFile(name, data);
        return true;
    }

    /**
     *
     * @return true success , false - not found
     */
    synchronized boolean delete(String name) {
        int index = nameList.indexOf(name);
        if (index == -1) {
            return false;
        }
        nameList.remove(index);
        int copyCount = nameList.size() - index;
        if (copyCount > 0) {
            System.arraycopy(templates, (index + 1) * TEMPLATE_LENGTH, templates, (index) * TEMPLATE_LENGTH, copyCount * TEMPLATE_LENGTH);
            //Fill the last one with 0
            Arrays.fill(templates, (nameList.size()) * TEMPLATE_LENGTH, (nameList.size() + 1) * TEMPLATE_LENGTH, (byte) 0);
        } else {
            //Deleted the last one
            Arrays.fill(templates, (index) * TEMPLATE_LENGTH, (index + 1) * TEMPLATE_LENGTH, (byte) 0);
        }
        deleteFile(name);
        return true;
    }

    synchronized byte[] get(String name) {
        int index = nameList.indexOf(name);

        if (index == -1) {
            return null;
        }
        byte[] data = new byte[TEMPLATE_LENGTH];
        System.arraycopy(templates, index * TEMPLATE_LENGTH, data, 0, TEMPLATE_LENGTH);
        return data;
    }

    synchronized String getId(int index) {
        return nameList.get(index);
    }


    synchronized String getIds() {
        String s = Arrays.toString(nameList.toArray());
        return s;
    }

    synchronized void clear() {
        Arrays.fill(templates, (byte) 0);
        nameList.clear();
        File[] files = new File(dirPath).listFiles();
        if (files != null && files.length != 0) {
            Log.w(TAG, "clear: WARNING . not null");
            for (File fi : files) {
                fi.delete();
            }
        }
    }

    private byte[] readFile(File file) {
        byte[] bytes = new byte[1024];
        try (FileInputStream fis = new FileInputStream(file)) {
            int read = fis.read(bytes);
        } catch (IOException e) {
            e.printStackTrace();
        }
        return bytes;
    }

    private void writeFile(String name, byte[] bytes) {
        File path = new File(dirPath, name);
        try (FileOutputStream fos = new FileOutputStream(path)) {
            fos.write(bytes);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void deleteFile(String name) {
        File file = new File(dirPath, name);
        file.delete();
    }

}
