package com.backupbeacon;

import io.micronaut.runtime.Micronaut;

import java.io.File;

/**
 * Entry point for the Backupbeacon backup monitor.
 *
 * <p>The H2 database lives in ./data next to the running application. H2 refuses to open a file
 * database inside a directory that does not exist yet, so the directory is created before the
 * Micronaut context (and therefore the datasource) starts.
 *
 * <p>Demo data is loaded by {@code SeedDataInitializer} during startup, and only when the job table
 * is empty — so first boot is populated and every later boot is a no-op.
 */
public class Application {

    public static void main(String[] args) {
        ensureDataDirectory();
        Micronaut.run(Application.class, args);
    }

    private static void ensureDataDirectory() {
        File dataDirectory = new File(System.getProperty("backupbeacon.dataDir", "data"));
        if (!dataDirectory.exists() && !dataDirectory.mkdirs()) {
            System.err.println("Could not create the data directory at " + dataDirectory.getAbsolutePath());
        }
    }
}
