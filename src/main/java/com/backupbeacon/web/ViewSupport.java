package com.backupbeacon.web;

import com.backupbeacon.security.AppSession;
import com.backupbeacon.security.SessionResolver;
import io.micronaut.http.HttpRequest;
import jakarta.inject.Singleton;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

/**
 * Shared helpers for the HTML controllers: session lookup, CSRF checking and path-id parsing.
 *
 * <p>Every state-changing handler calls {@link #requireCsrf} before touching data, so a form post
 * from another origin cannot mutate anything even with a valid session cookie.
 */
@Singleton
public class ViewSupport {

    private final SessionResolver sessionResolver;

    public ViewSupport(SessionResolver sessionResolver) {
        this.sessionResolver = sessionResolver;
    }

    public AppSession requireSession(HttpRequest<?> request) {
        return sessionResolver.current(request).orElseThrow(MissingSessionException::new);
    }

    public void requireCsrf(AppSession session, Map<String, String> fields) {
        String submitted = fields.get("_csrf");
        if (submitted == null || !MessageDigest.isEqual(
                session.getCsrfToken().getBytes(StandardCharsets.UTF_8),
                submitted.getBytes(StandardCharsets.UTF_8))) {
            throw new CsrfFailureException();
        }
    }

    public long parseId(String rawId) {
        try {
            return Long.parseLong(rawId);
        } catch (NumberFormatException notANumber) {
            throw new NotFoundException("Job " + rawId + " does not exist");
        }
    }

    /** The caller had no valid session; the request gate normally catches this first. */
    public static class MissingSessionException extends RuntimeException {
        public MissingSessionException() {
            super("No active session");
        }
    }

    /** A requested record does not exist. */
    public static class NotFoundException extends RuntimeException {
        public NotFoundException(String message) {
            super(message);
        }
    }
}
