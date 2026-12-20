package com.questiu.scheduler.ui;

import com.questiu.scheduler.dao.ScheduleViewDao.ShiftRow;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Turns one saved roster (a flat list of "employee works shift" rows) into the
 * grid the timetable window draws: which names go in which cell.
 *
 * A "slot" is one shift of the weekly template: department + start + end,
 * e.g. "Front-of-House 11:00-15:00". Both layouts use the same cells:
 *   - weekly grid:    one row per slot, one column per day (Monday to Sunday);
 *   - daily schedule: one row per date, one column per slot.
 * Pure logic with no JavaFX, so it is unit-tested without a window.
 */
public final class TimetableData {

    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    /** One shift of the weekly template. */
    public static final class Slot {
        public final String department;
        public final LocalTime start;
        public final LocalTime end;

        public Slot(String department, LocalTime start, LocalTime end) {
            this.department = department;
            this.start = start;
            this.end = end;
        }

        public String timeText() { return HM.format(start) + "\u2013" + HM.format(end); }

        public String label() { return department + " " + timeText(); }

        @Override public boolean equals(Object o) {
            if (!(o instanceof Slot)) return false;
            Slot s = (Slot) o;
            return department.equals(s.department) && start.equals(s.start) && end.equals(s.end);
        }

        @Override public int hashCode() { return department.hashCode() * 31 + start.hashCode() * 7 + end.hashCode(); }
    }

    /** One shift worked by one person: when it starts and ends, and how many hours it is. */
    public static final class ShiftTime {
        public final LocalTime start;
        public final LocalTime end;
        public final double hours;

        public ShiftTime(LocalTime start, LocalTime end, double hours) {
            this.start = start;
            this.end = end;
            this.hours = hours;
        }

        public String text() { return HM.format(start) + "\u2013" + HM.format(end); }
    }

    private final LocalDate weekStart;
    private final List<Slot> slots;
    /** Per person (A to Z): date to the shifts that person works that day. */
    private final Map<String, Map<LocalDate, List<ShiftTime>>> byEmployee =
            new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final Map<Slot, Map<LocalDate, List<String>>> cells;
    private final Map<LocalDate, String> holidays;
    private final int assignmentCount;

    /**
     * @param rows      every assignment of the roster
     * @param weekStart the Monday of the roster's week
     * @param holidays  public holidays (date to name); only those inside the week are used
     */
    public TimetableData(List<ShiftRow> rows, LocalDate weekStart, Map<LocalDate, String> holidays) {
        this.weekStart = weekStart;
        this.assignmentCount = rows.size();

        Map<Slot, Map<LocalDate, List<String>>> grouped = new HashMap<>();
        for (ShiftRow r : rows) {
            Slot slot = new Slot(r.getDepartment(), r.getStartTime(), r.getEndTime());
            grouped.computeIfAbsent(slot, k -> new TreeMap<>())
                   .computeIfAbsent(r.getDate(), k -> new ArrayList<>())
                   .add(r.getEmployeeName());
            byEmployee.computeIfAbsent(r.getEmployeeName(), k -> new TreeMap<>())
                      .computeIfAbsent(r.getDate(), k -> new ArrayList<>())
                      .add(new ShiftTime(r.getStartTime(), r.getEndTime(), r.getHours()));
        }
        for (Map<LocalDate, List<ShiftTime>> byDate : byEmployee.values()) {
            for (List<ShiftTime> shifts : byDate.values()) shifts.sort(Comparator.comparing(t -> t.start));
        }
        for (Map<LocalDate, List<String>> byDate : grouped.values()) {
            for (List<String> names : byDate.values()) Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        }

        // Department A to Z, then earliest shift first: Front-of-House lunch, Front-of-House dinner, Kitchen lunch...
        List<Slot> ordered = new ArrayList<>(grouped.keySet());
        ordered.sort(Comparator.comparing((Slot s) -> s.department, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(s -> s.start).thenComparing(s -> s.end));
        this.slots = Collections.unmodifiableList(ordered);
        this.cells = grouped;

        Map<LocalDate, String> inWeek = new LinkedHashMap<>();
        for (int i = 0; i < 7; i++) {
            LocalDate d = weekStart.plusDays(i);
            if (holidays != null && holidays.containsKey(d)) inWeek.put(d, holidays.get(d));
        }
        this.holidays = inWeek;
    }

    public LocalDate getWeekStart() { return weekStart; }

    /** The shifts that have at least one person, in display order. */
    public List<Slot> getSlots() { return slots; }

    /** Monday to Sunday of the roster's week. */
    public List<LocalDate> getDates() {
        List<LocalDate> dates = new ArrayList<>();
        for (int i = 0; i < 7; i++) dates.add(weekStart.plusDays(i));
        return dates;
    }

    /** Names working this slot on this date (sorted A to Z); empty list when nobody. */
    public List<String> namesAt(Slot slot, LocalDate date) {
        Map<LocalDate, List<String>> byDate = cells.get(slot);
        if (byDate == null) return Collections.emptyList();
        List<String> names = byDate.get(date);
        return names == null ? Collections.emptyList() : Collections.unmodifiableList(names);
    }

    /** Text for one cell: names joined with commas, or an en dash when the cell is empty. */
    public String cellText(Slot slot, LocalDate date) {
        List<String> names = namesAt(slot, date);
        return names.isEmpty() ? "\u2013" : String.join(", ", names);
    }

    /** Everyone who works at least one shift this week, A to Z. */
    public List<String> getEmployees() { return new ArrayList<>(byEmployee.keySet()); }

    /** One person's shifts on one date, earliest first; empty when they are off. */
    public List<ShiftTime> shiftsFor(String employee, LocalDate date) {
        Map<LocalDate, List<ShiftTime>> byDate = byEmployee.get(employee);
        if (byDate == null) return Collections.emptyList();
        List<ShiftTime> shifts = byDate.get(date);
        return shifts == null ? Collections.emptyList() : Collections.unmodifiableList(shifts);
    }

    /** Shift times for one person and day, one per line (lunch then dinner), or an en dash when off. */
    public String employeeCellText(String employee, LocalDate date) {
        List<ShiftTime> shifts = shiftsFor(employee, date);
        if (shifts.isEmpty()) return "\u2013";
        List<String> lines = new ArrayList<>();
        for (ShiftTime t : shifts) lines.add(t.text());
        return String.join("\n", lines);
    }

    /** Total hours one person works in the week. */
    public double totalHours(String employee) {
        double sum = 0;
        Map<LocalDate, List<ShiftTime>> byDate = byEmployee.get(employee);
        if (byDate == null) return 0;
        for (List<ShiftTime> shifts : byDate.values()) for (ShiftTime t : shifts) sum += t.hours;
        return sum;
    }

    /** "16 h" or "16.5 h". */
    public static String hoursText(double hours) {
        return Math.abs(hours - Math.rint(hours)) < 0.05
                ? String.format(java.util.Locale.ENGLISH, "%.0f h", hours)
                : String.format(java.util.Locale.ENGLISH, "%.1f h", hours);
    }

    public boolean isHoliday(LocalDate date) { return holidays.containsKey(date); }

    public String holidayName(LocalDate date) { return holidays.get(date); }

    public int getAssignmentCount() { return assignmentCount; }

    /** "21 - 27 DEC 2026" style heading text, upper case like the posted timetables. */
    public String weekHeading() {
        return DashboardData.formatWeek(weekStart).toUpperCase(java.util.Locale.ENGLISH);
    }
}
