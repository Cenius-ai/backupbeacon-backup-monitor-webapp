package com.backupbeacon.web;

import com.backupbeacon.model.BackupJob;
import com.backupbeacon.model.BackupRun;
import com.backupbeacon.service.JobService;
import com.backupbeacon.service.RunService;
import com.backupbeacon.service.TokenService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.MediaType;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Header;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.Produces;
import io.micronaut.core.annotation.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Token-authenticated ingest used by restic/Borg wrapper scripts.
 *
 * <p>Deliberately outside the session realm: scripts carry no cookie jar, so each job has its own
 * opaque token (stored only as a SHA-256 digest) and the token only unlocks that one job's history.
 */
@Controller("/api/ingest")
public class IngestController {

    private static final Logger LOG = LoggerFactory.getLogger(IngestController.class);

    private final JobService jobService;
    private final RunService runService;
    private final TokenService tokenService;
    private final ObjectMapper objectMapper;

    public IngestController(JobService jobService, RunService runService,
                            TokenService tokenService, ObjectMapper objectMapper) {
        this.jobService = jobService;
        this.runService = runService;
        this.tokenService = tokenService;
        this.objectMapper = objectMapper;
    }

    @Post("/{slug}")
    @Produces(MediaType.APPLICATION_JSON)
    public HttpResponse<Map<String, Object>> ingest(@NonNull String slug,
                                                     @Nullable @Header("X-Api-Token") String apiToken,
                                                     @Nullable @Body String rawBody) {
        Optional<BackupJob> found = jobService.findBySlug(slug);
        if (found.isEmpty()) {
            return error(HttpStatus.NOT_FOUND, "unknown_job", "No backup job with slug '" + slug + "'");
        }
        BackupJob job = found.get();
        if (!tokenService.matches(apiToken, job.getApiTokenHash())) {
            return error(HttpStatus.UNAUTHORIZED, "invalid_api_token", "X-Api-Token is missing or not valid for this job");
        }
        if (rawBody == null || rawBody.isBlank()) {
            return error(HttpStatus.BAD_REQUEST, "malformed_json", "Request body must be a JSON object");
        }

        IngestPayload payload;
        try {
            payload = objectMapper.readValue(rawBody, IngestPayload.class);
        } catch (JsonProcessingException malformed) {
            return error(HttpStatus.BAD_REQUEST, "malformed_json", "Request body must be a JSON object");
        }
        if (payload == null) {
            return error(HttpStatus.BAD_REQUEST, "malformed_json", "Request body must be a JSON object");
        }

        BackupRun run;
        try {
            run = runService.recordFromApi(job, payload, Instant.now());
        } catch (RunService.InvalidRunException invalid) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("error", "invalid_payload");
            body.put("message", "One or more fields are missing or out of range");
            body.put("fields", invalid.getFieldErrors());
            return HttpResponse.badRequest(body);
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("runId", run.getId());
        body.put("jobSlug", job.getSlug());
        body.put("status", run.getStatus().name());
        body.put("startedAt", run.getStartedAt().toString());
        body.put("source", run.getSource().name());
        LOG.info("Ingested run {} for job '{}' via API", run.getId(), job.getSlug());
        return HttpResponse.status(HttpStatus.CREATED).body(body);
    }

    private HttpResponse<Map<String, Object>> error(HttpStatus status, String code, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", code);
        body.put("message", message);
        return HttpResponse.status(status).body(body);
    }
}
