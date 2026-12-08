package com.questiu.scheduler.eval;

import com.questiu.scheduler.model.Availability;
import com.questiu.scheduler.model.Employee;
import com.questiu.scheduler.model.EmploymentType;
import com.questiu.scheduler.model.Preference;
import com.questiu.scheduler.model.Shift;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Builds the synthetic datasets of the RQ3 evaluation (report Section 3.8). Everything is invented.
 *
 * For a given number of employees the staff, the shift demand and the availability are a fixed
 * function of that number, so they scale together as the report says. The seed only changes the
 * employee shift preferences. The same (employees, seed) always gives exactly the same dataset.
 *
 * Shape (the five-employee case matches the n = 5 seed data of the prototype):
 *  - about 60% Front-of-House (role 2) and 40% Kitchen (role 1), Front-of-House first;
 *  - every fifth employee is part-time (30-hour cap), the rest full-time (45-hour cap);
 *  - one lunch (11-15) and one dinner (18-22) shift per day per role, Monday to Sunday: 28 shifts;
 *  - staff needed per shift is chosen so that a role's demand is about 80% of its weekly capacity
 *    (the sum of its employees' hour caps), as in the n = 5 data (42 positions, 168 hours against
 *    210 hours of capacity); this stays between about 70% and 88% at every size;
 *  - everyone is available 11:00-22:00, except that every third employee has one day off;
 *  - 15% of the (employee, shift) pairs the employee could work carry a preference of -2, -1, +1 or +2;
 *  - the week is Monday 2 November 2026 with Sunday 8 November as a public holiday.
 */
public final class DatasetGenerator {

    public static final int KITCHEN = 1;
    public static final int FRONT_OF_HOUSE = 2;
    public static final LocalDate WEEK_START = LocalDate.of(2026, 11, 2);

    private static final double[] FRONT_RATES = {12.00, 12.50, 11.50, 15.00, 12.00, 13.00};
    private static final double[] KITCHEN_RATES = {13.00, 13.50, 15.00, 12.50, 14.00};
    private static final double DEMAND_SHARE_OF_CAPACITY = 0.80;
    private static final double HOURS_PER_POSITION = 14 * 4.0; // 14 shifts a week, 4 hours each
    private static final double PREFERENCE_SHARE = 0.15;
    private static final int[] PREFERENCE_LEVELS = {-2, -1, 1, 2};

    private DatasetGenerator() {}

    public static EvaluationDataset generate(int employeeCount, long seed) {
        if (employeeCount < 2) throw new IllegalArgumentException("At least 2 employees are needed.");
        int front = Math.max(1, (int) Math.round(0.6 * employeeCount));
        int kitchen = employeeCount - front;
        if (kitchen < 1) { front = employeeCount - 1; kitchen = 1; }

        List<Employee> employees = new ArrayList<>();
        for (int i = 1; i <= employeeCount; i++) {
            boolean isFront = i <= front;
            int indexInRole = isFront ? i - 1 : i - front - 1;
            double rate = isFront ? FRONT_RATES[indexInRole % FRONT_RATES.length]
                                  : KITCHEN_RATES[indexInRole % KITCHEN_RATES.length];
            boolean partTime = i % 5 == 0;
            employees.add(new Employee(i, (isFront ? "FOH-" : "Kitchen-") + (indexInRole + 1),
                    isFront ? FRONT_OF_HOUSE : KITCHEN,
                    BigDecimal.valueOf(rate).setScale(2),
                    partTime ? new BigDecimal("30.00") : new BigDecimal("45.00"),
                    true, "EVAL" + String.format("%04d", i),
                    partTime ? EmploymentType.PART_TIME : EmploymentType.FULL_TIME));
        }

        double frontCapacity = 0;
        double kitchenCapacity = 0;
        for (Employee e : employees) {
            if (e.getRoleId() == FRONT_OF_HOUSE) frontCapacity += e.getMaxWeeklyHours().doubleValue();
            else kitchenCapacity += e.getMaxWeeklyHours().doubleValue();
        }
        int needFront = Math.max(1, (int) Math.round(DEMAND_SHARE_OF_CAPACITY * frontCapacity / HOURS_PER_POSITION));
        int needKitchen = Math.max(1, (int) Math.round(DEMAND_SHARE_OF_CAPACITY * kitchenCapacity / HOURS_PER_POSITION));
        List<Shift> shifts = new ArrayList<>();
        int shiftId = 1;
        int[][] roles = {{FRONT_OF_HOUSE, needFront}, {KITCHEN, needKitchen}};
        int[][] windows = {{11, 15}, {18, 22}};
        for (int[] role : roles) {
            for (int[] window : windows) {
                for (int day = 1; day <= 7; day++) {
                    shifts.add(new Shift(shiftId++, day, LocalTime.of(window[0], 0), LocalTime.of(window[1], 0),
                            role[0], role[1]));
                }
            }
        }

        List<Availability> availability = new ArrayList<>();
        for (Employee e : employees) {
            int dayOff = e.getEmployeeId() % 3 == 0 ? (e.getEmployeeId() * 2) % 7 + 1 : -1;
            for (int day = 1; day <= 7; day++) {
                if (day != dayOff) {
                    availability.add(new Availability(e.getEmployeeId(), day, LocalTime.of(11, 0), LocalTime.of(22, 0)));
                }
            }
        }

        Random rng = new Random(seed * 1_000_003L + employeeCount);
        List<Preference> preferences = new ArrayList<>();
        for (Employee e : employees) {
            for (Shift s : shifts) {
                boolean couldWork = e.getRoleId() == s.getRequiredRoleId()
                        && availability.stream().anyMatch(a -> a.getEmployeeId() == e.getEmployeeId() && a.covers(s));
                if (couldWork && rng.nextDouble() < PREFERENCE_SHARE) {
                    preferences.add(new Preference(e.getEmployeeId(), s.getShiftId(),
                            PREFERENCE_LEVELS[rng.nextInt(PREFERENCE_LEVELS.length)]));
                }
            }
        }

        return new EvaluationDataset(employeeCount, seed, employees, shifts, availability, preferences,
                WEEK_START, Set.of(LocalDate.of(2026, 11, 8)));
    }
}
