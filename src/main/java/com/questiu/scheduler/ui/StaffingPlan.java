package com.questiu.scheduler.ui;

import com.questiu.scheduler.model.Shift;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The numbers on the Staffing Needs page: how many people each weekly shift
 * needs, with the edits not yet saved. No JavaFX and no database, so it can be
 * unit tested.
 */
public class StaffingPlan {

    public static final int MIN = 1;
    public static final int MAX = 30;

    /** A time of day that shifts use, such as 11:00 to 15:00. */
    public record Slot(LocalTime start, LocalTime end) {
    }

    private final List<Shift> shifts;
    private final Map<Integer, Integer> saved = new LinkedHashMap<>();
    private final Map<Integer, Integer> edited = new LinkedHashMap<>();

    public StaffingPlan(List<Shift> shifts) {
        this.shifts = shifts;
        for (Shift s : shifts) {
            saved.put(s.getShiftId(), s.getStaffNeeded());
        }
        edited.putAll(saved);
    }

    /** The whole number typed, or null unless it is between MIN and MAX. */
    public static Integer parse(String text) {
        try {
            int value = Integer.parseInt(text.trim());
            return value >= MIN && value <= MAX ? value : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    public List<Slot> slots() {
        return shifts.stream()
                .map(s -> new Slot(s.getStartTime(), s.getEndTime()))
                .distinct()
                .sorted((a, b) -> a.start().equals(b.start())
                        ? a.end().compareTo(b.end()) : a.start().compareTo(b.start()))
                .toList();
    }

    /** The shift for this day (1 = Monday), time and department, or null if there is none. */
    public Shift shiftAt(int day, Slot slot, int roleId) {
        for (Shift s : shifts) {
            if (s.getDayOfWeek() == day && s.getRequiredRoleId() == roleId
                    && s.getStartTime().equals(slot.start()) && s.getEndTime().equals(slot.end())) {
                return s;
            }
        }
        return null;
    }

    public int get(int shiftId) {
        return edited.get(shiftId);
    }

    public void set(int shiftId, int value) {
        if (value < MIN || value > MAX) {
            throw new IllegalArgumentException("Enter a number from " + MIN + " to " + MAX + ".");
        }
        edited.put(shiftId, value);
    }

    /** Only the shifts whose number differs from the saved one: shift id to new number. */
    public Map<Integer, Integer> changes() {
        Map<Integer, Integer> changes = new LinkedHashMap<>();
        edited.forEach((id, value) -> {
            if (!Objects.equals(value, saved.get(id))) changes.put(id, value);
        });
        return changes;
    }

    public void undo() {
        edited.putAll(saved);
    }

    public void markSaved() {
        saved.putAll(edited);
    }

    /** Gives every other day Monday's numbers, matched by time and department. */
    public void copyMondayToAll() {
        for (Shift s : shifts) {
            Shift monday = shiftAt(1, new Slot(s.getStartTime(), s.getEndTime()), s.getRequiredRoleId());
            if (monday != null) edited.put(s.getShiftId(), edited.get(monday.getShiftId()));
        }
    }

    /** Places to fill on one day. A person working two shifts fills two places. */
    public int placesOn(int day) {
        return shifts.stream().filter(s -> s.getDayOfWeek() == day)
                .mapToInt(s -> edited.get(s.getShiftId())).sum();
    }

    public int totalPlaces() {
        return edited.values().stream().mapToInt(Integer::intValue).sum();
    }

    public double totalHours() {
        return shifts.stream().mapToDouble(s -> s.durationHours() * edited.get(s.getShiftId())).sum();
    }

    /** One line for each department where some shift needs more people than it has. */
    public List<String> warnings(Map<Integer, String> departments, Map<Integer, Integer> activeStaff) {
        List<String> warnings = new ArrayList<>();
        departments.forEach((roleId, name) -> {
            int have = activeStaff.getOrDefault(roleId, 0);
            boolean short_ = shifts.stream().anyMatch(s ->
                    s.getRequiredRoleId() == roleId && edited.get(s.getShiftId()) > have);
            if (short_) {
                warnings.add(name + ": some shifts need more than its " + have
                        + " active staff, so places will be left unfilled.");
            }
        });
        return warnings;
    }
}
