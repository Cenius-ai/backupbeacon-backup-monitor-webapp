package com.backupbeacon;

import com.backupbeacon.seed.SeedData;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F4/F7 — the empty installation stays friendly, and the demo data comes back afterwards. */
@MicronautTest
class EmptyStateTest {

    private static final Pattern JOB_LINK = Pattern.compile("href=\"/jobs/(\\d+)\"");

    @Inject
    @Client("/")
    HttpClient httpClient;

    @Inject
    SeedData seedData;

    private TestBrowser browser;

    @BeforeEach
    void signIn() {
        browser = new TestBrowser(httpClient);
        browser.login();
    }

    @Test
    @DisplayName("Deleting every job leaves an empty state that invites the first job")
    void emptyStatesInviteTheFirstJob() {
        List<String> jobIds = jobIdsOnListPage();
        assertTrue(jobIds.size() >= 5, "the demo data should be present before this test");

        try {
            for (String id : jobIds) {
                browser.loadAndCaptureCsrf("/jobs");
                HttpResponse<String> deleted = browser.post("/jobs/" + id + "/delete", Map.of());
                assertEquals(HttpStatus.SEE_OTHER, deleted.getStatus(), "delete of job " + id);
            }

            String jobsPage = browser.get("/jobs").body();
            assertTrue(jobsPage.contains("No backup jobs yet"));
            assertTrue(jobsPage.contains("Add your first backup job"));

            String dashboard = browser.get("/").body();
            assertTrue(dashboard.contains("No backup jobs yet"));
            assertTrue(dashboard.contains("Add your first backup job"));
            assertTrue(browser.get("/jobs/new").body().contains("New backup job"));
        } finally {
            // Restore the demo fleet so the rest of the suite (and a manual check) still has data.
            seedData.seedIfEmpty();
        }
    }

    private List<String> jobIdsOnListPage() {
        String html = browser.get("/jobs").body();
        List<String> ids = new ArrayList<>();
        Matcher matcher = JOB_LINK.matcher(html);
        while (matcher.find()) {
            if (!ids.contains(matcher.group(1))) {
                ids.add(matcher.group(1));
            }
        }
        return ids;
    }
}
