package com.backupbeacon.web;

import com.backupbeacon.security.AppSession;
import com.backupbeacon.security.AuthService;
import com.backupbeacon.security.CsrfGuard;
import com.backupbeacon.security.DemoCredentials;
import com.backupbeacon.security.SessionResolver;
import com.backupbeacon.security.SessionStore;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.MediaType;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Consumes;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.Produces;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.http.cookie.Cookie;
import io.micronaut.http.cookie.SameSite;
import io.micronaut.views.ModelAndView;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

/** Sign in and sign out for the single operator account. */
@Controller
public class AuthController {

    private final AuthService authService;
    private final SessionStore sessionStore;
    private final SessionResolver sessionResolver;
    private final CsrfGuard csrfGuard;

    public AuthController(AuthService authService, SessionStore sessionStore,
                          SessionResolver sessionResolver, CsrfGuard csrfGuard) {
        this.authService = authService;
        this.sessionStore = sessionStore;
        this.sessionResolver = sessionResolver;
        this.csrfGuard = csrfGuard;
    }

    @Get("/login")
    @Produces(MediaType.TEXT_HTML)
    public HttpResponse<?> loginPage(@Nullable @QueryValue("next") String next, HttpRequest<?> request) {
        if (sessionResolver.current(request).isPresent()) {
            return HttpResponse.seeOther(URI.create("/"));
        }
        Map<String, Object> model = new LinkedHashMap<>();
        model.put("identifier", authService.getAdminEmail());
        model.put("error", null);
        model.put("next", safeNext(next));
        model.put("demoEmail", authService.getAdminEmail());
        model.put("demoPassword", DemoCredentials.PASSWORD);
        model.put("demoEnabled", authService.isDemoCredentialActive());
        return HttpResponse.ok(new ModelAndView<>("login", model));
    }

    @Post("/login")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Produces(MediaType.TEXT_HTML)
    public HttpResponse<?> login(@Nullable @Body String rawBody) {
        Map<String, String> fields = FormFields.parse(rawBody);
        String identifier = FormFields.value(fields, "email");
        String password = fields.getOrDefault("password", "");
        String next = safeNext(FormFields.value(fields, "next"));

        if (!authService.verify(identifier, password)) {
            Map<String, Object> model = new LinkedHashMap<>();
            model.put("identifier", identifier);
            model.put("error", "Invalid username or password");
            model.put("next", next);
            model.put("demoEmail", authService.getAdminEmail());
            model.put("demoPassword", DemoCredentials.PASSWORD);
            model.put("demoEnabled", authService.isDemoCredentialActive());
            return HttpResponse.ok(new ModelAndView<>("login", model));
        }

        AppSession session = sessionStore.create();
        Cookie cookie = Cookie.of(SessionStore.COOKIE_NAME, session.getId())
                .path("/")
                .httpOnly(true)
                .sameSite(SameSite.Lax)
                .maxAge(sessionStore.getTtl());
        return HttpResponse.seeOther(URI.create(next.isEmpty() ? "/" : next)).cookie(cookie);
    }

    @Post("/logout")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    public HttpResponse<?> logout(@Nullable @Body String rawBody, HttpRequest<?> request) {
        AppSession session = sessionResolver.current(request).orElse(null);
        if (session != null) {
            Map<String, String> fields = FormFields.parse(rawBody);
            if (!csrfGuard.isValid(session, fields.get("_csrf"))) {
                throw new CsrfFailureException();
            }
            sessionStore.invalidate(session.getId());
        }
        Cookie expired = Cookie.of(SessionStore.COOKIE_NAME, "")
                .path("/")
                .httpOnly(true)
                .sameSite(SameSite.Lax)
                .maxAge(0);
        return HttpResponse.seeOther(URI.create("/login")).cookie(expired);
    }

    /** Only same-site absolute paths are accepted as a post-login destination. */
    private String safeNext(String next) {
        if (next == null || next.isBlank()) {
            return "";
        }
        String candidate = next.trim();
        if (!candidate.startsWith("/") || candidate.startsWith("//") || candidate.startsWith("/login")) {
            return "";
        }
        return candidate;
    }
}
