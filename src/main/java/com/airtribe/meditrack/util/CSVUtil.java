package com.airtribe.meditrack.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Small CSV helper for this learning project. Fields containing commas are sanitized by module mappers. */
public final class CSVUtil {
    private CSVUtil() { }

    public static List<String> readLines(Path path) throws IOException {
        if (!Files.exists(path)) return List.of();
        try (var reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            List<String> lines = new ArrayList<>();
            String line;
            while ((line = reader.readLine()) != null) lines.add(line);
            return lines;
        }
    }

    public static void writeLines(Path path, List<String> lines) throws IOException {
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) Files.createDirectories(parent);
        try (var writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            for (String line : lines) {
                writer.write(line == null ? "" : line);
                writer.newLine();
            }
        }
    }

    /** String.split with a negative limit preserves trailing empty columns. */
    public static String[] splitRow(String line) { return line.split(",", -1); }

    public static String safeField(String value) {
        return value == null ? "" : value.replace(',', ';').replace('\n', ' ').replace('\r', ' ');
    }
}
