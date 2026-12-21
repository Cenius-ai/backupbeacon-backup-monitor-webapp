package com.backupbeacon.security;

import io.micronaut.http.HttpRequest;
import io.micronaut.http.cookie.Cookie;
import jakarta.inject.Singleton;

import java.util.Optional;

/** Reads the operator session out of the request cookie. */
@Singleton
public class SessionResolver {

    private final SessionStore sessionStore;

    public SessionResolver(SessionStore sessionStore) {
        this.sessionStore = sessionStore;
    }

    public Optional<AppSession> current(HttpRequest<?> request) {
        return request.getCookies()
                .findCookie(SessionStore.COOKIE_NAME)
                .map(Cookie::getValue)
                .flatMap(sessionStore::touch);
    }

    public Optional<String> currentId(HttpRequest<?> request) {
        return request.getCookies().findCookie(SessionStore.COOKIE_NAME).map(Cookie::getValue);
    }
}
