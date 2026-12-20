package com.questiu.scheduler.util;

import java.time.DateTimeException;
import java.time.LocalDate;

/**
 * Format checks for the identity numbers on the employee forms (supervisor
 * item 14: data must look realistic). These are SANITY checks of the format,
 * not a lookup against any official register:
 *
 *  - IC number: YYMMDD-PB-###G. The first six digits must be a real calendar
 *    date that is not in the future; PB is the place-of-birth code. Codes
 *    01-16 are the Malaysian states and federal territories; 21-59 and 60-99
 *    are accepted too (older state sub-codes and people born abroad). 00 and
 *    17-20 are rejected. The last digit (odd = male, even = female) is not
 *    checked because the form does not ask for gender.
 *  - Bank account: 10 to 16 digits. Real lengths differ per bank and the form
 *    does not record the bank, so this only catches obvious typing mistakes.
 *  - EPF number: digits only. The official member-number length was not
 *    verified, so no length is enforced.
 *
 * SOCSO and EIS numbers of Malaysian citizens are their IC number (PERKESO
 * identifies Malaysians by IC), so a blank SOCSO/EIS field defaults to the IC.
 *
 * Every check returns an error message for the admin, or null when the value
 * is acceptable.
 */
public final class IdentityFormat {

    private IdentityFormat() {}

    /** Trims; turns 12 digits typed without dashes into YYMMDD-PB-####. Anything else is returned trimmed. */
    public static String normaliseIc(String raw) {
        String s = raw == null ? "" : raw.trim();
        if (s.matches("\\d{12}")) {
            return s.substring(0, 6) + "-" + s.substring(6, 8) + "-" + s.substring(8);
        }
        return s;
    }

    /** Removes spaces and dashes typed inside a bank account number. */
    public static String normaliseBank(String raw) {
        return raw == null ? "" : raw.replaceAll("[\\s-]", "");
    }

    /** Checks an already-normalised IC. {@code today} is a parameter so tests do not depend on the clock. */
    public static String checkIc(String ic, LocalDate today) {
        if (ic == null || ic.isEmpty()) {
            return "IC number is required.";
        }
        if (!ic.matches("\\d{6}-\\d{2}-\\d{4}")) {
            return "IC number must look like 960418-08-2656 (6 digits, 2 digits, 4 digits).";
        }
        int yy = Integer.parseInt(ic.substring(0, 2));
        int mm = Integer.parseInt(ic.substring(2, 4));
        int dd = Integer.parseInt(ic.substring(4, 6));
        int year = 2000 + yy;
        if (year > today.getYear()) {
            year = 1900 + yy;
        }
        LocalDate birth;
        try {
            birth = LocalDate.of(year, mm, dd);
        } catch (DateTimeException ex) {
            return "IC number: the first 6 digits (" + ic.substring(0, 6)
                    + ") are not a real birth date (YYMMDD).";
        }
        if (birth.isAfter(today)) {
            return "IC number: the birth date in the first 6 digits is in the future.";
        }
        int place = Integer.parseInt(ic.substring(7, 9));
        if (place == 0 || (place >= 17 && place <= 20)) {
            return "IC number: place code " + ic.substring(7, 9)
                    + " is not valid (Malaysian states are 01-16).";
        }
        return null;
    }

    /** Checks a bank account number after {@link #normaliseBank}. Blank is allowed (the field is optional). */
    public static String checkBank(String normalised) {
        if (normalised == null || normalised.isEmpty()) {
            return null;
        }
        if (!normalised.matches("\\d{10,16}")) {
            return "Bank account number must be 10 to 16 digits (spaces and dashes are ignored).";
        }
        return null;
    }

    /** Checks an EPF number. Blank is allowed. */
    public static String checkEpf(String trimmed) {
        if (trimmed == null || trimmed.isEmpty()) {
            return null;
        }
        if (!trimmed.matches("\\d{1,12}")) {
            return "EPF number must contain digits only.";
        }
        return null;
    }
}
