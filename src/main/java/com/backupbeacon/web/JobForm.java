package com.backupbeacon.web;

/** Raw values of the create/edit job form, preserved verbatim when validation fails. */
public class JobForm {

    private String name = "";
    private String repository = "";
    private String notes = "";
    private String staleAfterHours = "26";
    private String keepLast = "7";
    private String keepDaily = "14";
    private String keepWeekly = "8";
    private String keepMonthly = "12";
    private String snapshotCount = "0";

    public static JobForm defaults() {
        return new JobForm();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRepository() {
        return repository;
    }

    public void setRepository(String repository) {
        this.repository = repository;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getStaleAfterHours() {
        return staleAfterHours;
    }

    public void setStaleAfterHours(String staleAfterHours) {
        this.staleAfterHours = staleAfterHours;
    }

    public String getKeepLast() {
        return keepLast;
    }

    public void setKeepLast(String keepLast) {
        this.keepLast = keepLast;
    }

    public String getKeepDaily() {
        return keepDaily;
    }

    public void setKeepDaily(String keepDaily) {
        this.keepDaily = keepDaily;
    }

    public String getKeepWeekly() {
        return keepWeekly;
    }

    public void setKeepWeekly(String keepWeekly) {
        this.keepWeekly = keepWeekly;
    }

    public String getKeepMonthly() {
        return keepMonthly;
    }

    public void setKeepMonthly(String keepMonthly) {
        this.keepMonthly = keepMonthly;
    }

    public String getSnapshotCount() {
        return snapshotCount;
    }

    public void setSnapshotCount(String snapshotCount) {
        this.snapshotCount = snapshotCount;
    }
}
