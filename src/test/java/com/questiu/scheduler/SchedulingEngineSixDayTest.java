package com.questiu.scheduler;

import com.questiu.scheduler.model.Availability;
import com.questiu.scheduler.model.Employee;
import com.questiu.scheduler.model.EmploymentType;
import com.questiu.scheduler.model.RosterAssignment;
import com.questiu.scheduler.model.Shift;
import com.questiu.scheduler.solver.ComplianceChecker;
import com.questiu.scheduler.solver.SchedulingEngine;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The optional six-day week: full-time 6 days, part-time at least 3, staff needed is a minimum. */
class SchedulingEngineSixDayTest {

    private static Employee employee(int id, String rate) {
        return new Employee(id, "Emp" + id, 1, new BigDecimal(rate),
                new BigDecimal("45.00"), true, "1234567890", EmploymentType.FULL_TIME);
    }

    private static List<Availability> everyDay(int employeeId, int days) {
        List<Availability> list = new ArrayList<>();
        for (int day = 1; day <= days; day++) {
            list.add(new Availability(employeeId, day, LocalTime.of(11, 0), LocalTime.of(22, 0)));
        }
        return list;
    }

    /** One four-hour lunch a day, Monday to Sunday, needing one person. */
    private static List<Shift> week() {
        List<Shift> shifts = new ArrayList<>();
        for (int day = 1; day <= 7; day++) {
            shifts.add(new Shift(day, day, LocalTime.of(11, 0), LocalTime.of(15, 0), 1, 1));
        }
        return shifts;
    }

    private static long daysOf(SchedulingEngine.SolveResult r, int employeeId) {
        return r.assignments.stream().filter(a -> a.getEmployeeId() == employeeId)
                .map(RosterAssignment::getShiftId).distinct().count();
    }

    private static Employee partTimer(int id) {
        return new Employee(id, "Emp" + id, 1, new BigDecimal("12.00"),
                new BigDecimal("30.00"), true, "1234567890", EmploymentType.PART_TIME);
    }

    private static SchedulingEngine.SolveResult solve(boolean sixDays, List<Employee> staff, int availableDays) {
        List<Availability> availability = new ArrayList<>();
        for (Employee e : staff) availability.addAll(everyDay(e.getEmployeeId(), availableDays));
        return new SchedulingEngine().setEveryoneWorksSixDays(sixDays)
                .solve(staff, week(), availability, 10.0);
    }

    @Test
    void everyFullTimerGetsSixDaysEvenWhenOnlyOnePersonIsNeeded() {
        SchedulingEngine.SolveResult r = solve(true,
                List.of(employee(1, "10.00"), employee(2, "30.00"), employee(3, "30.00")), 7);
        assertEquals(6, daysOf(r, 1));
        assertEquals(6, daysOf(r, 2));
        assertEquals(6, daysOf(r, 3));
        assertEquals(0, r.totalUnfilled);
        List<Employee> staff = List.of(employee(1, "10.00"), employee(2, "30.00"), employee(3, "30.00"));
        List<Availability> availability = new ArrayList<>();
        for (Employee e : staff) availability.addAll(everyDay(e.getEmployeeId(), 7));
        assertEquals(0, ComplianceChecker.check(staff, week(), availability, r.assignments,
                null, null, true).hardViolations, "extra people are allowed with the six-day week");
        assertTrue(ComplianceChecker.check(staff, week(), availability, r.assignments,
                null, null).hardViolations > 0, "and still reported without it");
    }

    @Test
    void partTimerIsFlexibleAndGetsThreeDays() {
        SchedulingEngine.SolveResult r = solve(true, List.of(employee(1, "10.00"), partTimer(2)), 7);
        assertEquals(6, daysOf(r, 1));
        assertEquals(3, daysOf(r, 2));
    }

    @Test
    void someoneAvailableFourDaysGetsFour() {
        SchedulingEngine.SolveResult r = solve(true, List.of(employee(1, "10.00")), 4);
        assertEquals(4, daysOf(r, 1));
    }

    @Test
    void withTheRuleOffTheStaffNumberIsStillExact() {
        SchedulingEngine.SolveResult r = solve(false,
                List.of(employee(1, "10.00"), employee(2, "30.00"), employee(3, "30.00")), 7);
        assertEquals(7, r.assignments.size());
    }
}
