package com.backupbeacon.security;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.HttpMethod;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.MutableHttpResponse;
import io.micronaut.http.annotation.ServerFilter;
import io.micronaut.http.annotation.RequestFilter;
import io.micronaut.http.annotation.ResponseFilter;
import jakarta.inject.Singleton;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Deny-by-default gate for every page plus the response security headers.
 *
 * <p>Only the sign-in form, the static assets, the health probe and the token-authenticated ingest
 * endpoint are reachable without a session. Everything else redirects to /login and remembers where
 * the operator was heading.
 */
@ServerFilter(ServerFilter.MATCH_ALL_PATTERN)
@Singleton
public class SecurityFilter {

    private static final String LOGIN_PATH = "/login";

    private final SessionResolver sessionResolver;

    public SecurityFilter(SessionResolver sessionResolver) {
        this.sessionResolver = sessionResolver;
    }

    @RequestFilter
    @Nullable
    public HttpResponse<?> requireSession(HttpRequest<?> request) {
        if (isPublic(request.getPath())) {
            return null;
        }
        Optional<AppSession> session = sessionResolver.current(request);
        if (session.isEmpty()) {
            return redirectToLogin(request);
        }
        return null;
    }

    @ResponseFilter
    public void secure(MutableHttpResponse<?> response) {
        response.header("X-Content-Type-Options", "nosniff");
        response.header("X-Frame-Options", "DENY");
        response.header("Referrer-Policy", "strict-origin-when-cross-origin");
        response.header("Permissions-Policy", "geolocation=(), microphone=(), camera=()");
        response.header("Content-Security-Policy",
                "default-src 'self'; img-src 'self' data:; style-src 'self' 'unsafe-inline'; "
                        + "script-src 'self'; font-src 'self'; form-action 'self'; "
                        + "base-uri 'none'; frame-ancestors 'none'; object-src 'none'");
    }

    private boolean isPublic(String path) {
        return LOGIN_PATH.equals(path)
                || "/".equals(path)
                || "/index.html".equals(path)
                || "/health".equals(path)
                || "/favicon.ico".equals(path)
                || path.startsWith("/static/")
                || path.startsWith("/api/ingest/");
    }

    private HttpResponse<?> redirectToLogin(HttpRequest<?> request) {
        if (request.getMethod() == HttpMethod.GET) {
            String target = request.getPath();
            String query = request.getUri().getRawQuery();
            if (query != null && !query.isBlank()) {
                target = target + "?" + query;
            }
            if (!LOGIN_PATH.equals(target)) {
                return HttpResponse.seeOther(URI.create(LOGIN_PATH + "?next=" + encode(target)));
            }
        }
        return HttpResponse.seeOther(URI.create(LOGIN_PATH));
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
