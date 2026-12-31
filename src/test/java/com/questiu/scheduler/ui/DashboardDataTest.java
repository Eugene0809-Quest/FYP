package com.questiu.scheduler.ui;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Dashboard's calculations, checked without a database or a window. */
class DashboardDataTest {

    private static DashboardData.StaffMember staff(String name, String dept, double hours, boolean avail) {
        return new DashboardData.StaffMember(name, dept, 45, hours, avail);
    }

    @Test
    void nextMondayIsTheMondayOfTheFollowingWeek() {
        assertEquals(LocalDate.of(2026, 12, 21), DashboardData.nextMonday(LocalDate.of(2026, 12, 17))); // Thursday
        assertEquals(LocalDate.of(2026, 12, 28), DashboardData.nextMonday(LocalDate.of(2026, 12, 21))); // Monday
        assertEquals(LocalDate.of(2026, 12, 21), DashboardData.nextMonday(LocalDate.of(2026, 12, 20))); // Sunday
    }

    @Test
    void weekLabelHandlesMonthAndYearChanges() {
        assertEquals("21 \u2013 27 Dec 2026", DashboardData.formatWeek(LocalDate.of(2026, 12, 21)));
        assertEquals("30 Nov \u2013 6 Dec 2026", DashboardData.formatWeek(LocalDate.of(2026, 11, 30)));
        assertEquals("28 Dec 2026 \u2013 3 Jan 2027", DashboardData.formatWeek(LocalDate.of(2026, 12, 28)));
    }

    @Test
    void coveragePercentRoundsAndIsSafe() {
        assertEquals(100, DashboardData.coveragePercent(42, 42));
        assertEquals(98, DashboardData.coveragePercent(41, 42));   // 97.6 -> 98
        assertEquals(0, DashboardData.coveragePercent(0, 42));
        assertEquals(0, DashboardData.coveragePercent(5, 0));       // no positions: no divide by zero
        assertEquals(100, DashboardData.coveragePercent(50, 42));   // never above 100
    }

    @Test
    void fairnessSpreadIsPerDepartmentAndIgnoresPeopleWithoutAvailability() {
        List<DashboardData.StaffMember> team = List.of(
                staff("A", "Front", 16, true), staff("B", "Front", 12, true), staff("C", "Front", 16, true),
                staff("D", "Kitchen", 16, true), staff("E", "Kitchen", 12, true),
                staff("F", "Front", 0, false));                    // cannot be scheduled: must not count
        assertEquals(8.0, DashboardData.fairnessSpread(team), 1e-9); // (16-12) + (16-12)

        List<DashboardData.StaffMember> withIdle = List.of(
                staff("A", "Front", 16, true), staff("B", "Front", 0, true),   // available but given nothing
                staff("D", "Kitchen", 16, true), staff("E", "Kitchen", 16, true));
        assertEquals(16.0, DashboardData.fairnessSpread(withIdle), 1e-9);
    }

    @Test
    void headcountAndMissingAvailability() {
        List<DashboardData.StaffMember> team = List.of(
                staff("A", "Front", 0, true), staff("B", "Front", 0, false), staff("C", "Kitchen", 0, true));
        Map<String, Integer> counts = DashboardData.headcountByDepartment(team);
        assertEquals(2, counts.get("Front"));
        assertEquals(1, counts.get("Kitchen"));
        assertEquals("Front", counts.keySet().iterator().next()); // first-seen order kept
        assertEquals(1, DashboardData.withoutAvailability(team));
    }

    @Test
    void costSegmentsAddUpToOneAndFollowTheAmounts() {
        DashboardData.Costs c = new DashboardData.Costs(2464.00, 288.00, 300.00, 40.00, 5.00, 2175.70, 2809.00);
        List<DashboardData.Segment> segs = DashboardData.costSegments(c);
        assertEquals(4, segs.size());
        double shares = 0;
        for (DashboardData.Segment s : segs) shares += s.share;
        assertEquals(1.0, shares, 1e-9);
        assertEquals(2464.00, segs.get(0).amount, 1e-9);
        assertEquals(2464.00 / 2809.00, segs.get(0).share, 1e-9);
        assertEquals("Employer EPF", segs.get(1).label);
    }

    @Test
    void costSegmentsWithZeroTotalHaveNoNaN() {
        List<DashboardData.Segment> segs = DashboardData.costSegments(new DashboardData.Costs(0, 0, 0, 0, 0, 0, 0));
        for (DashboardData.Segment s : segs) assertEquals(0.0, s.share, 0.0);
    }

    @Test
    void nextHolidayIsTheEarliestOnOrAfterToday() {
        LocalDate today = LocalDate.of(2026, 12, 17);
        List<DashboardData.Holiday> list = List.of(
                new DashboardData.Holiday(LocalDate.of(2027, 1, 1), "New Year"),
                new DashboardData.Holiday(LocalDate.of(2026, 12, 25), "Christmas Day"),
                new DashboardData.Holiday(LocalDate.of(2026, 11, 8), "Deepavali"));   // already past
        DashboardData.Holiday next = DashboardData.nextHoliday(list, today);
        assertEquals("Christmas Day", next.description);
        assertEquals(8, DashboardData.daysAway(today, next.date));

        // A holiday that is today still counts as "next".
        assertEquals("Christmas Day", DashboardData.nextHoliday(list, LocalDate.of(2026, 12, 25)).description);
        // Nothing left in the list.
        assertNull(DashboardData.nextHoliday(list, LocalDate.of(2027, 6, 1)));
    }

    @Test
    void greetingFollowsTheClock() {
        assertEquals("Good morning", DashboardData.greeting(LocalTime.of(11, 59)));
        assertEquals("Good afternoon", DashboardData.greeting(LocalTime.of(12, 0)));
        assertEquals("Good afternoon", DashboardData.greeting(LocalTime.of(17, 59)));
        assertEquals("Good evening", DashboardData.greeting(LocalTime.of(18, 0)));
    }

    @Test
    void moneyIsFormattedWithThousandsSeparator() {
        assertEquals("RM2,802.48", DashboardData.money(2802.48));
        assertEquals("RM0.00", DashboardData.money(0));
        assertTrue(DashboardData.money(1234567.5).startsWith("RM1,234,567"));
    }

    @org.junit.jupiter.api.Test
    void aSavedWeekKeepsItsOwnTotalAfterTheStaffingNumbersChange() {
        org.junit.jupiter.api.Assertions.assertEquals(42, DashboardData.savedPositionsTotal(42, 100.0, 61));
        org.junit.jupiter.api.Assertions.assertEquals(42, DashboardData.savedPositionsTotal(39, 92.86, 30));
        org.junit.jupiter.api.Assertions.assertEquals(61, DashboardData.savedPositionsTotal(42, null, 61));
        org.junit.jupiter.api.Assertions.assertEquals(84, DashboardData.savedPositionsTotal(158, 100.0, 84));
        }
}
