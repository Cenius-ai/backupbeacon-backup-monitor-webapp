package com.backupbeacon.security;

/**
 * The published demo credential. It is a bcrypt hash of the password {@code cenius} (cost 12) and is
 * only used as the fallback when {@code app.admin.password-hash} / {@code ADMIN_PASSWORD_HASH} is not
 * configured, so a fresh checkout always has a working sign-in.
 */
public final class DemoCredentials {

    public static final String EMAIL = "cenius@cenius.ai";
    public static final String USERNAME = "cenius";
    public static final String PASSWORD = "cenius";
    public static final String PASSWORD_HASH = "$2a$12$98h928uIFfX5CJdMJ4fts.oSRZjttA8SwSJfDUHJ3b6IbREWXsnMu";

    private DemoCredentials() {
    }
}
