package com.backupbeacon;

import io.micronaut.http.HttpRequest;
import io.micronaut.http.MutableHttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.MediaType;
import io.micronaut.http.client.BlockingHttpClient;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.cookie.Cookie;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * A tiny HTML-aware browser for the integration tests: it keeps the session cookie, grabs the CSRF
 * token out of rendered forms and posts url-encoded bodies exactly like a browser would.
 */
final class TestBrowser {

    static final String DEMO_EMAIL = "cenius@cenius.ai";
    static final String DEMO_PASSWORD = "cenius";

    private static final Pattern CSRF_FIELD = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"");
    private static final Pattern SESSION_COOKIE = Pattern.compile("bb_session=([^;]+)");

    private final BlockingHttpClient client;
    private String sessionId;
    private String csrfToken;

    TestBrowser(HttpClient httpClient) {
        this.client = httpClient.toBlocking();
    }

    HttpResponse<String> get(String path) {
        return send(request(HttpRequest.GET(path)));
    }

    HttpResponse<String> post(String path, Map<String, String> fields) {
        Map<String, String> body = new LinkedHashMap<>(fields);
        if (csrfToken != null && !body.containsKey("_csrf")) {
            body.put("_csrf", csrfToken);
        }
        return send(request(HttpRequest.POST(path, formEncode(body))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED_TYPE)));
    }

    HttpResponse<String> postJson(String path, String json, String apiToken) {
        MutableHttpRequest<?> request = HttpRequest.POST(path, json).contentType(MediaType.APPLICATION_JSON_TYPE);
        if (apiToken != null) {
            request = request.header("X-Api-Token", apiToken);
        }
        return send(request);
    }

    @SuppressWarnings("unchecked")
    private HttpResponse<String> send(MutableHttpRequest<?> request) {
        try {
            return client.exchange(request, String.class);
        } catch (HttpClientResponseException errorResponse) {
            return (HttpResponse<String>) errorResponse.getResponse();
        }
    }

    /** Signs in as the seeded operator and remembers the session cookie. */
    HttpResponse<String> login() {
        return login(DEMO_EMAIL, DEMO_PASSWORD);
    }

    HttpResponse<String> login(String identifier, String password) {
        HttpResponse<String> response = post("/login", Map.of("email", identifier, "password", password));
        response.getHeaders().get("Set-Cookie", String.class).ifPresent(header -> {
            Matcher matcher = SESSION_COOKIE.matcher(header);
            if (matcher.find()) {
                sessionId = matcher.group(1);
            }
        });
        return response;
    }

    void logout() {
        post("/logout", Map.of());
        sessionId = null;
        csrfToken = null;
    }

    boolean hasSession() {
        return sessionId != null;
    }

    /** Loads a page and remembers its CSRF token so later POSTs succeed. */
    HttpResponse<String> loadAndCaptureCsrf(String path) {
        HttpResponse<String> response = get(path);
        captureCsrf(response.body());
        return response;
    }

    void captureCsrf(String html) {
        if (html == null) {
            return;
        }
        Matcher matcher = CSRF_FIELD.matcher(html);
        if (matcher.find()) {
            csrfToken = matcher.group(1);
        }
    }

    String csrfToken() {
        return csrfToken;
    }

    private MutableHttpRequest<?> request(MutableHttpRequest<?> request) {
        if (sessionId == null) {
            return request;
        }
        return request.cookie(Cookie.of("bb_session", sessionId));
    }

    private static String formEncode(Map<String, String> fields) {
        return fields.entrySet().stream()
                .map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue() == null ? "" : entry.getValue()))
                .collect(Collectors.joining("&"));
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
