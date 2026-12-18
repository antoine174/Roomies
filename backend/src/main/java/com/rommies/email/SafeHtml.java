package com.rommies.email;

public record SafeHtml(String html) {

    public static SafeHtml of(String html) {
        return new SafeHtml(html == null ? "" : html);
    }

    public static String escape(String input) {
        if (input == null) {
            return "";
        }
        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
