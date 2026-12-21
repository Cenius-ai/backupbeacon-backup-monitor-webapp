package com.backupbeacon.web;

import java.util.ArrayList;
import java.util.List;

/** Everything the health dashboard renders, computed once per request. */
public class DashboardView {

    private int totalJobs;
    private int healthyJobs;
    private int staleJobs;
    private int failingJobs;
    private int totalRuns;
    private String totalSizeLabel;
    private String totalSnapshotsLabel;
    private String generatedAtLabel;
    private String attentionSummary;
    private String largestBackupLabel;
    private String lastActivityAgo;
    private List<JobHealth> jobs = new ArrayList<>();
    private List<ActivityRow> activity = new ArrayList<>();

    public boolean isEmpty() {
        return totalJobs == 0;
    }

    public int getTotalJobs() {
        return totalJobs;
    }

    public void setTotalJobs(int totalJobs) {
        this.totalJobs = totalJobs;
    }

    public int getHealthyJobs() {
        return healthyJobs;
    }

    public void setHealthyJobs(int healthyJobs) {
        this.healthyJobs = healthyJobs;
    }

    public int getStaleJobs() {
        return staleJobs;
    }

    public void setStaleJobs(int staleJobs) {
        this.staleJobs = staleJobs;
    }

    public int getFailingJobs() {
        return failingJobs;
    }

    public void setFailingJobs(int failingJobs) {
        this.failingJobs = failingJobs;
    }

    public int getTotalRuns() {
        return totalRuns;
    }

    public void setTotalRuns(int totalRuns) {
        this.totalRuns = totalRuns;
    }

    public String getTotalSizeLabel() {
        return totalSizeLabel;
    }

    public void setTotalSizeLabel(String totalSizeLabel) {
        this.totalSizeLabel = totalSizeLabel;
    }

    public String getTotalSnapshotsLabel() {
        return totalSnapshotsLabel;
    }

    public void setTotalSnapshotsLabel(String totalSnapshotsLabel) {
        this.totalSnapshotsLabel = totalSnapshotsLabel;
    }

    public String getGeneratedAtLabel() {
        return generatedAtLabel;
    }

    public void setGeneratedAtLabel(String generatedAtLabel) {
        this.generatedAtLabel = generatedAtLabel;
    }

    public String getAttentionSummary() {
        return attentionSummary;
    }

    public void setAttentionSummary(String attentionSummary) {
        this.attentionSummary = attentionSummary;
    }

    public String getLargestBackupLabel() {
        return largestBackupLabel;
    }

    public void setLargestBackupLabel(String largestBackupLabel) {
        this.largestBackupLabel = largestBackupLabel;
    }

    public String getLastActivityAgo() {
        return lastActivityAgo;
    }

    public void setLastActivityAgo(String lastActivityAgo) {
        this.lastActivityAgo = lastActivityAgo;
    }

    public List<JobHealth> getJobs() {
        return jobs;
    }

    public void setJobs(List<JobHealth> jobs) {
        this.jobs = jobs;
    }

    public List<ActivityRow> getActivity() {
        return activity;
    }

    public void setActivity(List<ActivityRow> activity) {
        this.activity = activity;
    }
}
