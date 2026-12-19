package com.rommies.email;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class EmailFormats {

    public static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);

    private EmailFormats() {
    }

    public static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    public static String orDefault(String value, String fallback) {
        return hasText(value) ? value.trim() : fallback;
    }
}
