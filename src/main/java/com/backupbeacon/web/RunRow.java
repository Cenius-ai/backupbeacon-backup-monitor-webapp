package com.backupbeacon.web;

/** A single row of run history, pre-formatted for display. */
public class RunRow {

    private final long id;
    private final String statusLabel;
    private final String statusClass;
    private final String startedAtLabel;
    private final String startedAgo;
    private final String durationLabel;
    private final String sizeLabel;
    private final String message;
    private final String sourceLabel;
    private final int snapshotsCreated;

    public RunRow(long id, String statusLabel, String statusClass, String startedAtLabel, String startedAgo,
                  String durationLabel, String sizeLabel, String message, String sourceLabel,
                  int snapshotsCreated) {
        this.id = id;
        this.statusLabel = statusLabel;
        this.statusClass = statusClass;
        this.startedAtLabel = startedAtLabel;
        this.startedAgo = startedAgo;
        this.durationLabel = durationLabel;
        this.sizeLabel = sizeLabel;
        this.message = message;
        this.sourceLabel = sourceLabel;
        this.snapshotsCreated = snapshotsCreated;
    }

    public long getId() {
        return id;
    }

    public String getStatusLabel() {
        return statusLabel;
    }

    public String getStatusClass() {
        return statusClass;
    }

    public String getStartedAtLabel() {
        return startedAtLabel;
    }

    public String getStartedAgo() {
        return startedAgo;
    }

    public String getDurationLabel() {
        return durationLabel;
    }

    public String getSizeLabel() {
        return sizeLabel;
    }

    public String getMessage() {
        return message;
    }

    public String getSourceLabel() {
        return sourceLabel;
    }

    public int getSnapshotsCreated() {
        return snapshotsCreated;
    }

    public boolean isHasMessage() {
        return message != null && !message.isBlank();
    }
}
