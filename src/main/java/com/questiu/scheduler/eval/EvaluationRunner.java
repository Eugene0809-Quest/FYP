package com.questiu.scheduler.eval;

import com.questiu.scheduler.model.RosterAssignment;
import com.questiu.scheduler.solver.SchedulingEngine;
import com.questiu.scheduler.solver.SolverWeights;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Runs the RQ3 experiment (report Section 3.10) and writes one CSV row per dataset and method:
 * the two rule-based baselines and the CP-SAT solver, scored with the same measures
 * (RosterMetrics). Uses synthetic data only and never touches the database.
 *
 * Arguments (all optional):
 *   --out FILE        CSV file to write                      (default evaluation_results.csv)
 *   --sizes 5,10,...  employee counts                        (default 5,10,15,20,25,30)
 *   --seeds N         number of seeds per size, 1..N         (default 10)
 *   --time SECONDS    solver time limit per run              (default 30)
 *   --workers N       solver threads, 0 = all cores          (default 0)
 *   --solver-seed N   fixed CP-SAT random seed               (default 1)
 *   --no-solver       baselines only (no OR-Tools needed)
 */
public final class EvaluationRunner {

    private static final String HEADER = "employees,seed,method,status,solve_ms,positions,unfilled,coverage_pct,"
            + "hard_violations,total_hours,spread_kitchen,spread_front,pref_granted,pref_avoided,"
            + "pref_violation_score,gross_pay,employer_cost,objective_rm";

    public static void main(String[] args) throws IOException {
        String out = "evaluation_results.csv";
        int[] sizes = {5, 10, 15, 20, 25, 30};
        int seeds = 10;
        double timeSeconds = 30;
        int workers = 0;
        int solverSeed = 1;
        boolean solver = true;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--out" -> out = args[++i];
                case "--sizes" -> sizes = java.util.Arrays.stream(args[++i].split(",")).mapToInt(Integer::parseInt).toArray();
                case "--seeds" -> seeds = Integer.parseInt(args[++i]);
                case "--time" -> timeSeconds = Double.parseDouble(args[++i]);
                case "--workers" -> workers = Integer.parseInt(args[++i]);
                case "--solver-seed" -> solverSeed = Integer.parseInt(args[++i]);
                case "--no-solver" -> solver = false;
                default -> throw new IllegalArgumentException("Unknown argument: " + args[i]);
            }
        }

        System.out.printf(Locale.ROOT, "Writing %s: sizes=%s, seeds=1..%d, solver=%s (time limit %.0f s, workers %d, seed %d)%n",
                out, java.util.Arrays.toString(sizes), seeds, solver, timeSeconds, workers, solverSeed);
        try (PrintWriter csv = new PrintWriter(Files.newBufferedWriter(Paths.get(out), StandardCharsets.UTF_8))) {
            csv.println(HEADER);
            for (int n : sizes) {
                for (int seed = 1; seed <= seeds; seed++) {
                    EvaluationDataset ds = DatasetGenerator.generate(n, seed);
                    for (BaselineScheduler.Strategy strategy : BaselineScheduler.Strategy.values()) {
                        List<RosterAssignment> roster = BaselineScheduler.build(ds, strategy);
                        write(csv, ds, strategy.name(), "BASELINE", 0, roster);
                    }
                    if (solver) {
                        SchedulingEngine engine = new SchedulingEngine().setRandomSeed(solverSeed).setNumWorkers(workers);
                        SchedulingEngine.SolveResult r = engine.solve(ds.employees, ds.shifts, ds.availability,
                                ds.preferences, ds.weekStart, ds.publicHolidays, SolverWeights.defaults(), timeSeconds);
                        List<RosterAssignment> roster = r.isFeasible() ? r.assignments : new ArrayList<>();
                        write(csv, ds, "CP_SAT", r.status.name(), r.solveTimeMillis, roster);
                    }
                    csv.flush();
                    System.out.printf(Locale.ROOT, "done: %d employees, seed %d%n", n, seed);
                }
            }
        }
        System.out.println("Finished. Results in " + out);
    }

    private static void write(PrintWriter csv, EvaluationDataset ds, String method, String status,
                              long solveMillis, List<RosterAssignment> roster) {
        RosterMetrics m = RosterMetrics.compute(ds, roster);
        csv.printf(Locale.ROOT, "%d,%d,%s,%s,%d,%d,%d,%.2f,%d,%.1f,%.1f,%.1f,%d,%d,%d,%.2f,%.2f,%.2f%n",
                ds.employeeCount, ds.seed, method, status, solveMillis, m.positions, m.unfilled, m.coveragePercent,
                m.hardViolations, m.totalHours, m.spreadKitchen, m.spreadFront, m.preferenceGranted,
                m.preferenceAvoided, m.preferenceViolationScore, m.grossPay, m.employerCost, m.objectiveRm);
    }
}
