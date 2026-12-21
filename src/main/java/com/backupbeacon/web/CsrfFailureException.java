package com.backupbeacon.web;

/** Raised when a state-changing form arrives without a valid CSRF token. */
public class CsrfFailureException extends RuntimeException {

    public CsrfFailureException() {
        super("Missing or invalid CSRF token");
    }
}
