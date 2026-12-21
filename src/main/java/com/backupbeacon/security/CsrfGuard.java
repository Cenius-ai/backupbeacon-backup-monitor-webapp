package com.backupbeacon.security;

import jakarta.inject.Singleton;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Double-checks the per-session CSRF token carried by every state-changing form. */
@Singleton
public class CsrfGuard {

    public boolean isValid(AppSession session, String submittedToken) {
        if (session == null || submittedToken == null || submittedToken.isBlank()) {
            return false;
        }
        return MessageDigest.isEqual(
                session.getCsrfToken().getBytes(StandardCharsets.UTF_8),
                submittedToken.getBytes(StandardCharsets.UTF_8));
    }
}
