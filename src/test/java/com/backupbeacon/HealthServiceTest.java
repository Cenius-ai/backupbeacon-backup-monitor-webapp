package com.backupbeacon;

import com.backupbeacon.model.BackupJob;
import com.backupbeacon.model.BackupRun;
import com.backupbeacon.model.RunSource;
import com.backupbeacon.model.RunStatus;
import com.backupbeacon.repository.BackupJobRepository;
import com.backupbeacon.repository.BackupRunRepository;
import com.backupbeacon.service.HealthService;
import com.backupbeacon.service.JobService;
import com.backupbeacon.web.DashboardView;
import com.backupbeacon.web.JobHealth;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F3, F4, F7 — run ordering, cascade delete, staleness maths and the seeded demo data. */
@MicronautTest
class HealthServiceTest {

    @Inject
    HealthService healthService;

    @Inject
    JobService jobService;

    @Inject
    BackupJobRepository jobRepository;

    @Inject
    BackupRunRepository runRepository;

    @Test
    @DisplayName("Run history is returned newest-first")
    void runsAreOrderedNewestFirst() {
        BackupJob job = newJob("ordering-" + shortId());
        Instant now = Instant.now();
        saveRun(job, RunStatus.SUCCESS, now.minus(Duration.ofHours(30)));
        saveRun(job, RunStatus.SUCCESS, now.minus(Duration.ofHours(2)));
        saveRun(job, RunStatus.FAILED, now.minus(Duration.ofHours(12)));

        List<BackupRun> history = runRepository.findByJobIdOrderByStartedAtDesc(job.getId());

        assertEquals(3, history.size());
        assertTrue(history.get(0).getStartedAt().isAfter(history.get(1).getStartedAt()));
        assertTrue(history.get(1).getStartedAt().isAfter(history.get(2).getStartedAt()));
        assertEquals(RunStatus.SUCCESS, history.get(0).getStatus());
    }

    @Test
    @DisplayName("Deleting a job deletes its runs as well")
    void deleteCascadesToRuns() {
        BackupJob job = newJob("cascade-" + shortId());
        saveRun(job, RunStatus.SUCCESS, Instant.now().minus(Duration.ofHours(1)));
        saveRun(job, RunStatus.SUCCESS, Instant.now().minus(Duration.ofHours(2)));
        assertEquals(2, runRepository.countByJobId(job.getId()));

        jobService.delete(job.getId());

        assertEquals(0, runRepository.countByJobId(job.getId()));
        assertTrue(jobRepository.findById(job.getId()).isEmpty());
    }

    @Test
    @DisplayName("A job whose last success is older than stale-after hours is flagged stale")
    void staleJobIsFlagged() {
        BackupJob job = newJob("stale-" + shortId());
        job.setStaleAfterHours(24);
        jobRepository.update(job);
        Instant now = Instant.now();
        saveRun(job, RunStatus.SUCCESS, now.minus(Duration.ofHours(50)));

        JobHealth health = healthService.healthOf(jobRepository.findById(job.getId()).orElseThrow(), now);

        assertTrue(health.isStale(), "50h without a success against a 24h window must be stale");
        assertFalse(health.isFailing(), "the newest run succeeded, so it is not failing");
        assertEquals("Stale", health.getHealthLabel());
    }

    @Test
    @DisplayName("A job whose newest run failed is counted as failing, not stale")
    void failingJobIsFlagged() {
        BackupJob job = newJob("failing-" + shortId());
        job.setStaleAfterHours(24);
        jobRepository.update(job);
        Instant now = Instant.now();
        saveRun(job, RunStatus.SUCCESS, now.minus(Duration.ofHours(6)));
        saveRun(job, RunStatus.FAILED, now.minus(Duration.ofHours(1)));

        JobHealth health = healthService.healthOf(jobRepository.findById(job.getId()).orElseThrow(), now);

        assertTrue(health.isFailing());
        assertFalse(health.isStale(), "a success 6h ago is inside the 24h window");
        assertEquals("Failing", health.getHealthLabel());
        assertEquals("Failed", health.getLastStatusLabel());
    }

    @Test
    @DisplayName("A fresh successful run clears a stale flag")
    void freshRunClearsStaleFlag() {
        BackupJob job = newJob("recover-" + shortId());
        job.setStaleAfterHours(24);
        jobRepository.update(job);
        Instant now = Instant.now();
        saveRun(job, RunStatus.SUCCESS, now.minus(Duration.ofHours(60)));
        assertTrue(healthService.healthOf(job, now).isStale());

        saveRun(job, RunStatus.SUCCESS, now.minus(Duration.ofMinutes(30)));
        assertFalse(healthService.healthOf(job, now).isStale(), "a run 30 minutes ago must clear the flag");
    }

    @Test
    @DisplayName("The dashboard KPI counts agree with the job cards it renders")
    void dashboardCountsMatchCards() {
        Instant now = Instant.now();
        DashboardView view = healthService.dashboard(jobService.findAll(), now);

        int healthy = 0;
        int stale = 0;
        int failing = 0;
        for (JobHealth card : view.getJobs()) {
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
        assertEquals(view.getJobs().size(), view.getTotalJobs());
        assertEquals(healthy, view.getHealthyJobs());
        assertEquals(stale, view.getStaleJobs());
        assertEquals(failing, view.getFailingJobs());
        assertFalse(view.getActivity().isEmpty(), "recent activity must be populated from the runs");
        assertTrue(view.getActivity().size() <= 10, "activity list is capped");
    }

    @Test
    @DisplayName("Seeded demo data covers five jobs and at least twenty runs")
    void seedDataIsPresent() {
        List<BackupJob> jobs = jobService.findAll();
        assertTrue(jobs.size() >= 5, "the seed must provide at least five demo jobs");

        long runs = jobs.stream().mapToLong(job -> runRepository.countByJobId(job.getId())).sum();
        assertTrue(runs >= 20, "the seed must provide at least twenty runs, found " + runs);

        Instant now = Instant.now();
        DashboardView view = healthService.dashboard(jobs, now);
        assertTrue(view.getStaleJobs() >= 1, "the demo data includes a stale job");
        assertTrue(view.getFailingJobs() >= 1, "the demo data includes a failing job");
        assertTrue(jobs.stream().anyMatch(job -> job.getKeepLast() > 0 && job.getSnapshotCount() > job.getKeepLast()),
                "one demo job exceeds its keep-last policy");
    }

    private BackupJob newJob(String name) {
        BackupJob job = new BackupJob();
        job.setName(name);
        job.setSlug(name);
        job.setRepository("/srv/restic/" + name);
        job.setStaleAfterHours(26);
        job.setKeepLast(7);
        job.setKeepDaily(14);
        job.setKeepWeekly(8);
        job.setKeepMonthly(12);
        job.setSnapshotCount(3);
        job.setCreatedAt(Instant.now());
        job.setUpdatedAt(Instant.now());
        return jobRepository.save(job);
    }

    private void saveRun(BackupJob job, RunStatus status, Instant startedAt) {
        BackupRun run = new BackupRun();
        run.setJob(job);
        run.setStatus(status);
        run.setStartedAt(startedAt);
        run.setFinishedAt(startedAt.plusSeconds(300));
        run.setDurationSeconds(300);
        run.setSizeBytes(1024L * 1024L * 512L);
        run.setMessage(status == RunStatus.FAILED ? "failed on purpose" : "ok");
        run.setSource(RunSource.MANUAL);
        run.setCreatedAt(startedAt);
        runRepository.save(run);
    }

    private static String shortId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
