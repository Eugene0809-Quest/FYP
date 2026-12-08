package com.questiu.scheduler.eval;

import com.questiu.scheduler.model.Availability;
import com.questiu.scheduler.model.Employee;
import com.questiu.scheduler.model.EmploymentType;
import com.questiu.scheduler.model.Preference;
import com.questiu.scheduler.model.RosterAssignment;
import com.questiu.scheduler.model.Shift;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The RQ3 experiment harness: datasets, baselines, metrics and the CSV runner. No OR-Tools needed. */
class EvaluationHarnessTest {

    private static final int[] SIZES = {5, 10, 15, 20, 25, 30};

    @Test
    void theSameSizeAndSeedAlwaysGiveTheSameDataset() {
        EvaluationDataset a = DatasetGenerator.generate(15, 3);
        EvaluationDataset b = DatasetGenerator.generate(15, 3);
        assertEquals(a.preferences.size(), b.preferences.size());
        for (int i = 0; i < a.preferences.size(); i++) {
            assertEquals(a.preferences.get(i).getEmployeeId(), b.preferences.get(i).getEmployeeId());
            assertEquals(a.preferences.get(i).getShiftId(), b.preferences.get(i).getShiftId());
            assertEquals(a.preferences.get(i).getLevel(), b.preferences.get(i).getLevel());
        }
    }

    @Test
    void theFiveEmployeeDatasetMatchesThePrototypeShape() {
        EvaluationDataset ds = DatasetGenerator.generate(5, 1);
        assertEquals(5, ds.employees.size());
        assertEquals(3, ds.employees.stream().filter(e -> e.getRoleId() == DatasetGenerator.FRONT_OF_HOUSE).count());
        assertEquals(2, ds.employees.stream().filter(e -> e.getRoleId() == DatasetGenerator.KITCHEN).count());
        assertEquals(28, ds.shifts.size(), "2 roles x 2 shifts x 7 days");
        assertEquals(42, ds.totalPositions(), "Front-of-House needs 2 and Kitchen 1 per shift, as in the n = 5 data");
        Employee fifth = ds.employees.get(4);
        assertEquals(EmploymentType.PART_TIME, fifth.getEmploymentType());
        assertEquals(0, new BigDecimal("30.00").compareTo(fifth.getMaxWeeklyHours()));
    }

    @Test
    void seedsChangeOnlyThePreferences() {
        EvaluationDataset one = DatasetGenerator.generate(10, 1);
        EvaluationDataset two = DatasetGenerator.generate(10, 2);
        assertEquals(one.employees.size(), two.employees.size());
        assertEquals(one.shifts.size(), two.shifts.size());
        assertEquals(one.availability.size(), two.availability.size());
        assertEquals(one.totalPositions(), two.totalPositions());
        assertFalse(one.preferences.isEmpty());
        boolean differ = one.preferences.size() != two.preferences.size();
        for (int i = 0; !differ && i < one.preferences.size(); i++) {
            differ = one.preferences.get(i).getShiftId() != two.preferences.get(i).getShiftId()
                    || one.preferences.get(i).getLevel() != two.preferences.get(i).getLevel();
        }
        assertTrue(differ, "different seeds give different preferences");
    }

    @Test
    void demandStaysWellBelowCapacityAtEverySize() {
        for (int n : SIZES) {
            EvaluationDataset ds = DatasetGenerator.generate(n, 1);
            for (int role : new int[]{DatasetGenerator.KITCHEN, DatasetGenerator.FRONT_OF_HOUSE}) {
                double demandHours = ds.shifts.stream().filter(s -> s.getRequiredRoleId() == role)
                        .mapToDouble(s -> s.getStaffNeeded() * s.durationHours()).sum();
                double capacity = ds.employees.stream().filter(e -> e.getRoleId() == role)
                        .mapToDouble(e -> e.getMaxWeeklyHours().doubleValue()).sum();
                assertTrue(demandHours <= 0.9 * capacity,
                        "n=" + n + " role " + role + ": demand " + demandHours + " h vs capacity " + capacity + " h");
                assertTrue(demandHours >= 0.6 * capacity,
                        "n=" + n + " role " + role + ": demand " + demandHours + " h is far below capacity " + capacity + " h");
            }
        }
    }

    @Test
    void baselinesBreakNoHardRuleAtAnySize() {
        for (int n : SIZES) {
            for (int seed = 1; seed <= 3; seed++) {
                EvaluationDataset ds = DatasetGenerator.generate(n, seed);
                for (BaselineScheduler.Strategy strategy : BaselineScheduler.Strategy.values()) {
                    RosterMetrics m = RosterMetrics.compute(ds, BaselineScheduler.build(ds, strategy));
                    assertEquals(0, m.hardViolations, strategy + " n=" + n + " seed=" + seed);
                    assertTrue(m.coveragePercent > 50.0, strategy + " n=" + n + " fills most positions");
                }
            }
        }
    }

    @Test
    void baselinesAreDeterministicAndTheTwoRulesDiffer() {
        EvaluationDataset ds = DatasetGenerator.generate(5, 1);
        List<RosterAssignment> first = BaselineScheduler.build(ds, BaselineScheduler.Strategy.FIRST_FIT);
        List<RosterAssignment> again = BaselineScheduler.build(ds, BaselineScheduler.Strategy.FIRST_FIT);
        List<RosterAssignment> cheapest = BaselineScheduler.build(ds, BaselineScheduler.Strategy.CHEAPEST_FIRST);
        assertEquals(first.size(), again.size());
        for (int i = 0; i < first.size(); i++) {
            assertEquals(first.get(i).getEmployeeId(), again.get(i).getEmployeeId());
            assertEquals(first.get(i).getShiftId(), again.get(i).getShiftId());
        }
        boolean differ = first.size() != cheapest.size();
        for (int i = 0; !differ && i < first.size(); i++) {
            differ = first.get(i).getEmployeeId() != cheapest.get(i).getEmployeeId();
        }
        assertTrue(differ, "first-fit and cheapest-first give different rosters");
    }

    @Test
    void metricsMatchAHandCalculatedRoster() {
        // One RM10/h full-time employee (Front-of-House), one Monday lunch shift of 4 hours needing 2 people,
        // a +2 preference for it. She works it alone: wages RM40, one position unfilled, preference granted.
        Employee e = new Employee(1, "Solo", DatasetGenerator.FRONT_OF_HOUSE, new BigDecimal("10.00"),
                new BigDecimal("45.00"), true, "1", EmploymentType.FULL_TIME);
        Shift s = new Shift(1, 1, LocalTime.of(11, 0), LocalTime.of(15, 0), DatasetGenerator.FRONT_OF_HOUSE, 2);
        EvaluationDataset ds = new EvaluationDataset(1, 1, List.of(e), List.of(s),
                List.of(new Availability(1, 1, LocalTime.of(11, 0), LocalTime.of(22, 0))),
                List.of(new Preference(1, 1, 2)), LocalDate.of(2026, 11, 2), Set.of());
        RosterMetrics m = RosterMetrics.compute(ds, List.of(new RosterAssignment(1, 1)));
        assertEquals(2, m.positions);
        assertEquals(1, m.unfilled);
        assertEquals(50.0, m.coveragePercent, 1e-9);
        assertEquals(0, m.hardViolations);
        assertEquals(4.0, m.totalHours, 1e-9);
        assertEquals(0.0, m.spreadFront, 1e-9);
        assertEquals(1, m.preferenceGranted);
        assertEquals(0, m.preferenceAvoided);
        assertEquals(40.00, m.grossPay, 1e-9);
        assertTrue(m.employerCost > m.grossPay, "employer contributions are on top of wages");
        // objective = wages 40 + fairness 0 + 1 unfilled x 10,000 - 2 x preference level 2 = 10,036
        assertEquals(10_036.00, m.objectiveRm, 1e-9);
    }

    @Test
    void theRunnerWritesAHeaderAndOneRowPerMethod() throws Exception {
        Path csv = Files.createTempFile("evaluation", ".csv");
        try {
            EvaluationRunner.main(new String[]{"--no-solver", "--sizes", "5", "--seeds", "2", "--out", csv.toString()});
            List<String> lines = Files.readAllLines(csv, StandardCharsets.UTF_8);
            assertTrue(lines.get(0).startsWith("employees,seed,method,status,solve_ms,"));
            assertEquals(1 + 2 * 2, lines.size(), "header + 2 seeds x 2 baselines");
            assertTrue(lines.stream().anyMatch(l -> l.contains(",FIRST_FIT,BASELINE,")));
            assertTrue(lines.stream().anyMatch(l -> l.contains(",CHEAPEST_FIRST,BASELINE,")));
            assertNotEquals(-1, lines.get(1).indexOf(",42,"), "n = 5 has 42 positions");
        } finally {
            Files.deleteIfExists(csv);
        }
    }
}
