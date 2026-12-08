package com.questiu.scheduler.eval;

import com.questiu.scheduler.model.Availability;
import com.questiu.scheduler.model.Employee;
import com.questiu.scheduler.model.RosterAssignment;
import com.questiu.scheduler.model.Shift;
import com.questiu.scheduler.solver.WorkingDayRule;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The rule-based baselines of the RQ3 comparison (report Section 3.10): rosters a careful manager
 * could build by following a simple rule, without any optimisation. Both go through the shifts in
 * calendar order and give each position to the first person who is allowed to take it. "Allowed"
 * means every hard rule holds: right role, available, not already on that shift, no overlap,
 * within the weekly hour cap and still at least one rest day.
 *
 *  - FIRST_FIT       candidates in employee-number order (the order of the staff list);
 *  - CHEAPEST_FIRST  candidates in order of hourly rate (a greedy wage-saving rule).
 *
 * Neither looks ahead, so they may leave positions unfilled that the solver can fill, and neither
 * balances hours between people. Both are deterministic.
 */
public final class BaselineScheduler {

    public enum Strategy { FIRST_FIT, CHEAPEST_FIRST }

    private BaselineScheduler() {}

    public static List<RosterAssignment> build(EvaluationDataset ds, Strategy strategy) {
        List<Employee> candidates = new ArrayList<>(ds.employees);
        if (strategy == Strategy.CHEAPEST_FIRST) {
            candidates.sort(Comparator.comparing(Employee::getHourlyRate).thenComparingInt(Employee::getEmployeeId));
        } else {
            candidates.sort(Comparator.comparingInt(Employee::getEmployeeId));
        }
        List<Shift> ordered = new ArrayList<>(ds.shifts);
        ordered.sort(Comparator.comparingInt(Shift::getDayOfWeek)
                .thenComparing(Shift::getStartTime).thenComparingInt(Shift::getShiftId));

        Map<Integer, List<Availability>> availabilityByEmployee = ds.availability.stream()
                .collect(Collectors.groupingBy(Availability::getEmployeeId));
        Map<Integer, List<Shift>> assignedShifts = new HashMap<>();
        Map<Integer, Double> hours = new HashMap<>();
        Map<Integer, Set<Integer>> days = new HashMap<>();
        List<RosterAssignment> roster = new ArrayList<>();

        for (Shift s : ordered) {
            for (int position = 0; position < s.getStaffNeeded(); position++) {
                for (Employee e : candidates) {
                    int id = e.getEmployeeId();
                    List<Shift> mine = assignedShifts.computeIfAbsent(id, k -> new ArrayList<>());
                    if (e.getRoleId() != s.getRequiredRoleId()) continue;
                    if (availabilityByEmployee.getOrDefault(id, List.of()).stream().noneMatch(a -> a.covers(s))) continue;
                    if (mine.stream().anyMatch(other -> other.getShiftId() == s.getShiftId() || other.overlapsWith(s))) continue;
                    if (hours.getOrDefault(id, 0.0) + s.durationHours() > e.getMaxWeeklyHours().doubleValue() + 1e-9) continue;
                    Set<Integer> workedDays = days.computeIfAbsent(id, k -> new HashSet<>());
                    if (!workedDays.contains(s.getDayOfWeek())
                            && workedDays.size() >= WorkingDayRule.MAX_WORKING_DAYS_PER_WEEK) continue;
                    mine.add(s);
                    hours.merge(id, s.durationHours(), Double::sum);
                    workedDays.add(s.getDayOfWeek());
                    roster.add(new RosterAssignment(id, s.getShiftId()));
                    break;
                }
            }
        }
        return roster;
    }
}
