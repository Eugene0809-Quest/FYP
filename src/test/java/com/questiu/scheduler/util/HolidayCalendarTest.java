package com.questiu.scheduler.util;

import com.questiu.scheduler.model.PublicHoliday;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HolidayCalendarTest {

    private static boolean has(List<PublicHoliday> list, LocalDate date) {
        return list.stream().anyMatch(h -> h.getDate().equals(date));
    }

    @Test
    void newYearAppliesEveryYearWithoutBeingSaved() {
        List<PublicHoliday> all = HolidayCalendar.merge(List.of(), 2030);
        for (int year = 2027; year <= 2030; year++) {
            assertTrue(has(all, LocalDate.of(year, 1, 1)), "1 January " + year);
        }
    }

    @Test
    void year2027IncludesMovingHolidays() {
        List<PublicHoliday> all = HolidayCalendar.merge(List.of(), 2027);
        assertEquals(16, all.stream().filter(h -> h.getDate().getYear() == 2027).count());
        assertTrue(has(all, LocalDate.of(2027, 3, 10)));
        assertTrue(has(all, LocalDate.of(2027, 11, 5)));
    }

    @Test
    void savedEntryReplacesAutomaticOneOnTheSameDate() {
        PublicHoliday saved = new PublicHoliday(7, LocalDate.of(2027, 1, 1), "Saved name");
        List<PublicHoliday> onThatDay = HolidayCalendar.merge(List.of(saved), 2027).stream()
                .filter(h -> h.getDate().equals(saved.getDate())).toList();
        assertEquals(1, onThatDay.size());
        assertEquals(7, onThatDay.get(0).getHolidayId());
    }

    @Test
    void handAddedHolidayIsKeptInDateOrder() {
        PublicHoliday extra = new PublicHoliday(9, LocalDate.of(2027, 1, 4), "Extra holiday");
        List<PublicHoliday> all = HolidayCalendar.merge(List.of(extra), 2027);
        assertTrue(has(all, extra.getDate()));
        for (int i = 1; i < all.size(); i++) {
            assertTrue(all.get(i - 1).getDate().isBefore(all.get(i).getDate()));
        }
    }
}
