package com.backupbeacon.security;

import io.micronaut.context.annotation.Value;
import jakarta.inject.Singleton;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory session store for the single-admin console. Sessions are opaque, random and expire after
 * a configurable idle-free lifetime; a restart simply invalidates every session.
 */
@Singleton
public class SessionStore {

    public static final String COOKIE_NAME = "bb_session";

    private static final SecureRandom RANDOM = new SecureRandom();

    private final Map<String, AppSession> sessions = new ConcurrentHashMap<>();
    private final Duration ttl;

    public SessionStore(@Value("${app.session.ttl-hours:12}") int ttlHours) {
        this.ttl = Duration.ofHours(Math.max(1, ttlHours));
    }

    public AppSession create() {
        Instant now = Instant.now();
        AppSession session = new AppSession(randomId(), randomId(), now, now);
        sessions.put(session.getId(), session);
        pruneExpired(now);
        return session;
    }

    public Optional<AppSession> touch(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return Optional.empty();
        }
        AppSession session = sessions.get(sessionId);
        if (session == null) {
            return Optional.empty();
        }
        Instant now = Instant.now();
        if (session.getLastSeenAt().plus(ttl).isBefore(now)) {
            sessions.remove(sessionId);
            return Optional.empty();
        }
        session.markSeen(now);
        return Optional.of(session);
    }

    public void invalidate(String sessionId) {
        if (sessionId != null) {
            sessions.remove(sessionId);
        }
    }

    public Duration getTtl() {
        return ttl;
    }

    private void pruneExpired(Instant now) {
        sessions.values().removeIf(session -> session.getLastSeenAt().plus(ttl).isBefore(now));
    }

    private String randomId() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
