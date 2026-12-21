package com.backupbeacon.security;

import jakarta.inject.Singleton;
import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;

/**
 * Verifies the operator credential. The identifier may be either the configured username or the
 * configured email so wrapper scripts and humans can both sign in with what they remember.
 */
@Singleton
public class AuthService {

    private static final Logger LOG = LoggerFactory.getLogger(AuthService.class);

    private final AdminCredentials credentials;

    public AuthService(AdminCredentials credentials) {
        this.credentials = credentials;
    }

    public boolean verify(String identifier, String password) {
        if (identifier == null || password == null || password.isEmpty()) {
            return false;
        }
        String candidate = identifier.trim().toLowerCase(Locale.ROOT);
        boolean identityMatches = candidate.equals(credentials.getUsername().toLowerCase(Locale.ROOT))
                || candidate.equals(credentials.getEmail().toLowerCase(Locale.ROOT));
        if (!identityMatches) {
            return false;
        }
        try {
            return BCrypt.checkpw(password, credentials.getPasswordHash());
        } catch (IllegalArgumentException malformedHash) {
            LOG.error("app.admin.password-hash is not a valid bcrypt hash — sign-in is disabled", malformedHash);
            return false;
        }
    }

    public String getAdminEmail() {
        return credentials.getEmail();
    }

    public String getAdminUsername() {
        return credentials.getUsername();
    }

    public boolean isDemoCredentialActive() {
        return credentials.isUsingDemoHash();
    }
}
