package com.backupbeacon.web;

import com.backupbeacon.model.BackupJob;
import com.backupbeacon.security.AppSession;
import com.backupbeacon.service.HealthService;
import com.backupbeacon.service.JobService;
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
import java.util.List;
import java.util.Map;

/** Job list, creation, editing and deletion. */
@Controller
public class JobController {

    private final JobService jobService;
    private final HealthService healthService;
    private final ViewSupport viewSupport;
    private final PageModels pageModels;

    public JobController(JobService jobService, HealthService healthService,
                         ViewSupport viewSupport, PageModels pageModels) {
        this.jobService = jobService;
        this.healthService = healthService;
        this.viewSupport = viewSupport;
        this.pageModels = pageModels;
    }

    @Get("/jobs")
    @Produces(MediaType.TEXT_HTML)
    public HttpResponse<?> list(HttpRequest<?> request) {
        AppSession session = viewSupport.requireSession(request);
        List<BackupJob> jobs = jobService.findAll();
        Instant now = Instant.now();
        List<JobHealth> cards = jobs.stream().map(job -> healthService.healthOf(job, now)).toList();
        Map<String, Object> model = pageModels.base(session, "jobs", "Backup jobs · Backupbeacon");
        model.put("jobs", cards);
        model.put("jobCount", cards.size());
        return HttpResponse.ok(new ModelAndView<>("jobs/list", model));
    }

    @Get("/jobs/new")
    @Produces(MediaType.TEXT_HTML)
    public HttpResponse<?> newForm(HttpRequest<?> request) {
        AppSession session = viewSupport.requireSession(request);
        return renderForm(session, JobForm.defaults(), Map.of(), null);
    }

    @Post("/jobs")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Produces(MediaType.TEXT_HTML)
    public HttpResponse<?> create(@Nullable @Body String rawBody, HttpRequest<?> request) {
        AppSession session = viewSupport.requireSession(request);
        Map<String, String> fields = FormFields.parse(rawBody);
        viewSupport.requireCsrf(session, fields);
        JobForm form = readForm(fields);
        Map<String, String> errors = jobService.validate(form, null);
        if (!errors.isEmpty()) {
            return renderForm(session, form, errors, null);
        }
        JobService.CreatedJob created = jobService.create(form);
        session.stashApiToken(created.job().getId(), created.plaintextToken());
        return HttpResponse.seeOther(URI.create("/jobs/" + created.job().getId()));
    }

    @Get("/jobs/{id}/edit")
    @Produces(MediaType.TEXT_HTML)
    public HttpResponse<?> editForm(String id, HttpRequest<?> request) {
        AppSession session = viewSupport.requireSession(request);
        BackupJob job = jobService.findById(viewSupport.parseId(id))
                .orElseThrow(() -> new ViewSupport.NotFoundException("Job not found"));
        return renderForm(session, fromJob(job), Map.of(), job.getId());
    }

    @Post("/jobs/{id}")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Produces(MediaType.TEXT_HTML)
    public HttpResponse<?> update(String id, @Nullable @Body String rawBody, HttpRequest<?> request) {
        AppSession session = viewSupport.requireSession(request);
        long jobId = viewSupport.parseId(id);
        Map<String, String> fields = FormFields.parse(rawBody);
        viewSupport.requireCsrf(session, fields);
        jobService.findById(jobId).orElseThrow(() -> new ViewSupport.NotFoundException("Job not found"));
        JobForm form = readForm(fields);
        Map<String, String> errors = jobService.validate(form, jobId);
        if (!errors.isEmpty()) {
            return renderForm(session, form, errors, jobId);
        }
        jobService.update(jobId, form);
        return HttpResponse.seeOther(URI.create("/jobs/" + jobId));
    }

    @Post("/jobs/{id}/delete")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Produces(MediaType.TEXT_HTML)
    public HttpResponse<?> delete(String id, @Nullable @Body String rawBody, HttpRequest<?> request) {
        AppSession session = viewSupport.requireSession(request);
        long jobId = viewSupport.parseId(id);
        Map<String, String> fields = FormFields.parse(rawBody);
        viewSupport.requireCsrf(session, fields);
        jobService.delete(jobId);
        return HttpResponse.seeOther(URI.create("/jobs"));
    }

    private HttpResponse<?> renderForm(AppSession session, JobForm form, Map<String, String> errors, Long jobId) {
        Map<String, Object> model = pageModels.base(session, "jobs",
                jobId == null ? "New job · Backupbeacon" : "Edit job · Backupbeacon");
        model.put("formAction", jobId == null ? "/jobs" : "/jobs/" + jobId);
        model.put("cancelAction", jobId == null ? "/jobs" : "/jobs/" + jobId);
        model.put("form", form);
        model.put("jobId", jobId);
        model.put("isEdit", jobId != null);
        model.put("hasErrors", !errors.isEmpty());
        model.put("errorName", errors.get("name"));
        model.put("errorRepository", errors.get("repository"));
        model.put("errorNotes", errors.get("notes"));
        model.put("errorStaleAfterHours", errors.get("staleAfterHours"));
        model.put("errorKeepLast", errors.get("keepLast"));
        model.put("errorKeepDaily", errors.get("keepDaily"));
        model.put("errorKeepWeekly", errors.get("keepWeekly"));
        model.put("errorKeepMonthly", errors.get("keepMonthly"));
        model.put("errorSnapshotCount", errors.get("snapshotCount"));
        return HttpResponse.ok(new ModelAndView<>("jobs/form", model));
    }

    private JobForm readForm(Map<String, String> fields) {
        JobForm form = new JobForm();
        form.setName(FormFields.value(fields, "name"));
        form.setRepository(FormFields.value(fields, "repository"));
        form.setNotes(fields.getOrDefault("notes", ""));
        form.setStaleAfterHours(FormFields.value(fields, "staleAfterHours"));
        form.setKeepLast(FormFields.value(fields, "keepLast"));
        form.setKeepDaily(FormFields.value(fields, "keepDaily"));
        form.setKeepWeekly(FormFields.value(fields, "keepWeekly"));
        form.setKeepMonthly(FormFields.value(fields, "keepMonthly"));
        form.setSnapshotCount(FormFields.value(fields, "snapshotCount"));
        return form;
    }

    private JobForm fromJob(BackupJob job) {
        JobForm form = new JobForm();
        form.setName(job.getName());
        form.setRepository(job.getRepository());
        form.setNotes(job.getNotes() == null ? "" : job.getNotes());
        form.setStaleAfterHours(String.valueOf(job.getStaleAfterHours()));
        form.setKeepLast(String.valueOf(job.getKeepLast()));
        form.setKeepDaily(String.valueOf(job.getKeepDaily()));
        form.setKeepWeekly(String.valueOf(job.getKeepWeekly()));
        form.setKeepMonthly(String.valueOf(job.getKeepMonthly()));
        form.setSnapshotCount(String.valueOf(job.getSnapshotCount()));
        return form;
    }
}
