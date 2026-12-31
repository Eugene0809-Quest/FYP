package com.questiu.scheduler.ui;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Everything the Dashboard shows for one week, plus the small pure
 * calculations behind it (fairness spread, cost split, next holiday,
 * week label). The calculations are static so they can be unit-tested
 * without a database or a window. The fields are a plain data holder:
 * DashboardDao fills them in, DashboardPane only reads them.
 */
public final class DashboardData {

    /** One active employee as the Dashboard sees them for the chosen week. */
    public static final class StaffMember {
        public final String name;
        public final String department;
        public final double weeklyCap;
        public final double hours;
        public final boolean hasAvailability;

        public StaffMember(String name, String department, double weeklyCap, double hours,
                           boolean hasAvailability) {
            this.name = name;
            this.department = department;
            this.weeklyCap = weeklyCap;
            this.hours = hours;
            this.hasAvailability = hasAvailability;
        }
    }

    /** Weekly money totals of one saved roster, in RM, summed over all employees. */
    public static final class Costs {
        public final double gross;
        public final double holidayPay;
        public final double employerEpf;
        public final double employerSocso;
        public final double employerEis;
        public final double net;
        public final double employerTotal;

        public Costs(double gross, double holidayPay, double employerEpf, double employerSocso,
                     double employerEis, double net, double employerTotal) {
            this.gross = gross;
            this.holidayPay = holidayPay;
            this.employerEpf = employerEpf;
            this.employerSocso = employerSocso;
            this.employerEis = employerEis;
            this.net = net;
            this.employerTotal = employerTotal;
        }
    }

    /** One leave request waiting for a decision. */
    public static final class PendingLeave {
        public final String employeeName;
        public final String leaveType;
        public final LocalDate from;
        public final LocalDate to;
        public final long days;

        public PendingLeave(String employeeName, String leaveType, LocalDate from, LocalDate to, long days) {
            this.employeeName = employeeName;
            this.leaveType = leaveType;
            this.from = from;
            this.to = to;
            this.days = days;
        }
    }

    /** A public holiday date with its name. */
    public static final class Holiday {
        public final LocalDate date;
        public final String description;

        public Holiday(LocalDate date, String description) {
            this.date = date;
            this.description = description;
        }
    }

    /** One slice of the employer-cost split. */
    public static final class Segment {
        public final String label;
        public final double amount;
        public final double share; // 0.0 to 1.0 of the sum of all slices

        public Segment(String label, double amount, double share) {
            this.label = label;
            this.amount = amount;
            this.share = share;
        }
    }

    // ---- data filled in by DashboardDao ----
    public LocalDate weekStart;
    public LocalDate today = LocalDate.now();
    /** Saved roster for the week; null when none has been saved yet. */
    public Integer scheduleId;
    /** Raw schedule.status: DRAFT, GENERATED or APPROVED (published). Null when no roster. */
    public String scheduleStatus;
    public int positionsTotal;
    public int positionsFilled;

    /**
     * How many places a saved roster had to fill, worked back from its filled
     * places and saved coverage. Falls back to today's number without a report.
     */
    public static int savedPositionsTotal(int filled, Double coveragePercent, int currentTotal) {
        if (coveragePercent == null || coveragePercent <= 0 || filled <= 0) return currentTotal;
        // Six-day week: more people than needed were rostered, so the extras are not extra places.
        if (coveragePercent >= 100 && filled > currentTotal) return currentTotal;
        return (int) Math.max(filled, Math.round(filled * 100.0 / coveragePercent));
    }
    /** Hard-rule violations from the saved compliance report; null when no report exists. */
    public Integer hardViolations;
    /** Null when no roster is saved or it has no payroll rows. */
    public Costs costs;
    public List<StaffMember> staff = new ArrayList<>();
    public List<PendingLeave> pendingLeave = new ArrayList<>();
    public Holiday nextHoliday;

    public boolean hasRoster() { return scheduleId != null; }

    public boolean isPublished() { return "APPROVED".equals(scheduleStatus); }

    // ---------------------------------------------------------------
    // Pure calculations (unit-tested in DashboardDataTest)
    // ---------------------------------------------------------------

    public static LocalDate mondayOf(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    /** The Monday of the week after the one containing 'today'. */
    public static LocalDate nextMonday(LocalDate today) {
        return mondayOf(today).plusWeeks(1);
    }

    /** "21 - 27 Dec 2026", "28 Dec - 3 Jan 2027" or "28 Dec 2026 - 3 Jan 2027". */
    public static String formatWeek(LocalDate monday) {
        LocalDate sunday = monday.plusDays(6);
        DateTimeFormatter dm = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
        DateTimeFormatter dmy = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
        if (monday.getYear() != sunday.getYear()) {
            return monday.format(dmy) + " \u2013 " + sunday.format(dmy);
        }
        if (monday.getMonth() != sunday.getMonth()) {
            return monday.format(dm) + " \u2013 " + sunday.format(dmy);
        }
        return monday.getDayOfMonth() + " \u2013 " + sunday.format(dmy);
    }

    public static String greeting(LocalTime now) {
        if (now.isBefore(LocalTime.NOON)) return "Good morning";
        if (now.isBefore(LocalTime.of(18, 0))) return "Good afternoon";
        return "Good evening";
    }

    /** Whole-number percentage of positions filled; 0 when the week has no positions. */
    public static int coveragePercent(int filled, int total) {
        if (total <= 0) return 0;
        return (int) Math.round(100.0 * Math.min(filled, total) / total);
    }

    /**
     * Fairness spread: inside each department, the most hours minus the fewest,
     * then added over departments. Only people who declared availability are
     * counted, because someone who cannot work any shift should not make a
     * roster look unfair (same idea as the solver's workload term).
     */
    public static double fairnessSpread(List<StaffMember> staff) {
        Map<String, double[]> minMax = new LinkedHashMap<>();
        for (StaffMember s : staff) {
            if (!s.hasAvailability) continue;
            double[] mm = minMax.computeIfAbsent(s.department, k -> new double[]{s.hours, s.hours});
            mm[0] = Math.min(mm[0], s.hours);
            mm[1] = Math.max(mm[1], s.hours);
        }
        double spread = 0;
        for (double[] mm : minMax.values()) spread += mm[1] - mm[0];
        return spread;
    }

    /** Staff headcount per department, in the order each department first appears. */
    public static Map<String, Integer> headcountByDepartment(List<StaffMember> staff) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (StaffMember s : staff) counts.merge(s.department, 1, Integer::sum);
        return counts;
    }

    public static int withoutAvailability(List<StaffMember> staff) {
        int n = 0;
        for (StaffMember s : staff) if (!s.hasAvailability) n++;
        return n;
    }

    /**
     * Splits the employer cost into wages and the three employer contributions.
     * Shares are taken over the sum of the four slices, so they always add to 100%.
     */
    public static List<Segment> costSegments(Costs c) {
        double[] amounts = {c.gross, c.employerEpf, c.employerSocso, c.employerEis};
        String[] labels = {"Wages (gross pay)", "Employer EPF", "Employer SOCSO", "Employer EIS"};
        double sum = 0;
        for (double a : amounts) sum += a;
        List<Segment> out = new ArrayList<>();
        for (int i = 0; i < amounts.length; i++) {
            out.add(new Segment(labels[i], amounts[i], sum > 0 ? amounts[i] / sum : 0));
        }
        return out;
    }

    /** The earliest holiday on or after 'today', or null if none is left. */
    public static Holiday nextHoliday(List<Holiday> holidays, LocalDate today) {
        Holiday best = null;
        for (Holiday h : holidays) {
            if (h.date.isBefore(today)) continue;
            if (best == null || h.date.isBefore(best.date)) best = h;
        }
        return best;
    }

    public static long daysAway(LocalDate today, LocalDate date) {
        return ChronoUnit.DAYS.between(today, date);
    }

    public static String money(double amount) {
        return String.format(Locale.ENGLISH, "RM%,.2f", amount);
    }
}
