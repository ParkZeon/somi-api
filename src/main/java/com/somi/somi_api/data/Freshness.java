package com.somi.somi_api.data;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Collection;

/**
 * How old the data behind a tool answer is, so Claude can say "as of 2026-12-04" instead of presenting
 * old numbers as current.
 *
 * @param asOf    the newest entry date (ISO), or null when there is no dated entry
 * @param ageDays whole days between asOf and today (0 if asOf is in the future), or null when asOf is null
 * @param stale   true when the data is older than the limit or there is nothing to date it by
 * @param warning plain sentence for Claude when stale, otherwise null
 */
public record Freshness(String asOf, Long ageDays, boolean stale, String warning) {

    /** Default limit: data newer than this many days still counts as fresh. */
    public static final int DEFAULT_STALE_AFTER_DAYS = 3;

    /** Freshness of data that should be kept up to date (e.g. the current budget month). */
    public static Freshness of(Collection<String> isoDates, LocalDate today, int staleAfterDays) {
        LocalDate newest = newest(isoDates);
        if (newest == null) {
            return new Freshness(null, null, true,
                    "No dated entries, so the age of this data is unknown. Say so instead of treating it as current.");
        }
        long age = Math.max(0, ChronoUnit.DAYS.between(newest, today));
        if (age <= staleAfterDays) {
            return new Freshness(newest.toString(), age, false, null);
        }
        return new Freshness(newest.toString(), age, true, "The newest entry is dated " + newest + " (" + age
                + " days ago). Report these numbers as of " + newest + ", not as today's.");
    }

    /** Freshness of a finished period (e.g. a past month): the date is informative, it is never stale. */
    public static Freshness ofClosedPeriod(Collection<String> isoDates, LocalDate today) {
        LocalDate newest = newest(isoDates);
        if (newest == null) {
            return new Freshness(null, null, false, null);
        }
        return new Freshness(newest.toString(), Math.max(0, ChronoUnit.DAYS.between(newest, today)), false, null);
    }

    private static LocalDate newest(Collection<String> isoDates) {
        LocalDate newest = null;
        for (String s : isoDates) {
            if (s == null || s.isBlank()) {
                continue;
            }
            try {
                LocalDate d = LocalDate.parse(s.strip());
                if (newest == null || d.isAfter(newest)) {
                    newest = d;
                }
            } catch (DateTimeParseException e) {
                // an unreadable date cannot date the data; skip it
            }
        }
        return newest;
    }
}
