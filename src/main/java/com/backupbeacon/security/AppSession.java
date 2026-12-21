package com.backupbeacon.security;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side session state. The cookie only carries an opaque random id; everything that matters
 * (CSRF token, one-time API tokens waiting to be displayed) lives here and dies with the session.
 */
public class AppSession {

    private final String id;
    private final String csrfToken;
    private final Instant createdAt;
    private final Map<Long, String> pendingApiTokens = new ConcurrentHashMap<>();
    private volatile Instant lastSeenAt;

    AppSession(String id, String csrfToken, Instant createdAt, Instant lastSeenAt) {
        this.id = id;
        this.csrfToken = csrfToken;
        this.createdAt = createdAt;
        this.lastSeenAt = lastSeenAt;
    }

    public String getId() {
        return id;
    }

    public String getCsrfToken() {
        return csrfToken;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLastSeenAt() {
        return lastSeenAt;
    }

    void markSeen(Instant now) {
        this.lastSeenAt = now;
    }

    /** Remembers a freshly minted API token so the detail page can show it exactly once. */
    public void stashApiToken(long jobId, String plaintextToken) {
        pendingApiTokens.put(jobId, plaintextToken);
    }

    /** Returns and forgets the pending token for a job — a token is never rendered twice. */
    public Optional<String> takeApiToken(long jobId) {
        return Optional.ofNullable(pendingApiTokens.remove(jobId));
    }
}
