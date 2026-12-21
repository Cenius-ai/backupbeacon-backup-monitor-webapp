package com.backupbeacon.web;

import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.MediaType;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Error;
import io.micronaut.http.annotation.Produces;
import io.micronaut.http.exceptions.HttpStatusException;
import io.micronaut.views.ModelAndView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Keeps failures inside the product: a 404 stays a 404 with a friendly page, a stale CSRF token gets a
 * clear "sign in again" message, and unexpected errors are logged in full but never shown to the user.
 */
@Controller
public class ErrorPages {

    private static final Logger LOG = LoggerFactory.getLogger(ErrorPages.class);

    @Error(global = true)
    @Produces(MediaType.TEXT_HTML)
    public HttpResponse<?> unexpected(Throwable throwable) {
        if (throwable instanceof ViewSupport.MissingSessionException) {
            return HttpResponse.seeOther(URI.create("/login"));
        }
        if (throwable instanceof CsrfFailureException) {
            return page(HttpStatus.FORBIDDEN, "error/forbidden", "Session check failed");
        }
        if (throwable instanceof ViewSupport.NotFoundException
                || throwable instanceof com.backupbeacon.service.JobService.JobNotFoundException) {
            return notFoundPage();
        }
        if (throwable instanceof HttpStatusException statusException) {
            if (statusException.getStatus() == HttpStatus.NOT_FOUND) {
                return notFoundPage();
            }
            if (statusException.getStatus().getCode() >= 500) {
                LOG.error("Request failed with {}", statusException.getStatus(), statusException);
                return page(HttpStatus.INTERNAL_SERVER_ERROR, "error/notFound", "Something went wrong");
            }
            return HttpResponse.status(statusException.getStatus())
                    .body(new ModelAndView<>("error/notFound", Map.of("title", "That request was rejected")));
        }
        LOG.error("Unhandled error while rendering a page", throwable);
        return page(HttpStatus.INTERNAL_SERVER_ERROR, "error/notFound", "Something went wrong");
    }

    private HttpResponse<?> notFoundPage() {
        Map<String, Object> model = new LinkedHashMap<>();
        model.put("title", "That page or backup job does not exist.");
        return HttpResponse.notFound(new ModelAndView<>("error/notFound", model));
    }

    private HttpResponse<?> page(HttpStatus status, String view, String title) {
        Map<String, Object> model = new LinkedHashMap<>();
        model.put("title", title);
        return HttpResponse.status(status).body(new ModelAndView<>(view, model));
    }
}
