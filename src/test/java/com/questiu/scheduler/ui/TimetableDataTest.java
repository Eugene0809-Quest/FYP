package com.questiu.scheduler.ui;

import com.questiu.scheduler.dao.ScheduleViewDao.ShiftRow;
import com.questiu.scheduler.ui.TimetableData.Slot;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How a saved roster is arranged into timetable cells, checked without a window or database. */
class TimetableDataTest {

    private static final LocalDate MON = LocalDate.of(2026, 12, 21);
    private static final LocalTime T11 = LocalTime.of(11, 0);
    private static final LocalTime T15 = LocalTime.of(15, 0);
    private static final LocalTime T18 = LocalTime.of(18, 0);
    private static final LocalTime T22 = LocalTime.of(22, 0);

    private static ShiftRow row(int dayOffset, LocalTime start, LocalTime end, String dept, String who) {
        return new ShiftRow(6, MON, MON.plusDays(dayOffset), start, end, dept, who, 4.0);
    }

    private static TimetableData data(List<ShiftRow> rows) {
        return new TimetableData(rows, MON, Map.of());
    }

    @Test
    void namesGoIntoTheirCellSortedAtoZ() {
        TimetableData d = data(List.of(
                row(0, T11, T15, "Front-of-House", "Ben Lim"),
                row(0, T11, T15, "Front-of-House", "aisha Rahman"),
                row(1, T11, T15, "Front-of-House", "Chong Wei")));
        Slot lunch = d.getSlots().get(0);
        assertEquals(List.of("aisha Rahman", "Ben Lim"), d.namesAt(lunch, MON));      // case-insensitive A to Z
        assertEquals("aisha Rahman, Ben Lim", d.cellText(lunch, MON));
        assertEquals(List.of("Chong Wei"), d.namesAt(lunch, MON.plusDays(1)));
    }

    @Test
    void emptyCellShowsAnEnDashAndHasNoNames() {
        TimetableData d = data(List.of(row(0, T11, T15, "Kitchen", "Devi")));
        Slot kitchen = d.getSlots().get(0);
        assertEquals("\u2013", d.cellText(kitchen, MON.plusDays(3)));
        assertTrue(d.namesAt(kitchen, MON.plusDays(3)).isEmpty());
    }

    @Test
    void slotsAreOrderedByDepartmentThenStartTime() {
        TimetableData d = data(List.of(
                row(0, T11, T15, "Kitchen", "Devi"),
                row(0, T18, T22, "Front-of-House", "Ben"),
                row(0, T11, T15, "Front-of-House", "Aisha"),
                row(0, T18, T22, "Kitchen", "Farid")));
        List<String> labels = new ArrayList<>();
        for (Slot s : d.getSlots()) labels.add(s.label());
        assertEquals(List.of("Front-of-House 11:00\u201315:00", "Front-of-House 18:00\u201322:00",
                "Kitchen 11:00\u201315:00", "Kitchen 18:00\u201322:00"), labels);
    }

    @Test
    void sameStartButDifferentEndAreDifferentSlots() {
        TimetableData d = data(List.of(
                row(0, T11, T15, "Kitchen", "Devi"),
                row(0, T11, LocalTime.of(16, 0), "Kitchen", "Farid")));
        assertEquals(2, d.getSlots().size());
    }

    @Test
    void weekRunsMondayToSunday() {
        List<LocalDate> dates = data(List.of()).getDates();
        assertEquals(7, dates.size());
        assertEquals(MON, dates.get(0));
        assertEquals(LocalDate.of(2026, 12, 27), dates.get(6));
    }

    @Test
    void onlyHolidaysInsideTheWeekAreKept() {
        Map<LocalDate, String> all = Map.of(
                LocalDate.of(2026, 12, 25), "Christmas Day",
                LocalDate.of(2027, 1, 1), "New Year",          // next week: ignored
                LocalDate.of(2026, 12, 20), "Day before");     // previous Sunday: ignored
        TimetableData d = new TimetableData(List.of(), MON, all);
        assertTrue(d.isHoliday(LocalDate.of(2026, 12, 25)));
        assertEquals("Christmas Day", d.holidayName(LocalDate.of(2026, 12, 25)));
        assertFalse(d.isHoliday(LocalDate.of(2027, 1, 1)));
        assertFalse(d.isHoliday(LocalDate.of(2026, 12, 20)));
        assertNull(d.holidayName(MON));
    }

    @Test
    void everyAssignmentIsCountedAndAppearsInsideACell() {
        List<ShiftRow> rows = new ArrayList<>();
        for (int day = 0; day < 7; day++) {
            rows.add(row(day, T11, T15, "Front-of-House", "Aisha"));
            rows.add(row(day, T11, T15, "Front-of-House", "Ben"));
            rows.add(row(day, T18, T22, "Kitchen", "Devi"));
        }
        TimetableData d = data(rows);
        assertEquals(21, d.getAssignmentCount());
        int seen = 0;
        for (Slot s : d.getSlots()) for (LocalDate date : d.getDates()) seen += d.namesAt(s, date).size();
        assertEquals(21, seen);                                // nothing lost, nothing duplicated
    }

    @Test
    void emptyRosterHasNoSlots() {
        TimetableData d = data(List.of());
        assertTrue(d.getSlots().isEmpty());
        assertEquals(0, d.getAssignmentCount());
    }

    @Test
    void weekHeadingIsUpperCase() {
        assertEquals("21 \u2013 27 DEC 2026", data(List.of()).weekHeading());
    }

    @Test
    void employeesAreListedAtoZAndOnlyIfTheyWorkAShift() {
        TimetableData d = data(List.of(
                row(0, T11, T15, "Kitchen", "farid"),
                row(1, T11, T15, "Front-of-House", "aisha"),
                row(2, T18, T22, "Front-of-House", "Ben")));
        assertEquals(List.of("aisha", "Ben", "farid"), d.getEmployees());   // case-insensitive A to Z
        assertTrue(d.shiftsFor("Nobody", MON).isEmpty());
    }

    @Test
    void aPersonsShiftsInOneDayAreOrderedByStartTime() {
        TimetableData d = data(List.of(
                row(0, T18, T22, "Front-of-House", "Aisha"),      // added dinner first on purpose
                row(0, T11, T15, "Front-of-House", "Aisha")));
        assertEquals("11:00\u201315:00\n18:00\u201322:00", d.employeeCellText("Aisha", MON));
        assertEquals("\u2013", d.employeeCellText("Aisha", MON.plusDays(1)));     // day off
    }

    @Test
    void totalHoursAddUpEveryShiftOfThePerson() {
        TimetableData d = data(List.of(
                new ShiftRow(6, MON, MON, T11, T15, "Kitchen", "Devi", 4.0),
                new ShiftRow(6, MON, MON.plusDays(1), T11, T15, "Kitchen", "Devi", 4.0),
                new ShiftRow(6, MON, MON.plusDays(2), T11, LocalTime.of(14, 30), "Kitchen", "Devi", 3.5),
                new ShiftRow(6, MON, MON, T11, T15, "Kitchen", "Farid", 4.0)));
        assertEquals(11.5, d.totalHours("Devi"), 1e-9);
        assertEquals(4.0, d.totalHours("Farid"), 1e-9);
        assertEquals(0.0, d.totalHours("Nobody"), 1e-9);
        assertEquals("12 h", TimetableData.hoursText(12.0));
        assertEquals("11.5 h", TimetableData.hoursText(11.5));
    }
}
