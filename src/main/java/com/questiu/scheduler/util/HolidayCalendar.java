package com.questiu.scheduler.util;

import com.questiu.scheduler.model.PublicHoliday;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Public holidays that apply without anyone typing them in.
 * Fixed-date holidays repeat every year. Holidays that move (Chinese New Year,
 * Hari Raya and so on) are listed year by year and must be extended once the
 * government publishes the next year's dates.
 */
public final class HolidayCalendar {

    /** holidayId of a holiday that comes from this class, not from the database. */
    public static final int AUTOMATIC_ID = 0;

    private static final int FIRST_YEAR = 2026;

    private HolidayCalendar() {}

    public static List<PublicHoliday> automatic(int lastYear) {
        List<PublicHoliday> list = new ArrayList<>();
        for (int year = FIRST_YEAR; year <= lastYear; year++) {
            add(list, LocalDate.of(year, 1, 1), "New Year's Day");
            add(list, LocalDate.of(year, 5, 1), "Labour Day");
            add(list, LocalDate.of(year, 8, 31), "National Day");
            add(list, LocalDate.of(year, 9, 16), "Malaysia Day");
            add(list, LocalDate.of(year, 12, 25), "Christmas Day");
        }
        if (lastYear >= 2027) {
            add(list, LocalDate.of(2027, 2, 6), "Chinese New Year");
            add(list, LocalDate.of(2027, 2, 7), "Chinese New Year (second day)");
            add(list, LocalDate.of(2027, 3, 10), "Hari Raya Aidilfitri");
            add(list, LocalDate.of(2027, 3, 11), "Hari Raya Aidilfitri (second day)");
            add(list, LocalDate.of(2027, 5, 17), "Hari Raya Aidiladha");
            add(list, LocalDate.of(2027, 5, 20), "Wesak Day");
            add(list, LocalDate.of(2027, 6, 6), "Awal Muharram");
            add(list, LocalDate.of(2027, 6, 7), "Yang di-Pertuan Agong's Birthday");
            add(list, LocalDate.of(2027, 8, 15), "Prophet Muhammad's Birthday");
            add(list, LocalDate.of(2027, 10, 28), "Deepavali");
            add(list, LocalDate.of(2027, 11, 5), "Sultan of Perak's Birthday");
        }
        return list;
    }

    /** Automatic holidays plus the saved ones, by date. A saved entry wins on the same date. */
    public static List<PublicHoliday> merge(List<PublicHoliday> saved, int lastYear) {
        Map<LocalDate, PublicHoliday> byDate = new TreeMap<>();
        for (PublicHoliday h : automatic(lastYear)) byDate.put(h.getDate(), h);
        for (PublicHoliday h : saved) byDate.put(h.getDate(), h);
        List<PublicHoliday> result = new ArrayList<>(byDate.values());
        result.sort(Comparator.comparing(PublicHoliday::getDate));
        return result;
    }

    private static void add(List<PublicHoliday> list, LocalDate date, String name) {
        list.add(new PublicHoliday(AUTOMATIC_ID, date, name));
    }
}
