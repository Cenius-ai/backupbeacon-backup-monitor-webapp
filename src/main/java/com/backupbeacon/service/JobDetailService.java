package com.backupbeacon.service;

import com.backupbeacon.model.BackupJob;
import com.backupbeacon.model.BackupRun;
import com.backupbeacon.repository.BackupRunRepository;
import com.backupbeacon.web.JobDetailView;
import com.backupbeacon.web.JobHealth;
import com.backupbeacon.web.RunRow;
import jakarta.inject.Singleton;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Assembles the job detail page: health summary, retention block, run history and ingest snippet. */
@Singleton
public class JobDetailService {

    private final BackupRunRepository runRepository;
    private final HealthService healthService;

    public JobDetailService(BackupRunRepository runRepository, HealthService healthService) {
        this.runRepository = runRepository;
        this.healthService = healthService;
    }

    public JobDetailView view(BackupJob job, String pendingToken, String ingestBaseUrl, Instant now) {
        List<BackupRun> runs = runRepository.findByJobIdOrderByStartedAtDesc(job.getId());
        JobHealth health = healthService.healthOf(job, runs, now);

        JobDetailView view = new JobDetailView();
        view.setId(job.getId());
        view.setName(job.getName());
        view.setSlug(job.getSlug());
        view.setRepository(job.getRepository());
        view.setNotes(job.getNotes());
        view.setStaleAfterHours(job.getStaleAfterHours());
        view.setStaleThresholdLabel(Formats.hours(job.getStaleAfterHours()));
        view.setKeepLast(job.getKeepLast());
        view.setKeepDaily(job.getKeepDaily());
        view.setKeepWeekly(job.getKeepWeekly());
        view.setKeepMonthly(job.getKeepMonthly());
        view.setSnapshotCount(job.getSnapshotCount());
        view.setSnapshotLabel(job.getSnapshotCount() + (job.getSnapshotCount() == 1 ? " snapshot" : " snapshots"));
        view.setStale(health.isStale());
        view.setFailing(health.isFailing());
        view.setHealthLabel(health.getHealthLabel());
        view.setHealthClass(health.getHealthClass());
        view.setLastStatusLabel(health.getLastStatusLabel());
        view.setLastStatusClass(health.getLastStatusClass());
        view.setLastRunAgo(health.getLastRunAgo());
        view.setLastRunAtLabel(health.getLastRunAtLabel());
        view.setLastSuccessAgo(health.getLastSuccessAgo());
        view.setLastSuccessAtLabel(health.getLastSuccessAtLabel());
        view.setRunCount(runs.size());
        view.setCreatedAtLabel(Formats.timestamp(job.getCreatedAt()));
        view.setUpdatedAtLabel(Formats.timestamp(job.getUpdatedAt()));

        if (!runs.isEmpty()) {
            BackupRun last = runs.get(0);
            view.setLastSizeLabel(Formats.bytes(last.getSizeBytes()));
            view.setLastDurationLabel(Formats.duration(last.getDurationSeconds()));
        } else {
            view.setLastSizeLabel("—");
            view.setLastDurationLabel("—");
        }

        if (job.getKeepLast() > 0 && job.getSnapshotCount() > job.getKeepLast()) {
            view.setOverRetention(true);
            view.setOverRetentionMessage("The repository holds " + job.getSnapshotCount()
                    + " snapshots but keep-last allows only " + job.getKeepLast()
                    + ". A prune is due, or the retention policy needs raising.");
        }

        view.setHasToken(job.getApiTokenHash() != null);
        view.setTokenCreatedLabel(job.getApiTokenCreatedAt() == null
                ? "no token issued yet"
                : Formats.timestamp(job.getApiTokenCreatedAt()));
        view.setPendingToken(pendingToken);
        String ingestUrl = ingestBaseUrl + "/api/ingest/" + job.getSlug();
        view.setIngestUrl(ingestUrl);
        view.setCurlExample(curlExample(ingestUrl, pendingToken == null ? "$API_TOKEN" : pendingToken, now));

        List<RunRow> rows = new ArrayList<>();
        for (BackupRun run : runs) {
            rows.add(new RunRow(
                    run.getId(),
                    run.getStatus().getLabel(),
                    run.getStatus().getCssClass(),
                    Formats.timestamp(run.getStartedAt()),
                    Formats.ago(run.getStartedAt(), now),
                    Formats.duration(run.getDurationSeconds()),
                    Formats.bytes(run.getSizeBytes()),
                    run.getMessage(),
                    run.getSource().getLabel(),
                    run.getSnapshotsCreated()));
        }
        view.setRuns(rows);
        return view;
    }

    private String curlExample(String ingestUrl, String token, Instant now) {
        String startedAt = java.time.format.DateTimeFormatter.ISO_INSTANT.format(now.minusSeconds(412));
        return "curl -X POST " + ingestUrl + " \\\n"
                + "  -H 'Content-Type: application/json' \\\n"
                + "  -H 'X-Api-Token: " + token + "' \\\n"
                + "  -d '{\"status\":\"SUCCESS\",\"startedAt\":\"" + startedAt + "\","
                + "\"durationSeconds\":412,\"sizeBytes\":734003200,\"snapshotCount\":7,"
                + "\"message\":\"snapshot a1b2c3d4 saved\"}'";
    }
}
