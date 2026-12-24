package com.questiu.scheduler.ui;

import com.questiu.scheduler.dao.ScheduleViewDao.ShiftRow;
import com.questiu.scheduler.model.LeaveRequest;
import com.questiu.scheduler.model.LeaveStatus;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * What the staff "My Schedule" calendar shows, worked out from one employee's
 * published shifts, the published weeks, public holidays and that employee's
 * leave requests. No JavaFX and no database here, so it can be unit tested.
 */
public class MyScheduleData {

    private final List<ShiftRow> shifts;
    private final Set<LocalDate> publishedWeeks;
    private final Map<LocalDate, String> holidays;
    private final List<LeaveRequest> leaves;

    public MyScheduleData(List<ShiftRow> shifts, Set<LocalDate> publishedWeeks,
                          Map<LocalDate, String> holidays, List<LeaveRequest> leaves) {
        this.shifts = shifts.stream()
                .sorted(Comparator.comparing(ShiftRow::getDate).thenComparing(ShiftRow::getStartTime))
                .collect(Collectors.toList());
        this.publishedWeeks = publishedWeeks;
        this.holidays = holidays;
        this.leaves = leaves;
    }

    public List<ShiftRow> shiftsOn(LocalDate date) {
        return shifts.stream().filter(s -> s.getDate().equals(date)).collect(Collectors.toList());
    }

    /** The holiday's name, or null on an ordinary day. */
    public String holidayOn(LocalDate date) {
        return holidays.get(date);
    }

    /** True when a roster for the week containing this date has been published. */
    public boolean isPublished(LocalDate date) {
        return publishedWeeks.contains(date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)));
    }

    /** The approved request covering this date, else the pending one, else null. */
    public LeaveRequest leaveOn(LocalDate date) {
        LeaveRequest pending = null;
        for (LeaveRequest l : leaves) {
            if (date.isBefore(l.getStartDate()) || date.isAfter(l.getEndDate())) continue;
            if (l.getStatus() == LeaveStatus.APPROVED) return l;
            if (l.getStatus() == LeaveStatus.PENDING) pending = l;
        }
        return pending;
    }

    public boolean isOnApprovedLeave(LocalDate date) {
        LeaveRequest l = leaveOn(date);
        return l != null && l.getStatus() == LeaveStatus.APPROVED;
    }

    /** Shifts that have not ended yet, soonest first, skipping days of approved leave. */
    public List<ShiftRow> upcoming(LocalDateTime now, int limit) {
        return shifts.stream()
                .filter(s -> LocalDateTime.of(s.getDate(), s.getEndTime()).isAfter(now))
                .filter(s -> !isOnApprovedLeave(s.getDate()))
                .limit(limit)
                .collect(Collectors.toList());
    }

    /** Every upcoming shift on the next working day (two on a split day), else empty. */
    public List<ShiftRow> nextWorkingDay(LocalDateTime now) {
        List<ShiftRow> all = upcoming(now, Integer.MAX_VALUE);
        return all.stream()
                .filter(s -> s.getDate().equals(all.get(0).getDate()))
                .collect(Collectors.toList());
    }

    /** "Today", "Tomorrow" or "In N days". Only meant for today and later. */
    public static String relative(LocalDate date, LocalDate today) {
        long days = ChronoUnit.DAYS.between(today, date);
        if (days == 0) return "Today";
        if (days == 1) return "Tomorrow";
        return "In " + days + " days";
    }

    /** Whole Monday-to-Sunday weeks covering the month, in order. */
    public static List<LocalDate> monthGrid(YearMonth month) {
        LocalDate first = month.atDay(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate last = month.atEndOfMonth().with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
        List<LocalDate> days = new ArrayList<>();
        for (LocalDate d = first; !d.isAfter(last); d = d.plusDays(1)) days.add(d);
        return days;
    }
}
