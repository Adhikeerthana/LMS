package com.library.util;

import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Very small generic helper to read/write pipe-delimited text files.
 * This stands in for a database layer — swap this class out for a
 * JDBC/MySQL DAO if you want real persistence (see README "Extending
 * with JDBC + MySQL").
 */
public class FileStorage {

    public static <T> List<T> load(String path, Function<String, T> parser) {
        List<T> result = new ArrayList<>();
        Path p = Paths.get(path);
        if (!Files.exists(p)) return result;

        try (BufferedReader reader = Files.newBufferedReader(p)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                result.add(parser.apply(line));
            }
        } catch (IOException e) {
            System.err.println("Warning: could not read " + path + " (" + e.getMessage() + ")");
        }
        return result;
    }

    public static <T> void save(String path, List<T> items, Function<T, String> serializer) {
        try {
            Path p = Paths.get(path);
            if (p.getParent() != null) Files.createDirectories(p.getParent());
            try (BufferedWriter writer = Files.newBufferedWriter(p)) {
                for (T item : items) {
                    writer.write(serializer.apply(item));
                    writer.newLine();
                }
            }
        } catch (IOException e) {
            System.err.println("Warning: could not write " + path + " (" + e.getMessage() + ")");
        }
    }
}
