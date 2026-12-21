package com.backupbeacon.web;

import com.backupbeacon.security.AppSession;
import com.backupbeacon.security.AuthService;
import jakarta.inject.Singleton;

import java.util.LinkedHashMap;
import java.util.Map;

/** Builds the model attributes every authenticated page needs (CSRF token, nav state, identity, title). */
@Singleton
public class PageModels {

    private final AuthService authService;

    public PageModels(AuthService authService) {
        this.authService = authService;
    }

    public Map<String, Object> base(AppSession session, String activeNav, String pageTitle) {
        Map<String, Object> model = new LinkedHashMap<>();
        model.put("csrfToken", session.getCsrfToken());
        model.put("active", activeNav);
        model.put("pageTitle", pageTitle);
        model.put("adminEmail", authService.getAdminEmail());
        return model;
    }
}
