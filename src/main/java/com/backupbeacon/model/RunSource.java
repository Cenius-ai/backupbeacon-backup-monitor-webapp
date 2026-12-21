package com.backupbeacon.model;

/** How a run record reached Backupbeacon. */
public enum RunSource {

    MANUAL("Recorded in the UI"),
    API("Ingest API"),
    SEED("Demo data");

    private final String label;

    RunSource(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
