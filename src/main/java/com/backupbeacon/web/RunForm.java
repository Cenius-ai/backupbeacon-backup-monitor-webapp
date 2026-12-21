package com.backupbeacon.web;

/** Raw values of the "record a run" form, preserved verbatim when validation fails. */
public class RunForm {

    private String status = "";
    private String startedAt = "";
    private String durationSeconds = "";
    private String sizeMb = "";
    private String message = "";

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(String startedAt) {
        this.startedAt = startedAt;
    }

    public String getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(String durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public String getSizeMb() {
        return sizeMb;
    }

    public void setSizeMb(String sizeMb) {
        this.sizeMb = sizeMb;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
