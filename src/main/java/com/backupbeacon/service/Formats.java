package com.backupbeacon.service;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Human-readable rendering of sizes, durations and ages. Views never format numbers themselves, so
 * every screen shows the same units and rounding.
 */
public final class Formats {

    private static final String[] BYTE_UNITS = {"B", "KB", "MB", "GB", "TB", "PB"};
    private static final DateTimeFormatter TIMESTAMP =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm 'UTC'", Locale.ENGLISH).withZone(ZoneId.of("UTC"));
    private static final DateTimeFormatter DATE_ONLY =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH).withZone(ZoneId.of("UTC"));

    private Formats() {
    }

    public static String bytes(long sizeBytes) {
        if (sizeBytes <= 0) {
            return "0 B";
        }
        double value = sizeBytes;
        int unit = 0;
        while (value >= 1024 && unit < BYTE_UNITS.length - 1) {
            value /= 1024;
            unit++;
        }
        if (unit == 0) {
            return sizeBytes + " B";
        }
        String pattern = value >= 100 ? "%.0f" : value >= 1 ? "%.1f" : "%.2f";
        return String.format(Locale.ROOT, pattern, value) + " " + BYTE_UNITS[unit];
    }

    public static String duration(long seconds) {
        if (seconds <= 0) {
            return "0s";
        }
        long minutes = seconds / 60;
        long remainingSeconds = seconds % 60;
        if (minutes < 1) {
            return remainingSeconds + "s";
        }
        long hours = minutes / 60;
        long remainingMinutes = minutes % 60;
        if (hours < 1) {
            return remainingMinutes == 0 ? minutes + "m" : minutes + "m " + remainingSeconds + "s";
        }
        return remainingMinutes == 0 ? hours + "h" : hours + "h " + remainingMinutes + "m";
    }

    /** Compact "3h 12m" style age used on health cards. */
    public static String age(Instant moment, Instant now) {
        if (moment == null) {
            return "never";
        }
        Duration elapsed = Duration.between(moment, now);
        if (elapsed.isNegative()) {
            return "just now";
        }
        long minutes = elapsed.toMinutes();
        if (minutes < 1) {
            return "just now";
        }
        if (minutes < 60) {
            return minutes + "m";
        }
        long hours = elapsed.toHours();
        if (hours < 24) {
            long remainder = minutes % 60;
            return remainder == 0 ? hours + "h" : hours + "h " + remainder + "m";
        }
        long days = hours / 24;
        long leftoverHours = hours % 24;
        if (days == 1) {
            return leftoverHours == 0 ? "1 day" : "1 day " + leftoverHours + "h";
        }
        return leftoverHours == 0 ? days + " days" : days + " days " + leftoverHours + "h";
    }

    /** "4h ago" style relative time for activity lists. */
    public static String ago(Instant moment, Instant now) {
        if (moment == null) {
            return "never";
        }
        Duration elapsed = Duration.between(moment, now);
        if (elapsed.isNegative() || elapsed.toMinutes() < 1) {
            return "just now";
        }
        long minutes = elapsed.toMinutes();
        if (minutes < 60) {
            return minutes + "m ago";
        }
        long hours = elapsed.toHours();
        if (hours < 24) {
            return hours + "h ago";
        }
        long days = hours / 24;
        if (days == 1) {
            return "yesterday";
        }
        if (days < 14) {
            return days + " days ago";
        }
        return TIMESTAMP.format(moment);
    }

    public static String timestamp(Instant moment) {
        return moment == null ? "—" : TIMESTAMP.format(moment);
    }

    public static String date(Instant moment) {
        return moment == null ? "—" : DATE_ONLY.format(moment);
    }

    public static String hours(int hours) {
        if (hours % 24 == 0 && hours >= 24) {
            int days = hours / 24;
            return days == 1 ? "24 hours (1 day)" : hours + " hours (" + days + " days)";
        }
        return hours + (hours == 1 ? " hour" : " hours");
    }

    /** Value of an HTML {@code datetime-local} input for the given instant, in UTC. */
    public static String dateTimeLocalValue(Instant moment) {
        return moment == null ? "" : DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")
                .withZone(ZoneId.of("UTC")).format(moment);
    }

}
