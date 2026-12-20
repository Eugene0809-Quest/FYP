package com.questiu.scheduler.util;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class IdentityFormatTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 21);

    @Test
    void acceptsTheSeededInventedIcNumbers() {
        for (String ic : new String[]{"960418-08-2656", "980902-08-9723", "010709-10-3644",
                "050814-08-6589", "041005-08-4905", "880130-06-3423"}) {
            assertNull(IdentityFormat.checkIc(ic, TODAY), ic);
        }
    }

    @Test
    void rejectsWrongShape() {
        assertNotNull(IdentityFormat.checkIc("TEST-IC-0001", TODAY));
        assertNotNull(IdentityFormat.checkIc("96041808-2656", TODAY));
        assertNotNull(IdentityFormat.checkIc("960418-08-265", TODAY));
        assertNotNull(IdentityFormat.checkIc("", TODAY));
        assertNotNull(IdentityFormat.checkIc(null, TODAY));
    }

    @Test
    void rejectsImpossibleBirthDates() {
        assertNotNull(IdentityFormat.checkIc("960231-08-2656", TODAY));   // 31 Feb
        assertNotNull(IdentityFormat.checkIc("961318-08-2656", TODAY));   // month 13
        assertNotNull(IdentityFormat.checkIc("960400-08-2656", TODAY));   // day 00
        assertNull(IdentityFormat.checkIc("000229-08-2652", TODAY));      // 29 Feb 2000 is real (leap year)
        assertNotNull(IdentityFormat.checkIc("010229-08-2652", TODAY));   // 29 Feb 2001 is not
    }

    @Test
    void aBirthYearInTheFutureIsRejectedNotTurnedIntoA1900sBirth() {
        // 270203 = 3 Feb 2027 is in the future, so it would read as 1927 = 99 years old: rejected
        String msg = IdentityFormat.checkIc("270203-08-0809", TODAY);
        assertNotNull(msg);
        assertTrue(msg.contains("99"), msg);
        assertNotNull(IdentityFormat.checkIc("271221-08-2652", TODAY));   // 2027-12-21, same reason
        assertNotNull(IdentityFormat.checkIc("261222-08-2652", TODAY));   // tomorrow, reads as 1926 = 100 years
        assertNotNull(IdentityFormat.checkIc("261221-08-2652", TODAY));   // born today = 0 years old
    }

    @Test
    void youngestAcceptedAgeIsFifteen() {
        assertNull(IdentityFormat.checkIc("111221-08-2652", TODAY));      // turns 15 today
        assertNotNull(IdentityFormat.checkIc("111222-08-2652", TODAY));   // turns 15 tomorrow
        assertNotNull(IdentityFormat.checkIc("200101-08-2652", TODAY));   // 6 years old
    }

    @Test
    void oldestAcceptedAgeIsEighty() {
        assertNull(IdentityFormat.checkIc("451222-08-2652", TODAY));      // turns 81 tomorrow, still 80
        assertNotNull(IdentityFormat.checkIc("451221-08-2652", TODAY));   // 81 today
        assertNotNull(IdentityFormat.checkIc("270203-08-0809", TODAY));
    }

    @Test
    void checksThePlaceCode() {
        assertNull(IdentityFormat.checkIc("960418-01-2656", TODAY));
        assertNull(IdentityFormat.checkIc("960418-16-2656", TODAY));
        assertNull(IdentityFormat.checkIc("960418-45-2656", TODAY));
        assertNotNull(IdentityFormat.checkIc("960418-00-2656", TODAY));
        assertNotNull(IdentityFormat.checkIc("960418-17-2656", TODAY));
        assertNotNull(IdentityFormat.checkIc("960418-20-2656", TODAY));
    }

    @Test
    void normalisesIcTypedWithoutDashes() {
        assertEquals("960418-08-2656", IdentityFormat.normaliseIc(" 960418082656 "));
        assertEquals("960418-08-2656", IdentityFormat.normaliseIc("960418-08-2656"));
        assertEquals("TEST-IC-0001", IdentityFormat.normaliseIc("TEST-IC-0001"));
        assertEquals("", IdentityFormat.normaliseIc(null));
    }

    @Test
    void bankAccountMustBeTenToSixteenDigitsAndIsOptional() {
        assertNull(IdentityFormat.checkBank(""));
        assertNull(IdentityFormat.checkBank(null));
        assertNull(IdentityFormat.checkBank("3253789656"));              // 10
        assertNull(IdentityFormat.checkBank("1234567890123456"));        // 16
        assertNotNull(IdentityFormat.checkBank("123456789"));            // 9
        assertNotNull(IdentityFormat.checkBank("12345678901234567"));    // 17
        assertNotNull(IdentityFormat.checkBank("TEST-BANK-1"));
        assertNotNull(IdentityFormat.checkBank("12345678AB"));
    }

    @Test
    void bankSpacesAndDashesAreIgnored() {
        assertEquals("132322183406", IdentityFormat.normaliseBank("1323 2218-3406"));
        assertNull(IdentityFormat.checkBank(IdentityFormat.normaliseBank("1323 2218-3406")));
        assertEquals("", IdentityFormat.normaliseBank(null));
    }

    @Test
    void epfIsDigitsOnlyAndOptional() {
        assertNull(IdentityFormat.checkEpf(""));
        assertNull(IdentityFormat.checkEpf(null));
        assertNull(IdentityFormat.checkEpf("29042147"));
        assertNotNull(IdentityFormat.checkEpf("TEST-EPF-0001"));
        assertNotNull(IdentityFormat.checkEpf("2904 2147"));
    }
}
