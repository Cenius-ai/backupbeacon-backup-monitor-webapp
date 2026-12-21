package com.backupbeacon.model;

/** Result of a single backup run. */
public enum RunStatus {

    SUCCESS("Success", "badge-ok"),
    FAILED("Failed", "badge-fail");

    private final String label;
    private final String cssClass;

    RunStatus(String label, String cssClass) {
        this.label = label;
        this.cssClass = cssClass;
    }

    public String getLabel() {
        return label;
    }

    public String getCssClass() {
        return cssClass;
    }
}
