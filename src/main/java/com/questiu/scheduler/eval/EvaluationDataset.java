package com.questiu.scheduler.eval;

import com.questiu.scheduler.model.Availability;
import com.questiu.scheduler.model.Employee;
import com.questiu.scheduler.model.Preference;
import com.questiu.scheduler.model.Shift;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** One synthetic test case for the RQ3 evaluation: everything a roster needs, held in memory (no database). */
public final class EvaluationDataset {
    public final int employeeCount;
    public final long seed;
    public final List<Employee> employees;
    public final List<Shift> shifts;
    public final List<Availability> availability;
    public final List<Preference> preferences;
    public final LocalDate weekStart;
    public final Set<LocalDate> publicHolidays;
    /** employeeId -> days on approved leave; empty in the generated datasets. */
    public final Map<Integer, Set<Integer>> leaveDays;

    EvaluationDataset(int employeeCount, long seed, List<Employee> employees, List<Shift> shifts,
                      List<Availability> availability, List<Preference> preferences,
                      LocalDate weekStart, Set<LocalDate> publicHolidays) {
        this.employeeCount = employeeCount;
        this.seed = seed;
        this.employees = employees;
        this.shifts = shifts;
        this.availability = availability;
        this.preferences = preferences;
        this.weekStart = weekStart;
        this.publicHolidays = publicHolidays;
        this.leaveDays = Map.of();
    }

    /** Total staff positions in the week (sum of every shift's staff needed). */
    public int totalPositions() {
        return shifts.stream().mapToInt(Shift::getStaffNeeded).sum();
    }
}
