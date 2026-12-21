package com.backupbeacon.web;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Parses {@code application/x-www-form-urlencoded} bodies. Forms post plain HTML, so the raw body is
 * decoded once here and handed to the controllers as a simple map.
 */
public final class FormFields {

    private FormFields() {
    }

    public static Map<String, String> parse(String body) {
        Map<String, String> fields = new LinkedHashMap<>();
        if (body == null || body.isBlank()) {
            return fields;
        }
        for (String pair : body.split("&")) {
            if (pair.isEmpty()) {
                continue;
            }
            int separator = pair.indexOf('=');
            String rawKey = separator < 0 ? pair : pair.substring(0, separator);
            String rawValue = separator < 0 ? "" : pair.substring(separator + 1);
            try {
                fields.put(URLDecoder.decode(rawKey, StandardCharsets.UTF_8),
                        URLDecoder.decode(rawValue, StandardCharsets.UTF_8));
            } catch (IllegalArgumentException malformedEscape) {
                // A malformed percent-escape is treated as a missing field; validation reports it.
            }
        }
        return fields;
    }

    public static String value(Map<String, String> fields, String key) {
        String value = fields.get(key);
        return value == null ? "" : value.trim();
    }
}
