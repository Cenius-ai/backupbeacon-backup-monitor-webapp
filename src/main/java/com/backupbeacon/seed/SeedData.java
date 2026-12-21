package com.backupbeacon.seed;

import com.backupbeacon.model.BackupJob;
import com.backupbeacon.model.BackupRun;
import com.backupbeacon.model.RunSource;
import com.backupbeacon.model.RunStatus;
import com.backupbeacon.repository.BackupJobRepository;
import com.backupbeacon.repository.BackupRunRepository;
import com.backupbeacon.service.TokenService;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Seeds a believable homelab so the app is useful on first boot.
 *
 * <p>Only runs when the job table is empty, so restarts and redeploys never duplicate rows. Run times
 * are relative to boot: the dashboard always shows fresh "4h ago" ages and two jobs are genuinely
 * stale / failing.
 */
@Singleton
public class SeedData {

    private static final Logger LOG = LoggerFactory.getLogger(SeedData.class);

    private final BackupJobRepository jobRepository;
    private final BackupRunRepository runRepository;
    private final TokenService tokenService;

    public SeedData(BackupJobRepository jobRepository, BackupRunRepository runRepository, TokenService tokenService) {
        this.jobRepository = jobRepository;
        this.runRepository = runRepository;
        this.tokenService = tokenService;
    }

    @Transactional
    public void seedIfEmpty() {
        if (jobRepository.count() > 0) {
            LOG.info("Seed skipped: {} backup job(s) already present", jobRepository.count());
            return;
        }
        Instant now = Instant.now();

        BackupJob photos = job("nightly-photos", "/srv/restic/photos",
                "Family photos and video. restic to the NAS, then rclone to the offsite bucket.",
                26, 7, 14, 8, 12, 6, now);
        BackupJob documents = job("nightly-documents", "/srv/restic/documents",
                "Contracts, invoices and the paperless library.",
                26, 14, 30, 12, 24, 11, now);
        BackupJob vmImages = job("weekly-vm-images", "borg://backup@nas.local:22/./vm-images",
                "Weekly VM images. Runs Sunday nights from the hypervisor cron job.",
                96, 4, 7, 4, 3, 4, now);
        BackupJob databaseDumps = job("database-dumps", "/var/backups/postgres",
                "pg_dump -Fc of the homelab databases, wrapped in borg.",
                26, 10, 21, 8, 6, 10, now);
        BackupJob offsiteMirror = job("offsite-mirror", "b2:backupbeacon-offsite",
                "Mirror of the NAS repository to Backblaze B2. Prune monthly.",
                168, 7, 14, 8, 6, 12, now);

        jobRepository.saveAll(List.of(photos, documents, vmImages, databaseDumps, offsiteMirror));

        List<BackupRun> runs = new ArrayList<>();
        // Healthy: nightly photos, newest run 4h ago.
        runs.add(run(photos, RunStatus.SUCCESS, now.minus(Duration.ofHours(4)), 412, gb(41.2), "12 new snapshots, 3 files changed"));
        runs.add(run(photos, RunStatus.SUCCESS, now.minus(Duration.ofHours(28)), 389, gb(41.0), "9 new snapshots"));
        runs.add(run(photos, RunStatus.FAILED, now.minus(Duration.ofHours(52)), 96, 0,
                "Fatal: unable to open repository: read-only file system"));
        runs.add(run(photos, RunStatus.SUCCESS, now.minus(Duration.ofHours(76)), 405, gb(40.4), "15 new snapshots"));
        runs.add(run(photos, RunStatus.SUCCESS, now.minus(Duration.ofHours(100)), 421, gb(39.9), "7 new snapshots"));
        runs.add(run(photos, RunStatus.SUCCESS, now.minus(Duration.ofHours(124)), 398, gb(39.1), "11 new snapshots"));
        runs.add(run(photos, RunStatus.SUCCESS, now.minus(Duration.ofHours(148)), 377, gb(38.7), "4 new snapshots"));
        runs.add(run(photos, RunStatus.SUCCESS, now.minus(Duration.ofHours(172)), 366, gb(38.2), "6 new snapshots"));

        // Healthy: nightly documents, newest run 9h ago.
        runs.add(run(documents, RunStatus.SUCCESS, now.minus(Duration.ofHours(9)), 132, gb(6.4), "3 new snapshots"));
        runs.add(run(documents, RunStatus.SUCCESS, now.minus(Duration.ofHours(33)), 128, gb(6.3), "5 new snapshots"));
        runs.add(run(documents, RunStatus.FAILED, now.minus(Duration.ofHours(57)), 41, 0,
                "warning: 2 files changed while reading — snapshot saved with --ignore-ctime"));
        runs.add(run(documents, RunStatus.SUCCESS, now.minus(Duration.ofHours(81)), 141, gb(6.1), "2 new snapshots"));
        runs.add(run(documents, RunStatus.SUCCESS, now.minus(Duration.ofHours(129)), 137, gb(5.8), "6 new snapshots"));
        runs.add(run(documents, RunStatus.SUCCESS, now.minus(Duration.ofHours(153)), 129, gb(5.6), "1 new snapshot"));

        // Stale: weekly VM images, last success 6 days ago against a 96h threshold.
        runs.add(run(vmImages, RunStatus.SUCCESS, now.minus(Duration.ofDays(6)), 1841, gb(182.5), "4 new snapshots"));
        runs.add(run(vmImages, RunStatus.SUCCESS, now.minus(Duration.ofDays(13)), 1795, gb(178.9), "4 new snapshots"));
        runs.add(run(vmImages, RunStatus.FAILED, now.minus(Duration.ofDays(20)), 210, 0,
                "Error: borg repository does not exist or is not a valid repository"));
        runs.add(run(vmImages, RunStatus.SUCCESS, now.minus(Duration.ofDays(27)), 1902, gb(171.3), "3 new snapshots"));

        // Failing: database dumps. Last success 5h ago, newest run failed 3h ago.
        runs.add(run(databaseDumps, RunStatus.FAILED, now.minus(Duration.ofHours(3)), 88, 0,
                "repository is already locked by another process: lock file is stale"));
        runs.add(run(databaseDumps, RunStatus.SUCCESS, now.minus(Duration.ofHours(5)), 512, gb(2.7), "2 new snapshots"));
        runs.add(run(databaseDumps, RunStatus.SUCCESS, now.minus(Duration.ofHours(29)), 498, gb(2.7), "2 new snapshots"));

        // Stale + over retention: offsite mirror, keep-last 7 but 12 snapshots stored.
        runs.add(run(offsiteMirror, RunStatus.SUCCESS, now.minus(Duration.ofDays(9)), 3672, gb(214.8), "mirror complete"));
        runs.add(run(offsiteMirror, RunStatus.SUCCESS, now.minus(Duration.ofDays(16)), 3504, gb(209.4), "mirror complete"));
        runs.add(run(offsiteMirror, RunStatus.SUCCESS, now.minus(Duration.ofDays(23)), 3411, gb(203.1), "mirror complete"));
        runs.add(run(offsiteMirror, RunStatus.SUCCESS, now.minus(Duration.ofDays(30)), 3388, gb(197.6), "mirror complete"));

        runRepository.saveAll(runs);
        LOG.info("Seeded {} backup jobs and {} runs", 5, runs.size());
    }

    private BackupJob job(String name, String repository, String notes, int staleAfterHours,
                          int keepLast, int keepDaily, int keepWeekly, int keepMonthly,
                          int snapshotCount, Instant now) {
        BackupJob job = new BackupJob();
        job.setName(name);
        job.setSlug(name);
        job.setRepository(repository);
        job.setNotes(notes);
        job.setStaleAfterHours(staleAfterHours);
        job.setKeepLast(keepLast);
        job.setKeepDaily(keepDaily);
        job.setKeepWeekly(keepWeekly);
        job.setKeepMonthly(keepMonthly);
        job.setSnapshotCount(snapshotCount);
        job.setApiTokenHash(tokenService.hash(tokenService.issueToken()));
        job.setApiTokenCreatedAt(now.minus(Duration.ofDays(21)));
        job.setActive(true);
        job.setCreatedAt(now.minus(Duration.ofDays(60)));
        job.setUpdatedAt(now.minus(Duration.ofHours(4)));
        return job;
    }

    private BackupRun run(BackupJob job, RunStatus status, Instant startedAt, long durationSeconds,
                          long sizeBytes, String message) {
        BackupRun run = new BackupRun();
        run.setJob(job);
        run.setStatus(status);
        run.setStartedAt(startedAt);
        run.setDurationSeconds(durationSeconds);
        run.setFinishedAt(startedAt.plusSeconds(durationSeconds));
        run.setSizeBytes(sizeBytes);
        run.setMessage(message);
        run.setSnapshotsCreated(status == RunStatus.SUCCESS ? 2 : 0);
        run.setSource(RunSource.SEED);
        run.setCreatedAt(startedAt.plusSeconds(durationSeconds).plusSeconds(5));
        return run;
    }

    private static long gb(double gigabytes) {
        return Math.round(gigabytes * 1024d * 1024d * 1024d);
    }
}
