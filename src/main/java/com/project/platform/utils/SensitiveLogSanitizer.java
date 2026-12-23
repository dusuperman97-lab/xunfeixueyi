package com.project.platform.utils;

public final class SensitiveLogSanitizer {

    private SensitiveLogSanitizer() {
    }

    public static String maskToken(String value) {
        return mask(value, 4, 4);
    }

    public static String maskIdentifier(String value) {
        return mask(value, 4, 4);
    }

    public static String maskSecret(String value) {
        return mask(value, 0, 4);
    }

    private static String mask(String value, int prefix, int suffix) {
        if (value == null) {
            return "<null>";
        }
        if (value.isBlank()) {
            return "<empty>";
        }
        if (value.length() <= prefix + suffix) {
            return "***";
        }
        return value.substring(0, prefix) + "..." + value.substring(value.length() - suffix);
    }
}
