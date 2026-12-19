package com.airtribe.meditrack.util;

import java.nio.file.Path;

/** Lazy, thread-safe Singleton for runtime application configuration. */
public final class AppConfig {
    private final Path dataDirectory;

    private AppConfig() {
        String configured = System.getProperty("meditrack.dataDir", "data");
        this.dataDirectory = Path.of(configured).toAbsolutePath().normalize();
    }

    /** Initialization-on-demand holder idiom: lazy and thread-safe without synchronization. */
    private static final class Holder {
        private static final AppConfig INSTANCE = new AppConfig();
    }

    public static AppConfig getInstance() { return Holder.INSTANCE; }
    public Path getDataDirectory() { return dataDirectory; }
    public Path resolveDataFile(String fileName) { return dataDirectory.resolve(fileName); }
}
