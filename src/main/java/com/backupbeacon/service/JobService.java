package com.backupbeacon.service;

import com.backupbeacon.model.BackupJob;
import com.backupbeacon.repository.BackupJobRepository;
import com.backupbeacon.repository.BackupRunRepository;
import com.backupbeacon.web.JobForm;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Create/read/update/delete for monitored backup jobs, including slug and token management. */
@Singleton
public class JobService {

    private final BackupJobRepository jobRepository;
    private final BackupRunRepository runRepository;
    private final TokenService tokenService;

    public JobService(BackupJobRepository jobRepository,
                      BackupRunRepository runRepository,
                      TokenService tokenService) {
        this.jobRepository = jobRepository;
        this.runRepository = runRepository;
        this.tokenService = tokenService;
    }

    @Transactional(readOnly = true)
    public List<BackupJob> findAll() {
        return jobRepository.findAllAlphabetical();
    }

    @Transactional(readOnly = true)
    public Optional<BackupJob> findById(long id) {
        return jobRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<BackupJob> findBySlug(String slug) {
        return jobRepository.findBySlug(slug);
    }

    /**
     * Validates a submitted job form.
     *
     * @param existingId id of the job being edited, or {@code null} when creating
     * @return field name to message; empty when the form is valid
     */
    @Transactional(readOnly = true)
    public Map<String, String> validate(JobForm form, Long existingId) {
        Map<String, String> errors = new LinkedHashMap<>();

        String name = form.getName() == null ? "" : form.getName().trim();
        if (name.isEmpty()) {
            errors.put("name", "Name is required");
        } else if (name.length() > 120) {
            errors.put("name", "Name must be 120 characters or fewer");
        } else {
            jobRepository.findByNameIgnoreCase(name)
                    .filter(existing -> existingId == null || !existing.getId().equals(existingId))
                    .ifPresent(existing -> errors.put("name", "Another job already uses this name"));
        }

        String repository = form.getRepository() == null ? "" : form.getRepository().trim();
        if (repository.isEmpty()) {
            errors.put("repository", "Repository is required");
        } else if (repository.length() > 300) {
            errors.put("repository", "Repository must be 300 characters or fewer");
        }

        if (form.getNotes() != null && form.getNotes().length() > 2000) {
            errors.put("notes", "Notes must be 2000 characters or fewer");
        }

        requireIntInRange(errors, "staleAfterHours", form.getStaleAfterHours(),
                "Stale after (hours) is required", 1, 8760, "Stale after must be between 1 and 8760 hours");
        requireIntInRange(errors, "keepLast", form.getKeepLast(),
                null, 0, 3650, "Keep last must be between 0 and 3650");
        requireIntInRange(errors, "keepDaily", form.getKeepDaily(),
                null, 0, 3650, "Keep daily must be between 0 and 3650");
        requireIntInRange(errors, "keepWeekly", form.getKeepWeekly(),
                null, 0, 3650, "Keep weekly must be between 0 and 3650");
        requireIntInRange(errors, "keepMonthly", form.getKeepMonthly(),
                null, 0, 3650, "Keep monthly must be between 0 and 3650");
        requireIntInRange(errors, "snapshotCount", form.getSnapshotCount(),
                null, 0, 1_000_000, "Snapshot count must be between 0 and 1000000");

        return errors;
    }

    private void requireIntInRange(Map<String, String> errors, String field, String raw, String requiredMessage,
                                   int min, int max, String rangeMessage) {
        if (raw == null || raw.isBlank()) {
            if (requiredMessage != null) {
                errors.put(field, requiredMessage);
            }
            return;
        }
        try {
            int value = Integer.parseInt(raw.trim());
            if (value < min || value > max) {
                errors.put(field, rangeMessage);
            }
        } catch (NumberFormatException notANumber) {
            errors.put(field, rangeMessage);
        }
    }

    @Transactional
    public CreatedJob create(JobForm form) {
        BackupJob job = new BackupJob();
        apply(form, job);
        job.setSlug(uniqueSlug(slugify(job.getName()), null));
        job.setCreatedAt(Instant.now());
        job.setUpdatedAt(Instant.now());
        String plaintextToken = tokenService.issueToken();
        job.setApiTokenHash(tokenService.hash(plaintextToken));
        job.setApiTokenCreatedAt(Instant.now());
        BackupJob saved = jobRepository.save(job);
        return new CreatedJob(saved, plaintextToken);
    }

    @Transactional
    public BackupJob update(long id, JobForm form) {
        BackupJob job = jobRepository.findById(id)
                .orElseThrow(() -> new JobNotFoundException(id));
        String previousName = job.getName();
        apply(form, job);
        if (!previousName.equalsIgnoreCase(job.getName())) {
            job.setSlug(uniqueSlug(slugify(job.getName()), job.getId()));
        }
        job.setUpdatedAt(Instant.now());
        return jobRepository.update(job);
    }

    @Transactional
    public void delete(long id) {
        runRepository.deleteByJobId(id);
        jobRepository.deleteById(id);
    }

    /** Rotates the ingest token, invalidating the previous one immediately. Returns the plaintext. */
    @Transactional
    public String rotateToken(long id) {
        BackupJob job = jobRepository.findById(id)
                .orElseThrow(() -> new JobNotFoundException(id));
        String plaintextToken = tokenService.issueToken();
        job.setApiTokenHash(tokenService.hash(plaintextToken));
        job.setApiTokenCreatedAt(Instant.now());
        job.setUpdatedAt(Instant.now());
        jobRepository.update(job);
        return plaintextToken;
    }

    @Transactional
    public void reportSnapshotCount(long jobId, int snapshotCount) {
        jobRepository.findById(jobId).ifPresent(job -> {
            job.setSnapshotCount(Math.max(0, snapshotCount));
            job.setUpdatedAt(Instant.now());
            jobRepository.update(job);
        });
    }

    private void apply(JobForm form, BackupJob job) {
        job.setName(form.getName() == null ? "" : form.getName().trim());
        job.setRepository(form.getRepository() == null ? "" : form.getRepository().trim());
        String notes = form.getNotes() == null ? "" : form.getNotes().trim();
        job.setNotes(notes.isEmpty() ? null : notes);
        job.setStaleAfterHours(parseInt(form.getStaleAfterHours(), 26));
        job.setKeepLast(parseInt(form.getKeepLast(), 7));
        job.setKeepDaily(parseInt(form.getKeepDaily(), 14));
        job.setKeepWeekly(parseInt(form.getKeepWeekly(), 8));
        job.setKeepMonthly(parseInt(form.getKeepMonthly(), 12));
        job.setSnapshotCount(parseInt(form.getSnapshotCount(), 0));
        job.setActive(true);
    }

    private static int parseInt(String raw, int fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException notANumber) {
            return fallback;
        }
    }

    String slugify(String name) {
        String slug = name == null ? "" : name.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-+|-+$)", "");
        if (slug.isEmpty()) {
            slug = "job";
        }
        return slug.length() > 60 ? slug.substring(0, 60).replaceAll("-+$", "") : slug;
    }

    private String uniqueSlug(String base, Long existingId) {
        String candidate = base;
        int suffix = 2;
        while (true) {
            Optional<BackupJob> clash = jobRepository.findBySlug(candidate)
                    .filter(existing -> existingId == null || !existing.getId().equals(existingId));
            if (clash.isEmpty()) {
                return candidate;
            }
            candidate = base + "-" + suffix;
            suffix++;
        }
    }

    /** A created job plus the plaintext token that may only be displayed once. */
    public record CreatedJob(BackupJob job, String plaintextToken) {
    }

    /** Thrown when a job id does not exist; rendered as a friendly 404 page. */
    public static class JobNotFoundException extends RuntimeException {
        public JobNotFoundException(long id) {
            super("No backup job with id " + id);
        }
    }
}
