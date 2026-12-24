package com.questiu.scheduler.ui;

/** Hides all but the last four characters of an identity or bank number. */
public final class MaskedText {

    private MaskedText() {}

    public static String mask(String value) {
        if (value == null || value.isBlank()) return "-";
        int hidden = value.length() > 4 ? value.length() - 4 : value.length();
        return "\u2022".repeat(hidden) + value.substring(hidden);
    }
}
