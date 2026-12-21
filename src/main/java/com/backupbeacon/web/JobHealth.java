package com.backupbeacon.web;


/** One job's computed health, ready to render — no lazy JPA collections, no formatting in templates. */
public class JobHealth {

    private long id;
    private String name;
    private String slug;
    private String repository;
    private String notes;
    private int staleAfterHours;
    private int snapshotCount;
    private int keepLast;
    private int keepDaily;
    private int keepWeekly;
    private int keepMonthly;
    private int runCount;

    private boolean stale;
    private boolean failing;
    private boolean overRetention;

    private String lastStatusLabel;
    private String lastStatusClass;
    private String lastRunAgo;
    private String lastRunAtLabel;
    private String lastSuccessAgo;
    private String lastSuccessAtLabel;
    private String healthLabel;
    private String healthClass;
    private String staleThresholdLabel;
    private String storageLabel;
    private String snapshotLabel;
    private int stalePercent;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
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

    public int getStaleAfterHours() {
        return staleAfterHours;
    }

    public void setStaleAfterHours(int staleAfterHours) {
        this.staleAfterHours = staleAfterHours;
    }

    public int getSnapshotCount() {
        return snapshotCount;
    }

    public void setSnapshotCount(int snapshotCount) {
        this.snapshotCount = snapshotCount;
    }

    public int getKeepLast() {
        return keepLast;
    }

    public void setKeepLast(int keepLast) {
        this.keepLast = keepLast;
    }

    public int getKeepDaily() {
        return keepDaily;
    }

    public void setKeepDaily(int keepDaily) {
        this.keepDaily = keepDaily;
    }

    public int getKeepWeekly() {
        return keepWeekly;
    }

    public void setKeepWeekly(int keepWeekly) {
        this.keepWeekly = keepWeekly;
    }

    public int getKeepMonthly() {
        return keepMonthly;
    }

    public void setKeepMonthly(int keepMonthly) {
        this.keepMonthly = keepMonthly;
    }

    public int getRunCount() {
        return runCount;
    }

    public void setRunCount(int runCount) {
        this.runCount = runCount;
    }

    public boolean isStale() {
        return stale;
    }

    public void setStale(boolean stale) {
        this.stale = stale;
    }

    public boolean isFailing() {
        return failing;
    }

    public void setFailing(boolean failing) {
        this.failing = failing;
    }

    public boolean isOverRetention() {
        return overRetention;
    }

    public void setOverRetention(boolean overRetention) {
        this.overRetention = overRetention;
    }

    public String getLastStatusLabel() {
        return lastStatusLabel;
    }

    public void setLastStatusLabel(String lastStatusLabel) {
        this.lastStatusLabel = lastStatusLabel;
    }

    public String getLastStatusClass() {
        return lastStatusClass;
    }

    public void setLastStatusClass(String lastStatusClass) {
        this.lastStatusClass = lastStatusClass;
    }

    public String getLastRunAgo() {
        return lastRunAgo;
    }

    public void setLastRunAgo(String lastRunAgo) {
        this.lastRunAgo = lastRunAgo;
    }

    public String getLastRunAtLabel() {
        return lastRunAtLabel;
    }

    public void setLastRunAtLabel(String lastRunAtLabel) {
        this.lastRunAtLabel = lastRunAtLabel;
    }

    public String getLastSuccessAgo() {
        return lastSuccessAgo;
    }

    public void setLastSuccessAgo(String lastSuccessAgo) {
        this.lastSuccessAgo = lastSuccessAgo;
    }

    public String getLastSuccessAtLabel() {
        return lastSuccessAtLabel;
    }

    public void setLastSuccessAtLabel(String lastSuccessAtLabel) {
        this.lastSuccessAtLabel = lastSuccessAtLabel;
    }

    public String getHealthLabel() {
        return healthLabel;
    }

    public void setHealthLabel(String healthLabel) {
        this.healthLabel = healthLabel;
    }

    public String getHealthClass() {
        return healthClass;
    }

    public void setHealthClass(String healthClass) {
        this.healthClass = healthClass;
    }

    public String getStaleThresholdLabel() {
        return staleThresholdLabel;
    }

    public void setStaleThresholdLabel(String staleThresholdLabel) {
        this.staleThresholdLabel = staleThresholdLabel;
    }

    public String getStorageLabel() {
        return storageLabel;
    }

    public void setStorageLabel(String storageLabel) {
        this.storageLabel = storageLabel;
    }

    public String getSnapshotLabel() {
        return snapshotLabel;
    }

    public void setSnapshotLabel(String snapshotLabel) {
        this.snapshotLabel = snapshotLabel;
    }

    public int getStalePercent() {
        return stalePercent;
    }

    public void setStalePercent(int stalePercent) {
        this.stalePercent = stalePercent;
    }

    /** Convenience for templates that need the job's own card class. */
    public String getCardClass() {
        if (failing) {
            return "is-failing";
        }
        return stale ? "is-stale" : "";
    }

}
