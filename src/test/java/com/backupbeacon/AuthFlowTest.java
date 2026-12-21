package com.backupbeacon;

import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F1 — the single-operator sign-in wall: guard, one error message, session cookie, logout. */
@MicronautTest
class AuthFlowTest {

    @Inject
    @Client("/")
    HttpClient httpClient;

    @Test
    @DisplayName("Every page redirects to /login when there is no session")
    void anonymousRequestsAreRedirected() {
        TestBrowser browser = new TestBrowser(httpClient);

        for (String path : new String[]{"/jobs", "/jobs/new", "/jobs/1", "/jobs/1/edit"}) {
            HttpResponse<String> response = browser.get(path);
            assertEquals(HttpStatus.SEE_OTHER, response.getStatus(), path + " should redirect");
            String location = response.getHeaders().get("Location");
            assertTrue(location.startsWith("/login"), path + " should redirect to the login page, was " + location);
        }
    }

    @Test
    @DisplayName("The public landing page answers 200 with HTML, no session needed")
    void landingPageIsPublicHtml() {
        TestBrowser browser = new TestBrowser(httpClient);
        HttpResponse<String> response = browser.get("/");

        assertEquals(HttpStatus.OK, response.getStatus());
        assertTrue(response.getHeaders().get("Content-Type").startsWith("text/html"));
        String html = response.body();
        assertTrue(html.contains("Backupbeacon"));
        assertTrue(html.contains("href=\"/login\""));
        assertTrue(html.contains("repositories monitored"));
    }

    @Test
    @DisplayName("The login page shows the demo credential and its fields")
    void loginPageShowsDemoCredential() {
        TestBrowser browser = new TestBrowser(httpClient);
        HttpResponse<String> response = browser.get("/login");

        assertEquals(HttpStatus.OK, response.getStatus());
        String html = response.body();
        assertTrue(html.contains("Demo:"));
        assertTrue(html.contains("cenius@cenius.ai"));
        assertTrue(html.contains("name=\"email\""));
        assertTrue(html.contains("name=\"password\""));
    }

    @Test
    @DisplayName("A wrong password re-renders the form with one non-enumerating error")
    void wrongPasswordIsRejected() {
        TestBrowser browser = new TestBrowser(httpClient);
        HttpResponse<String> response = browser.login(TestBrowser.DEMO_EMAIL, "definitely-wrong");

        assertEquals(HttpStatus.OK, response.getStatus());
        assertTrue(response.body().contains("Invalid username or password"));
        assertFalse(browser.hasSession(), "no session cookie may be issued for a failed sign-in");
        assertEquals(HttpStatus.SEE_OTHER, browser.get("/jobs").getStatus(), "still locked out");
    }

    @Test
    @DisplayName("An unknown username produces exactly the same error message")
    void unknownUserIsIndistinguishable() {
        TestBrowser browser = new TestBrowser(httpClient);
        HttpResponse<String> response = browser.login("nobody@example.com", TestBrowser.DEMO_PASSWORD);

        assertEquals(HttpStatus.OK, response.getStatus());
        assertTrue(response.body().contains("Invalid username or password"));
        assertFalse(response.body().contains("Unknown user"));
    }

    @Test
    @DisplayName("The seeded demo credential signs in, sets a cookie and lands on the dashboard")
    void demoCredentialSignsIn() {
        TestBrowser browser = new TestBrowser(httpClient);
        HttpResponse<String> login = browser.login();

        assertEquals(HttpStatus.SEE_OTHER, login.getStatus());
        assertEquals("/", login.getHeaders().get("Location"));
        String setCookie = login.getHeaders().get("Set-Cookie");
        assertTrue(setCookie.startsWith("bb_session="), "session cookie expected, got " + setCookie);
        assertTrue(setCookie.contains("HTTPOnly"), "session cookie must be HttpOnly");
        assertTrue(browser.hasSession());

        HttpResponse<String> dashboard = browser.get("/");
        assertEquals(HttpStatus.OK, dashboard.getStatus());
        assertTrue(dashboard.body().contains("Backup health"));
        assertTrue(dashboard.body().contains("Recent activity"));
    }

    @Test
    @DisplayName("The username form of the credential works as well as the email form")
    void usernameAlsoSignsIn() {
        TestBrowser browser = new TestBrowser(httpClient);
        assertEquals(HttpStatus.SEE_OTHER, browser.login("cenius", TestBrowser.DEMO_PASSWORD).getStatus());
        assertEquals(HttpStatus.OK, browser.get("/jobs").getStatus());
    }

    @Test
    @DisplayName("Logout invalidates the session server-side")
    void logoutInvalidatesSession() {
        TestBrowser browser = new TestBrowser(httpClient);
        browser.login();
        browser.loadAndCaptureCsrf("/");

        HttpResponse<String> logout = browser.post("/logout", Map.of());
        assertEquals(HttpStatus.SEE_OTHER, logout.getStatus());
        assertEquals("/login", logout.getHeaders().get("Location"));

        HttpResponse<String> afterwards = browser.get("/jobs");
        assertEquals(HttpStatus.SEE_OTHER, afterwards.getStatus());
        assertTrue(afterwards.getHeaders().get("Location").startsWith("/login"));
    }

    @Test
    @DisplayName("A state-changing form post without a CSRF token is refused")
    void csrfTokenIsRequired() {
        TestBrowser browser = new TestBrowser(httpClient);
        browser.login();

        HttpResponse<String> response = browser.post("/jobs/1/runs", Map.of("_csrf", "bogus", "status", "SUCCESS"));
        assertEquals(HttpStatus.FORBIDDEN, response.getStatus());
    }

    @Test
    @DisplayName("Security headers are present on HTML responses")
    void securityHeadersAreSet() {
        TestBrowser browser = new TestBrowser(httpClient);
        HttpResponse<String> response = browser.get("/login");

        assertEquals("nosniff", response.getHeaders().get("X-Content-Type-Options"));
        assertEquals("DENY", response.getHeaders().get("X-Frame-Options"));
        assertTrue(response.getHeaders().get("Content-Security-Policy").contains("script-src 'self'"));
    }
}
