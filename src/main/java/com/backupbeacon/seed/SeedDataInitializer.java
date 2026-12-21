package com.backupbeacon.seed;

import io.micronaut.runtime.event.ApplicationStartupEvent;
import io.micronaut.runtime.event.annotation.EventListener;
import jakarta.inject.Singleton;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Runs the demo seed on the normal boot path, so a fresh checkout (or a warm container that skipped
 * the installer) still comes up with data to look at.
 */
@Singleton
public class SeedDataInitializer {

    private static final Logger LOG = LoggerFactory.getLogger(SeedDataInitializer.class);

    private final SeedData seedData;

    public SeedDataInitializer(SeedData seedData) {
        this.seedData = seedData;
    }

    @EventListener
    public void onStartup(ApplicationStartupEvent event) {
        LOG.info("Checking demo data on startup");
        seedData.seedIfEmpty();
    }
}
