package com.backupbeacon.service;

import com.backupbeacon.model.BackupJob;
import com.backupbeacon.model.BackupRun;
import com.backupbeacon.model.RunSource;
import com.backupbeacon.model.RunStatus;
import com.backupbeacon.repository.BackupJobRepository;
import com.backupbeacon.repository.BackupRunRepository;
import com.backupbeacon.web.IngestPayload;
import com.backupbeacon.web.RunForm;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Records run results — from the detail-page form and from the token-authenticated ingest API. */
@Singleton
public class RunService {

    private final BackupJobRepository jobRepository;
    private final BackupRunRepository runRepository;

    public RunService(BackupJobRepository jobRepository, BackupRunRepository runRepository) {
        this.jobRepository = jobRepository;
        this.runRepository = runRepository;
    }

    @Transactional(readOnly = true)
    public List<BackupRun> history(long jobId) {
        return runRepository.findByJobIdOrderByStartedAtDesc(jobId);
    }

    @Transactional(readOnly = true)
    public long countRuns(long jobId) {
        return runRepository.countByJobId(jobId);
    }

    /**
     * Validates and stores a manually recorded run.
     *
     * @throws InvalidRunException when a field is missing or out of range; nothing is persisted then
     */
    @Transactional
    public BackupRun recordManually(long jobId, RunForm form, Instant now) {
        Map<String, String> errors = new LinkedHashMap<>();

        RunStatus status = parseStatus(form.getStatus());
        if (status == null) {
            errors.put("status", "Choose whether the run succeeded or failed");
        }

        Instant startedAt = parseInstant(form.getStartedAt());
        if (form.getStartedAt() == null || form.getStartedAt().isBlank()) {
            errors.put("startedAt", "Start time is required");
        } else if (startedAt == null) {
            errors.put("startedAt", "Start time is not a valid date and time");
        } else if (startedAt.isAfter(now.plus(Duration.ofMinutes(10)))) {
            errors.put("startedAt", "Start time cannot be in the future");
        }

        long durationSeconds = 0;
        String rawDuration = form.getDurationSeconds();
        if (rawDuration != null && !rawDuration.isBlank()) {
            try {
                durationSeconds = Long.parseLong(rawDuration.trim());
                if (durationSeconds < 0) {
                    errors.put("durationSeconds", "Duration must be 0 or more seconds");
                } else if (durationSeconds > 31_536_000L) {
                    errors.put("durationSeconds", "Duration must be under 365 days");
                }
            } catch (NumberFormatException notANumber) {
                errors.put("durationSeconds", "Duration must be a whole number of seconds");
            }
        }

        long sizeBytes = 0;
        String rawSize = form.getSizeMb();
        if (rawSize != null && !rawSize.isBlank()) {
            try {
                double megabytes = Double.parseDouble(rawSize.trim());
                if (megabytes < 0) {
                    errors.put("sizeMb", "Size must be 0 or more megabytes");
                } else if (megabytes > 10_000_000d) {
                    errors.put("sizeMb", "Size must be under 10 million megabytes");
                } else {
                    sizeBytes = Math.round(megabytes * 1024d * 1024d);
                }
            } catch (NumberFormatException notANumber) {
                errors.put("sizeMb", "Size must be a number of megabytes");
            }
        }

        String message = form.getMessage() == null ? "" : form.getMessage().trim();
        if (message.length() > 500) {
            errors.put("message", "Message must be 500 characters or fewer");
        }

        if (!errors.isEmpty()) {
            throw new InvalidRunException(errors);
        }

        BackupJob job = jobRepository.findById(jobId)
                .orElseThrow(() -> new JobService.JobNotFoundException(jobId));
        return persist(job, status, startedAt, durationSeconds, sizeBytes, message, 0, RunSource.MANUAL);
    }

    /**
     * Stores a run pushed by a wrapper script.
     *
     * @throws InvalidRunException when the payload is incomplete or out of range
     */
    @Transactional
    public BackupRun recordFromApi(BackupJob job, IngestPayload payload, Instant now) {
        Map<String, String> errors = new LinkedHashMap<>();

        RunStatus status = parseStatus(payload.getStatus());
        if (status == null) {
            errors.put("status", "status must be SUCCESS or FAILED");
        }

        Instant startedAt = parseInstant(payload.getStartedAt());
        if (startedAt == null) {
            errors.put("startedAt", "startedAt must be an ISO-8601 timestamp, e.g. 2026-05-14T03:12:00Z");
        }

        long durationSeconds = payload.getDurationSeconds() == null ? 0 : payload.getDurationSeconds();
        if (durationSeconds < 0) {
            errors.put("durationSeconds", "durationSeconds must be 0 or greater");
        }

        long sizeBytes = payload.getSizeBytes() == null ? 0 : payload.getSizeBytes();
        if (sizeBytes < 0) {
            errors.put("sizeBytes", "sizeBytes must be 0 or greater");
        }

        String message = payload.getMessage() == null ? "" : payload.getMessage().trim();
        if (message.length() > 500) {
            errors.put("message", "message must be 500 characters or fewer");
        }

        int snapshotsCreated = payload.getSnapshotCount() == null ? 0 : payload.getSnapshotCount();
        if (snapshotsCreated < 0) {
            errors.put("snapshotCount", "snapshotCount must be 0 or greater");
        }

        if (!errors.isEmpty()) {
            throw new InvalidRunException(errors);
        }

        BackupRun run = persist(job, status, startedAt, durationSeconds, sizeBytes, message,
                snapshotsCreated, RunSource.API);
        if (payload.getSnapshotCount() != null) {
            BackupJob managed = jobRepository.findById(job.getId()).orElseThrow();
            managed.setSnapshotCount(payload.getSnapshotCount());
            managed.setUpdatedAt(now);
            jobRepository.update(managed);
        }
        return run;
    }

    private BackupRun persist(BackupJob job, RunStatus status, Instant startedAt, long durationSeconds,
                              long sizeBytes, String message, int snapshotsCreated, RunSource source) {
        BackupRun run = new BackupRun();
        run.setJob(job);
        run.setStatus(status);
        run.setStartedAt(startedAt);
        run.setDurationSeconds(durationSeconds);
        run.setFinishedAt(startedAt.plusSeconds(durationSeconds));
        run.setSizeBytes(sizeBytes);
        run.setMessage(message.isEmpty() ? null : message);
        run.setSnapshotsCreated(snapshotsCreated);
        run.setSource(source);
        run.setCreatedAt(Instant.now());
        return runRepository.save(run);
    }

    public static RunStatus parseStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "SUCCESS", "SUCCEEDED", "OK" -> RunStatus.SUCCESS;
            case "FAILED", "FAIL", "FAILURE", "ERROR" -> RunStatus.FAILED;
            default -> null;
        };
    }

    /** Accepts ISO-8601 instants, offset timestamps and naive local times (interpreted as UTC). */
    public static Instant parseInstant(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.trim();
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException ignored) {
            // fall through to the more forgiving formats
        }
        try {
            return OffsetDateTime.parse(value).toInstant();
        } catch (DateTimeParseException ignored) {
            // fall through
        }
        try {
            return LocalDateTime.parse(value).toInstant(ZoneOffset.UTC);
        } catch (DateTimeParseException ignored) {
            return null;
        }
    }

    /** Field-level run validation failure. */
    public static class InvalidRunException extends RuntimeException {

        private final Map<String, String> fieldErrors;

        public InvalidRunException(Map<String, String> fieldErrors) {
            super("Invalid run: " + fieldErrors);
            this.fieldErrors = fieldErrors;
        }

        public Map<String, String> getFieldErrors() {
            return fieldErrors;
        }
    }
}
