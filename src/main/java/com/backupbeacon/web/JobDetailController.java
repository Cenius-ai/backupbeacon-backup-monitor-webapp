package com.backupbeacon.web;

import com.backupbeacon.model.BackupJob;
import com.backupbeacon.security.AppSession;
import com.backupbeacon.service.Formats;
import com.backupbeacon.service.JobDetailService;
import com.backupbeacon.service.JobService;
import com.backupbeacon.service.RunService;
import io.micronaut.context.annotation.Value;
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
import io.micronaut.views.ModelAndView;

import java.net.URI;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/** Job detail: health header, retention block, ingest token panel, run history and manual entry. */
@Controller
public class JobDetailController {

    private final JobService jobService;
    private final JobDetailService jobDetailService;
    private final RunService runService;
    private final ViewSupport viewSupport;
    private final PageModels pageModels;
    private final String configuredBaseUrl;

    public JobDetailController(JobService jobService, JobDetailService jobDetailService,
                               RunService runService, ViewSupport viewSupport, PageModels pageModels,
                               @Value("${app.base-url:}") String configuredBaseUrl) {
        this.jobService = jobService;
        this.jobDetailService = jobDetailService;
        this.runService = runService;
        this.viewSupport = viewSupport;
        this.pageModels = pageModels;
        this.configuredBaseUrl = configuredBaseUrl == null ? "" : configuredBaseUrl.trim();
    }

    @Get("/jobs/{id}")
    @Produces(MediaType.TEXT_HTML)
    public HttpResponse<?> detail(String id, HttpRequest<?> request) {
        AppSession session = viewSupport.requireSession(request);
        long jobId = viewSupport.parseId(id);
        return renderDetail(session, jobId, defaultRunForm(), Map.of(), baseUrl(request));
    }

    @Post("/jobs/{id}/runs")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Produces(MediaType.TEXT_HTML)
    public HttpResponse<?> recordRun(String id, @Nullable @Body String rawBody, HttpRequest<?> request) {
        AppSession session = viewSupport.requireSession(request);
        long jobId = viewSupport.parseId(id);
        Map<String, String> fields = FormFields.parse(rawBody);
        viewSupport.requireCsrf(session, fields);

        RunForm form = readRunForm(fields);
        try {
            runService.recordManually(jobId, form, Instant.now());
        } catch (RunService.InvalidRunException invalid) {
            return renderDetail(session, jobId, form, invalid.getFieldErrors(), baseUrl(request));
        }
        return HttpResponse.seeOther(URI.create("/jobs/" + jobId));
    }

    @Post("/jobs/{id}/token/rotate")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Produces(MediaType.TEXT_HTML)
    public HttpResponse<?> rotateToken(String id, @Nullable @Body String rawBody, HttpRequest<?> request) {
        AppSession session = viewSupport.requireSession(request);
        long jobId = viewSupport.parseId(id);
        Map<String, String> fields = FormFields.parse(rawBody);
        viewSupport.requireCsrf(session, fields);
        String token = jobService.rotateToken(jobId);
        session.stashApiToken(jobId, token);
        return HttpResponse.seeOther(URI.create("/jobs/" + jobId));
    }

    private HttpResponse<?> renderDetail(AppSession session, long jobId, RunForm runForm,
                                         Map<String, String> runErrors, String baseUrl) {
        BackupJob job = jobService.findById(jobId)
                .orElseThrow(() -> new ViewSupport.NotFoundException("Job not found"));
        Optional<String> pendingToken = session.takeApiToken(jobId);
        JobDetailView view = jobDetailService.view(job, pendingToken.orElse(null), baseUrl, Instant.now());

        Map<String, Object> model = pageModels.base(session, "jobs", "Job detail · Backupbeacon");
        model.put("job", view);
        model.put("runForm", runForm);
        model.put("hasRunErrors", !runErrors.isEmpty());
        model.put("errorStatus", runErrors.get("status"));
        model.put("errorStartedAt", runErrors.get("startedAt"));
        model.put("errorDuration", runErrors.get("durationSeconds"));
        model.put("errorSize", runErrors.get("sizeMb"));
        model.put("errorMessage", runErrors.get("message"));
        return HttpResponse.ok(new ModelAndView<>("jobs/detail", model));
    }

    private RunForm defaultRunForm() {
        RunForm form = new RunForm();
        form.setStatus("SUCCESS");
        form.setStartedAt(Formats.dateTimeLocalValue(Instant.now()));
        form.setDurationSeconds("");
        form.setSizeMb("");
        form.setMessage("");
        return form;
    }

    private RunForm readRunForm(Map<String, String> fields) {
        RunForm form = new RunForm();
        form.setStatus(FormFields.value(fields, "status"));
        form.setStartedAt(FormFields.value(fields, "startedAt"));
        form.setDurationSeconds(FormFields.value(fields, "durationSeconds"));
        form.setSizeMb(FormFields.value(fields, "sizeMb"));
        form.setMessage(fields.getOrDefault("message", ""));
        return form;
    }

    /**
     * Absolute origin used in the copy-ready ingest snippet.
     *
     * <p>The APP_BASE_URL environment variable wins when it is set (split deploys, reverse proxies,
     * custom domains); otherwise the request Host header is used, and http://localhost:8080 is only the
     * last-resort default for local development.
     */
    private String baseUrl(HttpRequest<?> request) {
        if (!configuredBaseUrl.isEmpty()) {
            return configuredBaseUrl.endsWith("/")
                    ? configuredBaseUrl.substring(0, configuredBaseUrl.length() - 1)
                    : configuredBaseUrl;
        }
        String host = request.getHeaders().get("Host", String.class)
                .orElse("localhost:8080");
        return "http://" + host;
    }
}
