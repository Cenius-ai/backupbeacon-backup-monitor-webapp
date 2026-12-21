package com.backupbeacon;

import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F2, F3, F5, F6 — job CRUD, manual runs, ingest tokens and retention display. */
@MicronautTest
class JobCrudApiTest {

    private static final Pattern TOKEN_BANNER = Pattern.compile("id=\"api-token-value\">([^<]+)<");

    @Inject
    @Client("/")
    HttpClient httpClient;

    private TestBrowser browser;

    @BeforeEach
    void signIn() {
        browser = new TestBrowser(httpClient);
        browser.login();
        browser.loadAndCaptureCsrf("/jobs");
    }

    @Test
    @DisplayName("A blank name is rejected with an inline message and no job created")
    void blankNameIsRejected() {
        HttpResponse<String> listBefore = browser.get("/jobs");
        int before = countOccurrences(listBefore.body(), "class=\"job-name\"");

        Map<String, String> form = jobForm("", "/srv/restic/blank");
        HttpResponse<String> response = browser.post("/jobs", form);

        assertEquals(HttpStatus.OK, response.getStatus());
        assertTrue(response.body().contains("Name is required"));
        assertTrue(response.body().contains("Nothing was saved"));
        assertTrue(response.body().contains("value=\"/srv/restic/blank\""), "submitted values must be preserved");

        int after = countOccurrences(browser.get("/jobs").body(), "class=\"job-name\"");
        assertEquals(before, after, "no job may be created from an invalid form");
    }

    @Test
    @DisplayName("A duplicate name is rejected case-insensitively")
    void duplicateNameIsRejected() {
        String name = "shared-repo-" + shortId();
        assertEquals(HttpStatus.SEE_OTHER, browser.post("/jobs", jobForm(name, "/srv/restic/shared")).getStatus());

        HttpResponse<String> duplicate = browser.post("/jobs", jobForm(name.toUpperCase(), "/srv/restic/other"));
        assertEquals(HttpStatus.OK, duplicate.getStatus());
        assertTrue(duplicate.body().contains("Another job already uses this name"));
    }

    @Test
    @DisplayName("Creating a job shows it in the list, on its detail page and reveals its token once")
    void createJobRevealsTokenOnce() {
        String name = "nightly-audit-" + shortId();
        HttpResponse<String> created = browser.post("/jobs", jobForm(name, "/srv/restic/audit-logs"));

        assertEquals(HttpStatus.SEE_OTHER, created.getStatus());
        String location = created.getHeaders().get("Location");
        assertTrue(location.startsWith("/jobs/"), "expected a redirect to the new job, was " + location);

        assertTrue(browser.get("/jobs").body().contains(name), "the new job must be listed");

        HttpResponse<String> detail = browser.get(location);
        assertEquals(HttpStatus.OK, detail.getStatus());
        assertTrue(detail.body().contains("/srv/restic/audit-logs"));
        Matcher tokenMatcher = TOKEN_BANNER.matcher(detail.body());
        assertTrue(tokenMatcher.find(), "the plaintext token must be shown once after creation");
        String apiToken = tokenMatcher.group(1);
        assertTrue(apiToken.startsWith("bb_"));

        HttpResponse<String> secondVisit = browser.get(location);
        assertFalse(secondVisit.body().contains("id=\"api-token-value\""), "the token must not be shown twice");

        // F5: the token authenticates an ingest call for this job only.
        HttpResponse<String> ingested = browser.postJson("/api/ingest/" + name, """
                {"status":"SUCCESS","startedAt":"2026-02-01T02:00:00Z","durationSeconds":412,
                 "sizeBytes":734003200,"snapshotCount":12,"message":"snapshot a1b2c3d4 saved"}
                """, apiToken);
        assertEquals(HttpStatus.CREATED, ingested.getStatus(), ingested.body());
        assertTrue(ingested.body().contains("\"jobSlug\":\"" + name + "\""));

        HttpResponse<String> history = browser.get(location);
        assertTrue(history.body().contains("snapshot a1b2c3d4 saved"), "ingested run must appear in the history");
        assertTrue(history.body().contains("12 snapshots"), "ingest must report the snapshot count back to the job");

        // F6: snapshot count above keep-last shows the over-retention hint.
        assertTrue(history.body().contains("A prune is due") || history.body().contains("over retention"));
    }

    @Test
    @DisplayName("Ingest rejects a bad token, an unknown slug and a malformed body")
    void ingestRejectsBadRequests() {
        String name = "ingest-guard-" + shortId();
        HttpResponse<String> created = browser.post("/jobs", jobForm(name, "/srv/restic/guard"));
        String detailPath = created.getHeaders().get("Location");
        Matcher matcher = TOKEN_BANNER.matcher(browser.get(detailPath).body());
        assertTrue(matcher.find());
        String apiToken = matcher.group(1);

        HttpResponse<String> badToken = browser.postJson("/api/ingest/" + name, "{\"status\":\"SUCCESS\"}", "bb_wrong");
        assertEquals(HttpStatus.UNAUTHORIZED, badToken.getStatus());
        assertTrue(badToken.body().contains("invalid_api_token"));

        HttpResponse<String> unknownJob = browser.postJson("/api/ingest/no-such-job-" + shortId(),
                "{\"status\":\"SUCCESS\"}", apiToken);
        assertEquals(HttpStatus.NOT_FOUND, unknownJob.getStatus(), unknownJob.body());
        assertTrue(unknownJob.body().contains("unknown_job"));

        HttpResponse<String> malformed = browser.postJson("/api/ingest/" + name, "{not json", apiToken);
        assertEquals(HttpStatus.BAD_REQUEST, malformed.getStatus());
        assertTrue(malformed.body().contains("malformed_json"));

        HttpResponse<String> invalidPayload = browser.postJson("/api/ingest/" + name,
                "{\"status\":\"MAYBE\",\"startedAt\":\"not-a-date\",\"sizeBytes\":-5}", apiToken);
        assertEquals(HttpStatus.BAD_REQUEST, invalidPayload.getStatus());
        assertTrue(invalidPayload.body().contains("invalid_payload"));

        // Rotating the token invalidates the previous one immediately.
        browser.loadAndCaptureCsrf(detailPath);
        HttpResponse<String> rotated = browser.post(detailPath + "/token/rotate", Map.of());
        assertEquals(HttpStatus.SEE_OTHER, rotated.getStatus());
        Matcher rotatedMatcher = TOKEN_BANNER.matcher(browser.get(detailPath).body());
        assertTrue(rotatedMatcher.find(), "the rotated token must be shown once");
        String newToken = rotatedMatcher.group(1);

        assertEquals(HttpStatus.UNAUTHORIZED, browser.postJson("/api/ingest/" + name,
                "{\"status\":\"SUCCESS\",\"startedAt\":\"2026-02-01T02:00:00Z\"}", apiToken).getStatus());
        assertEquals(HttpStatus.CREATED, browser.postJson("/api/ingest/" + name,
                "{\"status\":\"SUCCESS\",\"startedAt\":\"2026-02-01T02:00:00Z\"}", newToken).getStatus());
    }

    @Test
    @DisplayName("A manually recorded run appears at the top of the history with human units")
    void recordRunAppearsAtTop() {
        String name = "manual-runs-" + shortId();
        String detailPath = browser.post("/jobs", jobForm(name, "/srv/restic/manual")).getHeaders().get("Location");

        // The detail page greets an empty history with guidance instead of a blank table.
        HttpResponse<String> emptyHistory = browser.get(detailPath);
        assertTrue(emptyHistory.body().contains("No runs recorded yet"));

        browser.loadAndCaptureCsrf(detailPath);
        Map<String, String> run = new HashMap<>();
        run.put("status", "FAILED");
        run.put("startedAt", "2026-03-02T01:30");
        run.put("durationSeconds", "412");
        run.put("sizeMb", "700");
        run.put("message", "repository is already locked");
        HttpResponse<String> recorded = browser.post(detailPath + "/runs", run);
        assertEquals(HttpStatus.SEE_OTHER, recorded.getStatus());

        String html = browser.get(detailPath).body();
        assertTrue(html.contains("repository is already locked"));
        assertTrue(html.contains("700 MB"), "size must be rendered in human units");
        assertTrue(html.contains("6m 52s"), "duration must be rendered in human units");

        // A later run sorts above the earlier one.
        browser.loadAndCaptureCsrf(detailPath);
        run.put("startedAt", "2026-03-03T01:30");
        run.put("message", "newer run");
        assertEquals(HttpStatus.SEE_OTHER, browser.post(detailPath + "/runs", run).getStatus());
        String newestFirst = browser.get(detailPath).body();
        assertTrue(newestFirst.indexOf("newer run") < newestFirst.indexOf("repository is already locked"),
                "history must be newest-first");
    }

    @Test
    @DisplayName("A negative size re-renders the run form with an error and stores nothing")
    void negativeSizeIsRejected() {
        String name = "bad-run-" + shortId();
        String detailPath = browser.post("/jobs", jobForm(name, "/srv/restic/badrun")).getHeaders().get("Location");
        browser.loadAndCaptureCsrf(detailPath);

        Map<String, String> run = new HashMap<>();
        run.put("status", "SUCCESS");
        run.put("startedAt", "2026-03-02T01:30");
        run.put("durationSeconds", "12");
        run.put("sizeMb", "-3");
        run.put("message", "kept on error");
        HttpResponse<String> response = browser.post(detailPath + "/runs", run);

        assertEquals(HttpStatus.OK, response.getStatus());
        assertTrue(response.body().contains("Size must be 0 or more megabytes"));
        assertTrue(response.body().contains("value=\"kept on error\""), "entered values must survive the error");
        assertTrue(browser.get(detailPath).body().contains("No runs recorded yet"), "nothing may be stored");
    }

    @Test
    @DisplayName("Editing a job persists the new repository and stale-after hours")
    void editPersistsChanges() {
        String name = "editable-" + shortId();
        String detailPath = browser.post("/jobs", jobForm(name, "/srv/restic/before")).getHeaders().get("Location");
        String jobId = detailPath.substring(detailPath.lastIndexOf('/') + 1);

        HttpResponse<String> editForm = browser.loadAndCaptureCsrf("/jobs/" + jobId + "/edit");
        assertTrue(editForm.body().contains("value=\"/srv/restic/before\""), "the form must be pre-filled");

        Map<String, String> updated = jobForm(name, "/mnt/restic/after");
        updated.put("staleAfterHours", "72");
        assertEquals(HttpStatus.SEE_OTHER, browser.post("/jobs/" + jobId, updated).getStatus());

        String html = browser.get(detailPath).body();
        assertTrue(html.contains("/mnt/restic/after"));
        assertTrue(html.contains("stale after 72 hours"));
    }

    @Test
    @DisplayName("Deleting a job removes it and its runs")
    void deleteRemovesJobAndRuns() {
        String name = "disposable-" + shortId();
        String detailPath = browser.post("/jobs", jobForm(name, "/srv/restic/disposable")).getHeaders().get("Location");
        String jobId = detailPath.substring(detailPath.lastIndexOf('/') + 1);

        browser.loadAndCaptureCsrf(detailPath);
        Map<String, String> run = new HashMap<>();
        run.put("status", "SUCCESS");
        run.put("startedAt", "2026-03-02T01:30");
        run.put("durationSeconds", "5");
        run.put("sizeMb", "1");
        assertEquals(HttpStatus.SEE_OTHER, browser.post(detailPath + "/runs", run).getStatus());

        browser.loadAndCaptureCsrf("/jobs");
        assertEquals(HttpStatus.SEE_OTHER, browser.post("/jobs/" + jobId + "/delete", Map.of()).getStatus());

        assertEquals(HttpStatus.NOT_FOUND, browser.get("/jobs/" + jobId).getStatus());
        assertFalse(browser.get("/jobs").body().contains(name));
    }

    private Map<String, String> jobForm(String name, String repository) {
        Map<String, String> form = new HashMap<>();
        form.put("name", name);
        form.put("repository", repository);
        form.put("notes", "created by the integration test");
        form.put("staleAfterHours", "26");
        form.put("keepLast", "7");
        form.put("keepDaily", "14");
        form.put("keepWeekly", "8");
        form.put("keepMonthly", "12");
        form.put("snapshotCount", "0");
        return form;
    }

    private static String shortId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private static int countOccurrences(String haystack, String needle) {
        int count = 0;
        int index = haystack.indexOf(needle);
        while (index >= 0) {
            count++;
            index = haystack.indexOf(needle, index + needle.length());
        }
        return count;
    }
}
