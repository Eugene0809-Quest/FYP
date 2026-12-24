package com.questiu.scheduler.ui;

import com.questiu.scheduler.dao.ScheduleViewDao.ShiftRow;
import com.questiu.scheduler.model.LeaveRequest;
import com.questiu.scheduler.model.LeaveStatus;
import com.questiu.scheduler.model.LeaveType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class MyScheduleDataTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 21);
    private static final LocalDate WED = MONDAY.plusDays(2);

    private static ShiftRow shift(LocalDate date, int start, int end) {
        return new ShiftRow(1, MONDAY, date, LocalTime.of(start, 0), LocalTime.of(end, 0),
                "Kitchen", "Test", end - start);
    }

    private static LeaveRequest leave(LocalDate from, LocalDate to, LeaveStatus status) {
        return new LeaveRequest(1, 1, "Test", LeaveType.SICK, from, to, null, status,
                null, null, null, null);
    }

    private static MyScheduleData data(List<ShiftRow> shifts, List<LeaveRequest> leaves) {
        return new MyScheduleData(shifts, Set.of(MONDAY), Map.of(), leaves);
    }

    @Test
    void upcomingDropsAFinishedShiftAndSortsTheRest() {
        MyScheduleData d = data(List.of(shift(WED.plusDays(1), 11, 15), shift(WED, 18, 22),
                shift(WED, 11, 15)), List.of());
        List<ShiftRow> next = d.upcoming(LocalDateTime.of(WED, LocalTime.of(16, 0)), 5);
        assertEquals(2, next.size());
        assertEquals(LocalTime.of(18, 0), next.get(0).getStartTime());
        assertEquals(1, d.upcoming(LocalDateTime.of(WED, LocalTime.of(16, 0)), 1).size());
    }

    @Test
    void approvedLeaveHidesTheShiftButPendingLeaveDoesNot() {
        List<ShiftRow> shifts = List.of(shift(WED, 11, 15));
        LocalDateTime now = LocalDateTime.of(MONDAY, LocalTime.of(8, 0));
        assertTrue(data(shifts, List.of(leave(WED, WED, LeaveStatus.APPROVED))).upcoming(now, 5).isEmpty());
        assertEquals(1, data(shifts, List.of(leave(WED, WED, LeaveStatus.PENDING))).upcoming(now, 5).size());
    }

    @Test
    void leaveCoversBothEndsAndIgnoresRejectedRequests() {
        MyScheduleData d = data(List.of(), List.of(leave(MONDAY, WED, LeaveStatus.APPROVED),
                leave(WED.plusDays(1), WED.plusDays(1), LeaveStatus.REJECTED)));
        assertNotNull(d.leaveOn(MONDAY));
        assertNotNull(d.leaveOn(WED));
        assertNull(d.leaveOn(MONDAY.minusDays(1)));
        assertNull(d.leaveOn(WED.plusDays(1)));
    }

    @Test
    void publishedCoversTheWholeWeekOnly() {
        MyScheduleData d = data(List.of(), List.of());
        assertTrue(d.isPublished(MONDAY));
        assertTrue(d.isPublished(MONDAY.plusDays(6)));
        assertFalse(d.isPublished(MONDAY.plusDays(7)));
        assertFalse(d.isPublished(MONDAY.minusDays(1)));
    }

    @Test
    void nextWorkingDayKeepsBothShiftsOfASplitDayOnly() {
        MyScheduleData d = data(List.of(shift(WED, 11, 15), shift(WED, 18, 22),
                shift(WED.plusDays(1), 11, 15)), List.of());
        assertEquals(2, d.nextWorkingDay(LocalDateTime.of(MONDAY, LocalTime.of(8, 0))).size());
        assertTrue(d.nextWorkingDay(LocalDateTime.of(WED.plusDays(2), LocalTime.of(8, 0))).isEmpty());
    }

    @Test
    void relativeWordsForTodayTomorrowAndLater() {
        assertEquals("Today", MyScheduleData.relative(WED, WED));
        assertEquals("Tomorrow", MyScheduleData.relative(WED.plusDays(1), WED));
        assertEquals("In 6 days", MyScheduleData.relative(WED.plusDays(6), WED));
    }

    @Test
    void monthGridIsWholeWeeksFromMonday() {
        List<LocalDate> days = MyScheduleData.monthGrid(YearMonth.of(2026, 12));
        assertEquals(LocalDate.of(2026, 11, 30), days.get(0));
        assertEquals(LocalDate.of(2027, 1, 3), days.get(days.size() - 1));
        assertEquals(35, days.size());
    }
}
