package com.questiu.scheduler.eval;

import com.questiu.scheduler.model.Availability;
import com.questiu.scheduler.model.Employee;
import com.questiu.scheduler.model.PayrollRecord;
import com.questiu.scheduler.model.Preference;
import com.questiu.scheduler.model.RosterAssignment;
import com.questiu.scheduler.model.Shift;
import com.questiu.scheduler.payroll.PayrollCalculator;
import com.questiu.scheduler.solver.ComplianceChecker;
import com.questiu.scheduler.solver.PreferenceScorer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The evaluation measures of report Table 3.11, computed the same way for every roster (the solver's
 * or a baseline's) so they can be compared fairly:
 * coverage, hard-rule violations, fairness (hours spread within each role), preferences, wages and
 * employer cost from the payroll calculator, and the weighted objective in ringgit.
 *
 * objectiveRm is the objective the solver minimises, evaluated at the default weights:
 * gross pay + RM5 x (hours spread, summed over the two roles) + RM10,000 x unfilled positions
 * - RM2 x the preference levels of the shifts people were given. Lower is better.
 */
public final class RosterMetrics {

    public final int positions;
    public final int unfilled;
    public final double coveragePercent;
    public final int hardViolations;
    public final double totalHours;
    public final double spreadKitchen;
    public final double spreadFront;
    public final int preferenceGranted;
    public final int preferenceAvoided;
    public final int preferenceViolationScore;
    public final double grossPay;
    public final double employerCost;
    public final double objectiveRm;

    private RosterMetrics(int positions, int unfilled, double coveragePercent, int hardViolations, double totalHours,
                          double spreadKitchen, double spreadFront, int preferenceGranted, int preferenceAvoided,
                          int preferenceViolationScore, double grossPay, double employerCost, double objectiveRm) {
        this.positions = positions;
        this.unfilled = unfilled;
        this.coveragePercent = coveragePercent;
        this.hardViolations = hardViolations;
        this.totalHours = totalHours;
        this.spreadKitchen = spreadKitchen;
        this.spreadFront = spreadFront;
        this.preferenceGranted = preferenceGranted;
        this.preferenceAvoided = preferenceAvoided;
        this.preferenceViolationScore = preferenceViolationScore;
        this.grossPay = grossPay;
        this.employerCost = employerCost;
        this.objectiveRm = objectiveRm;
    }

    public static RosterMetrics compute(EvaluationDataset ds, List<RosterAssignment> roster) {
        Map<Integer, Shift> shiftsById = ds.shifts.stream().collect(Collectors.toMap(Shift::getShiftId, s -> s));
        ComplianceChecker.Report audit = ComplianceChecker.check(
                ds.employees, ds.shifts, ds.availability, roster, ds.leaveDays, ds.weekStart);

        Map<Integer, Double> hours = new HashMap<>();
        double totalHours = 0;
        for (RosterAssignment a : roster) {
            Shift s = shiftsById.get(a.getShiftId());
            hours.merge(a.getEmployeeId(), s.durationHours(), Double::sum);
            totalHours += s.durationHours();
        }

        double spreadKitchen = spread(ds, hours, DatasetGenerator.KITCHEN);
        double spreadFront = spread(ds, hours, DatasetGenerator.FRONT_OF_HOUSE);

        PreferenceScorer.Result prefs = PreferenceScorer.score(roster, ds.preferences);
        Map<String, Integer> levelByPair = new HashMap<>();
        for (Preference p : ds.preferences) levelByPair.put(p.getEmployeeId() + "_" + p.getShiftId(), p.getLevel());
        int levelSum = 0;
        for (RosterAssignment a : roster) levelSum += levelByPair.getOrDefault(a.getEmployeeId() + "_" + a.getShiftId(), 0);

        List<PayrollRecord> payroll = new PayrollCalculator()
                .calculate(ds.employees, shiftsById, roster, ds.weekStart, ds.publicHolidays);
        double gross = payroll.stream().mapToDouble(r -> r.getTotalPay().doubleValue()).sum();
        double employer = payroll.stream().mapToDouble(r -> r.getStatutory().getEmployerTotalCost().doubleValue()).sum();

        double objective = gross + 5.0 * (spreadKitchen + spreadFront) + 10_000.0 * audit.unfilledPositions - 2.0 * levelSum;
        return new RosterMetrics(audit.totalPositions, audit.unfilledPositions, audit.coveragePercent(),
                audit.hardViolations, totalHours, spreadKitchen, spreadFront, prefs.preferredGranted,
                prefs.avoidedImposed, prefs.violationScore, round2(gross), round2(employer), round2(objective));
    }

    /** Most minus fewest weekly hours among the people of one role who could work at least one shift. */
    private static double spread(EvaluationDataset ds, Map<Integer, Double> hours, int roleId) {
        double max = Double.NEGATIVE_INFINITY;
        double min = Double.POSITIVE_INFINITY;
        for (Employee e : ds.employees) {
            if (e.getRoleId() != roleId || !canWorkAnyShift(ds, e)) continue;
            double h = hours.getOrDefault(e.getEmployeeId(), 0.0);
            max = Math.max(max, h);
            min = Math.min(min, h);
        }
        return max == Double.NEGATIVE_INFINITY ? 0.0 : max - min;
    }

    private static boolean canWorkAnyShift(EvaluationDataset ds, Employee e) {
        for (Shift s : ds.shifts) {
            if (e.getRoleId() != s.getRequiredRoleId()) continue;
            for (Availability a : ds.availability) {
                if (a.getEmployeeId() == e.getEmployeeId() && a.covers(s)) return true;
            }
        }
        return false;
    }

    private static double round2(double v) { return Math.round(v * 100.0) / 100.0; }
}
