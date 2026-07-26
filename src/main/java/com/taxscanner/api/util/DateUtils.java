package com.taxscanner.api.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Date formatting helpers. Careful: different endpoints in the contract expect different formats — see the API contract doc section 1. */
public final class DateUtils {

    private DateUtils() {}

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd MMM yyyy");

    /** ISO yyyy-MM-dd — required for Receipt.invoice_date (the frontend parses it with `new Date(iso)`). */
    public static String iso(LocalDate date) {
        return date == null ? null : date.toString();
    }

    /** Pre-formatted display date, e.g. "25 Jul 2026" — required for Admin.recentPins, NOT ISO. */
    public static String display(LocalDateTime dateTime) {
        return dateTime == null ? null : dateTime.format(DISPLAY);
    }

    public static String display(LocalDate date) {
        return date == null ? null : date.format(DISPLAY);
    }
}
