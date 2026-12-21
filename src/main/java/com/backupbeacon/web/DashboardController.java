package com.backupbeacon.web;

import com.backupbeacon.model.BackupJob;
import com.backupbeacon.repository.BackupJobRepository;
import com.backupbeacon.repository.BackupRunRepository;
import com.backupbeacon.security.AppSession;
import com.backupbeacon.security.AuthService;
import com.backupbeacon.security.DemoCredentials;
import com.backupbeacon.security.SessionResolver;
import com.backupbeacon.service.HealthService;
import com.backupbeacon.service.JobService;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.MediaType;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Produces;
import io.micronaut.views.ModelAndView;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The front door. A signed-in operator gets the health dashboard; a visitor without a session gets the
 * public product page, which explains what Backupbeacon watches and links to the sign-in card.
 */
@Controller
public class DashboardController {

    private final JobService jobService;
    private final HealthService healthService;
    private final SessionResolver sessionResolver;
    private final PageModels pageModels;
    private final ViewSupport viewSupport;
    private final BackupJobRepository jobRepository;
    private final BackupRunRepository runRepository;
    private final AuthService authService;

    public DashboardController(JobService jobService, HealthService healthService,
                               SessionResolver sessionResolver, PageModels pageModels,
                               ViewSupport viewSupport, BackupJobRepository jobRepository,
                               BackupRunRepository runRepository, AuthService authService) {
        this.jobService = jobService;
        this.healthService = healthService;
        this.sessionResolver = sessionResolver;
        this.pageModels = pageModels;
        this.viewSupport = viewSupport;
        this.jobRepository = jobRepository;
        this.runRepository = runRepository;
        this.authService = authService;
    }

    @Get("/")
    @Produces(MediaType.TEXT_HTML)
    public HttpResponse<?> index(HttpRequest<?> request) {
        Optional<AppSession> session = sessionResolver.current(request);
        if (session.isEmpty()) {
            return HttpResponse.ok(new ModelAndView<>("landing", landingModel()));
        }

        AppSession activeSession = session.get();
        Instant now = Instant.now();
        List<BackupJob> jobs = jobService.findAll();
        Map<String, Object> model = pageModels.base(activeSession, "dashboard", "Dashboard · Backupbeacon");
        model.put("dashboard", healthService.dashboard(jobs, now));
        return HttpResponse.ok(new ModelAndView<>("dashboard", model));
    }

    /** Some tools probe for an index document; serve the same front door. */
    @Get("/index.html")
    @Produces(MediaType.TEXT_HTML)
    public HttpResponse<?> indexDocument(HttpRequest<?> request) {
        return index(request);
    }

    @Get("/health")
    @Produces(MediaType.TEXT_PLAIN)
    public String health() {
        return "ok";
    }

    /** Model for the public landing page: real counts, no repository names, and the demo hint. */
    private Map<String, Object> landingModel() {
        long jobs = jobRepository.count();
        Map<String, Object> model = new LinkedHashMap<>();
        model.put("pageTitle", "Backupbeacon · self-hosted backup health for restic and Borg");
        model.put("jobCount", jobs);
        model.put("runCount", runRepository.count());
        model.put("demoEnabled", authService.isDemoCredentialActive());
        model.put("demoEmail", authService.getAdminEmail());
        model.put("demoPassword", DemoCredentials.PASSWORD);
        return model;
    }
}
