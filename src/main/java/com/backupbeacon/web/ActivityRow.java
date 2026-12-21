package com.backupbeacon.web;

/** One entry in the dashboard's recent-activity list. */
public class ActivityRow {

    private final long jobId;
    private final String jobName;
    private final String statusLabel;
    private final String statusClass;
    private final String startedAgo;
    private final String startedAtLabel;
    private final String durationLabel;
    private final String sizeLabel;
    private final String message;

    public ActivityRow(long jobId, String jobName, String statusLabel, String statusClass, String startedAgo,
                       String startedAtLabel, String durationLabel, String sizeLabel, String message) {
        this.jobId = jobId;
        this.jobName = jobName;
        this.statusLabel = statusLabel;
        this.statusClass = statusClass;
        this.startedAgo = startedAgo;
        this.startedAtLabel = startedAtLabel;
        this.durationLabel = durationLabel;
        this.sizeLabel = sizeLabel;
        this.message = message;
    }

    public long getJobId() {
        return jobId;
    }

    public String getJobName() {
        return jobName;
    }

    public String getStatusLabel() {
        return statusLabel;
    }

    public String getStatusClass() {
        return statusClass;
    }

    public String getStartedAgo() {
        return startedAgo;
    }

    public String getStartedAtLabel() {
        return startedAtLabel;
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

    public boolean isHasMessage() {
        return message != null && !message.isBlank();
    }
}
