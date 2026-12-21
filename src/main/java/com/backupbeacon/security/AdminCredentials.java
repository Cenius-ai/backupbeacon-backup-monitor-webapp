package com.backupbeacon.security;

import io.micronaut.context.annotation.ConfigurationProperties;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Singleton;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The single operator account. A self-hosted install has exactly one admin, so the credential is
 * configuration rather than a user table: no signup, no password reset, no second role.
 *
 * <p>The password is stored as a BCrypt hash; the plaintext never appears in the application or the
 * database. When no hash is configured the published demo hash is used so a fresh checkout can sign in.
 */
@Singleton
@ConfigurationProperties("app.admin")
public class AdminCredentials {

    private static final Logger LOG = LoggerFactory.getLogger(AdminCredentials.class);

    private String username = DemoCredentials.USERNAME;
    private String email = DemoCredentials.EMAIL;
    private String passwordHash = "";

    public String getUsername() {
        return isBlank(username) ? DemoCredentials.USERNAME : username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return isBlank(email) ? DemoCredentials.EMAIL : email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    @PostConstruct
    void reportMissingHash() {
        if (isBlank(passwordHash)) {
            LOG.warn("app.admin.password-hash is not set — using the published demo credential "
                    + "(cenius@cenius.ai). Set ADMIN_PASSWORD_HASH for anything beyond a demo.");
        }
    }

    public String getPasswordHash() {
        return isBlank(passwordHash) ? DemoCredentials.PASSWORD_HASH : passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    /** True while the published demo hash is in use, so the login card can show the demo hint. */
    public boolean isUsingDemoHash() {
        return isBlank(passwordHash);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
