package com.backupbeacon.service;

import com.backupbeacon.model.BackupJob;
import com.backupbeacon.model.BackupRun;
import com.backupbeacon.model.RunStatus;
import com.backupbeacon.repository.BackupRunRepository;
import com.backupbeacon.web.ActivityRow;
import com.backupbeacon.web.DashboardView;
import com.backupbeacon.web.JobHealth;
import jakarta.inject.Singleton;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Turns stored jobs and runs into the health picture shown on the dashboard.
 *
 * <p>Staleness is a pure function of stored data — the newest successful run compared with the job's
 * stale-after threshold — so a card can never disagree with the history behind it.
 */
@Singleton
public class HealthService {

    private static final int ACTIVITY_LIMIT = 10;

    private final BackupRunRepository runRepository;

    public HealthService(BackupRunRepository runRepository) {
        this.runRepository = runRepository;
    }

    public JobHealth healthOf(BackupJob job, Instant now) {
        List<BackupRun> runs = job.getId() == null
                ? List.of()
                : runRepository.findByJobIdOrderByStartedAtDesc(job.getId());
        return healthOf(job, runs, now);
    }

    public JobHealth healthOf(BackupJob job, List<BackupRun> runs, Instant now) {
        BackupRun lastRun = runs.isEmpty() ? null : runs.get(0);
        BackupRun lastSuccess = runs.stream()
                .filter(run -> run.getStatus() == RunStatus.SUCCESS)
                .findFirst()
                .orElse(null);

        boolean stale = lastSuccess == null
                || lastSuccess.getStartedAt().plus(Duration.ofHours(job.getStaleAfterHours())).isBefore(now);
        boolean failing = lastRun != null && lastRun.getStatus() == RunStatus.FAILED;

        JobHealth health = new JobHealth();
        health.setId(job.getId() == null ? 0 : job.getId());
        health.setName(job.getName());
        health.setSlug(job.getSlug());
        health.setRepository(job.getRepository());
        health.setNotes(job.getNotes());
        health.setStaleAfterHours(job.getStaleAfterHours());
        health.setSnapshotCount(job.getSnapshotCount());
        health.setKeepLast(job.getKeepLast());
        health.setKeepDaily(job.getKeepDaily());
        health.setKeepWeekly(job.getKeepWeekly());
        health.setKeepMonthly(job.getKeepMonthly());
        health.setRunCount(runs.size());
        health.setStale(stale);
        health.setFailing(failing);
        health.setOverRetention(job.getKeepLast() > 0 && job.getSnapshotCount() > job.getKeepLast());
        health.setStaleThresholdLabel(Formats.hours(job.getStaleAfterHours()));
        health.setSnapshotLabel(job.getSnapshotCount() + (job.getSnapshotCount() == 1 ? " snapshot" : " snapshots"));
        health.setStorageLabel(Formats.bytes(runs.stream().mapToLong(BackupRun::getSizeBytes).max().orElse(0)));

        if (lastRun == null) {
            health.setLastStatusLabel("No runs");
            health.setLastStatusClass("badge-idle");
            health.setLastRunAgo("never");
            health.setLastRunAtLabel("—");
        } else {
            health.setLastStatusLabel(lastRun.getStatus().getLabel());
            health.setLastStatusClass(lastRun.getStatus().getCssClass());
            health.setLastRunAgo(Formats.ago(lastRun.getStartedAt(), now));
            health.setLastRunAtLabel(Formats.timestamp(lastRun.getStartedAt()));
        }

        if (lastSuccess == null) {
            health.setLastSuccessAgo("never");
            health.setLastSuccessAtLabel("—");
        } else {
            health.setLastSuccessAgo(Formats.age(lastSuccess.getStartedAt(), now));
            health.setLastSuccessAtLabel(Formats.timestamp(lastSuccess.getStartedAt()));
        }

        if (failing) {
            health.setHealthLabel("Failing");
            health.setHealthClass("chip-fail");
        } else if (stale) {
            health.setHealthLabel("Stale");
            health.setHealthClass("chip-warn");
        } else {
            health.setHealthLabel("Healthy");
            health.setHealthClass("chip-ok");
        }

        long thresholdSeconds = Math.max(1, job.getStaleAfterHours() * 3600L);
        long ageSeconds = lastSuccess == null
                ? thresholdSeconds
                : Duration.between(lastSuccess.getStartedAt(), now).getSeconds();
        int percent = (int) Math.min(100, Math.max(0, Math.round(ageSeconds * 100d / thresholdSeconds)));
        health.setStalePercent(percent);
        return health;
    }

    public DashboardView dashboard(List<BackupJob> jobs, Instant now) {
        DashboardView view = new DashboardView();
        List<JobHealth> cards = new ArrayList<>();
        List<ActivityEntry> entries = new ArrayList<>();
        long latestSnapshotBytes = 0;
        int totalSnapshots = 0;
        int totalRuns = 0;
        Instant newestRun = null;
        String largestBackupName = "—";
        long largestBytes = 0;

        for (BackupJob job : jobs) {
            List<BackupRun> runs = job.getId() == null
                    ? List.of()
                    : runRepository.findByJobIdOrderByStartedAtDesc(job.getId());
            cards.add(healthOf(job, runs, now));
            totalSnapshots += job.getSnapshotCount();
            totalRuns += runs.size();
            if (!runs.isEmpty()) {
                latestSnapshotBytes += runs.get(0).getSizeBytes();
            }

            for (BackupRun run : runs) {
                if (run.getSizeBytes() > largestBytes) {
                    largestBytes = run.getSizeBytes();
                    largestBackupName = job.getName();
                }
                if (newestRun == null || run.getStartedAt().isAfter(newestRun)) {
                    newestRun = run.getStartedAt();
                }
                entries.add(new ActivityEntry(run.getStartedAt(), new ActivityRow(
                        job.getId() == null ? 0 : job.getId(),
                        job.getName(),
                        run.getStatus().getLabel(),
                        run.getStatus().getCssClass(),
                        Formats.ago(run.getStartedAt(), now),
                        Formats.timestamp(run.getStartedAt()),
                        Formats.duration(run.getDurationSeconds()),
                        Formats.bytes(run.getSizeBytes()),
                        run.getMessage())));
            }
        }

        entries.sort(Comparator.comparing(ActivityEntry::startedAt).reversed());
        List<ActivityRow> activity = new ArrayList<>();
        for (ActivityEntry entry : entries) {
            if (activity.size() >= ACTIVITY_LIMIT) {
                break;
            }
            activity.add(entry.row());
        }

        int healthy = 0;
        int stale = 0;
        int failing = 0;
        for (JobHealth card : cards) {
            if (card.isFailing()) {
                failing++;
            }
            if (card.isStale()) {
                stale++;
            }
            if (!card.isFailing() && !card.isStale()) {
                healthy++;
            }
        }

        view.setJobs(cards);
        view.setActivity(activity);
        view.setTotalJobs(cards.size());
        view.setHealthyJobs(healthy);
        view.setStaleJobs(stale);
        view.setFailingJobs(failing);
        view.setTotalRuns(totalRuns);
        view.setTotalSizeLabel(Formats.bytes(latestSnapshotBytes));
        view.setTotalSnapshotsLabel(totalSnapshots + (totalSnapshots == 1 ? " snapshot" : " snapshots"));
        view.setGeneratedAtLabel(Formats.timestamp(now));
        view.setLargestBackupLabel(largestBytes == 0 ? "—" : largestBackupName + " · " + Formats.bytes(largestBytes));
        view.setLastActivityAgo(newestRun == null ? "no runs yet" : Formats.ago(newestRun, now));
        view.setAttentionSummary(attentionSummary(cards.size(), healthy, stale, failing));
        return view;
    }

    private String attentionSummary(int total, int healthy, int stale, int failing) {
        if (total == 0) {
            return "No backup jobs are being monitored yet.";
        }
        if (failing > 0 && stale > 0) {
            return failing + " failing and " + stale + " stale across " + total + " monitored jobs";
        }
        if (failing > 0) {
            return failing + (failing == 1 ? " job is failing" : " jobs are failing");
        }
        if (stale > 0) {
            return stale + (stale == 1 ? " job has gone stale" : " jobs have gone stale");
        }
        return "All " + total + " jobs are healthy";
    }

    private record ActivityEntry(Instant startedAt, ActivityRow row) {
    }
}
