package com.backupbeacon.web;

import java.util.ArrayList;
import java.util.List;

/** Everything the job detail page renders. */
public class JobDetailView {

    private long id;
    private String name;
    private String slug;
    private String repository;
    private String notes;
    private int staleAfterHours;
    private String staleThresholdLabel;
    private int keepLast;
    private int keepDaily;
    private int keepWeekly;
    private int keepMonthly;
    private int snapshotCount;
    private String snapshotLabel;
    private boolean overRetention;
    private String overRetentionMessage;

    private boolean stale;
    private boolean failing;
    private String healthLabel;
    private String healthClass;
    private String lastStatusLabel;
    private String lastStatusClass;
    private String lastRunAgo;
    private String lastRunAtLabel;
    private String lastSuccessAgo;
    private String lastSuccessAtLabel;
    private String lastSizeLabel;
    private String lastDurationLabel;
    private int runCount;

    private String tokenCreatedLabel;
    private boolean hasToken;
    private String pendingToken;
    private String ingestUrl;
    private String curlExample;

    private String createdAtLabel;
    private String updatedAtLabel;
    private List<RunRow> runs = new ArrayList<>();

    public boolean isHasRuns() {
        return !runs.isEmpty();
    }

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

    public String getStaleThresholdLabel() {
        return staleThresholdLabel;
    }

    public void setStaleThresholdLabel(String staleThresholdLabel) {
        this.staleThresholdLabel = staleThresholdLabel;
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

    public int getSnapshotCount() {
        return snapshotCount;
    }

    public void setSnapshotCount(int snapshotCount) {
        this.snapshotCount = snapshotCount;
    }

    public String getSnapshotLabel() {
        return snapshotLabel;
    }

    public void setSnapshotLabel(String snapshotLabel) {
        this.snapshotLabel = snapshotLabel;
    }

    public boolean isOverRetention() {
        return overRetention;
    }

    public void setOverRetention(boolean overRetention) {
        this.overRetention = overRetention;
    }

    public String getOverRetentionMessage() {
        return overRetentionMessage;
    }

    public void setOverRetentionMessage(String overRetentionMessage) {
        this.overRetentionMessage = overRetentionMessage;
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

    public String getLastSizeLabel() {
        return lastSizeLabel;
    }

    public void setLastSizeLabel(String lastSizeLabel) {
        this.lastSizeLabel = lastSizeLabel;
    }

    public String getLastDurationLabel() {
        return lastDurationLabel;
    }

    public void setLastDurationLabel(String lastDurationLabel) {
        this.lastDurationLabel = lastDurationLabel;
    }

    public int getRunCount() {
        return runCount;
    }

    public void setRunCount(int runCount) {
        this.runCount = runCount;
    }

    public String getTokenCreatedLabel() {
        return tokenCreatedLabel;
    }

    public void setTokenCreatedLabel(String tokenCreatedLabel) {
        this.tokenCreatedLabel = tokenCreatedLabel;
    }

    public boolean isHasToken() {
        return hasToken;
    }

    public void setHasToken(boolean hasToken) {
        this.hasToken = hasToken;
    }

    public String getPendingToken() {
        return pendingToken;
    }

    public void setPendingToken(String pendingToken) {
        this.pendingToken = pendingToken;
    }

    public String getIngestUrl() {
        return ingestUrl;
    }

    public void setIngestUrl(String ingestUrl) {
        this.ingestUrl = ingestUrl;
    }

    public String getCurlExample() {
        return curlExample;
    }

    public void setCurlExample(String curlExample) {
        this.curlExample = curlExample;
    }

    public String getCreatedAtLabel() {
        return createdAtLabel;
    }

    public void setCreatedAtLabel(String createdAtLabel) {
        this.createdAtLabel = createdAtLabel;
    }

    public String getUpdatedAtLabel() {
        return updatedAtLabel;
    }

    public void setUpdatedAtLabel(String updatedAtLabel) {
        this.updatedAtLabel = updatedAtLabel;
    }

    public List<RunRow> getRuns() {
        return runs;
    }

    public void setRuns(List<RunRow> runs) {
        this.runs = runs;
    }
}
