package com.questiu.scheduler.ui;

/**
 * Wording of the status line under the Employees buttons. The table lists
 * every employee including deactivated ones (shown greyed out), so the line
 * says how many of them are active and how many are not, instead of one
 * total that a reader could mistake for "people who can be rostered".
 */
public final class EmployeeCountText {

    private EmployeeCountText() {}

    public static String describe(long active, long inactive) {
        long total = active + inactive;
        if (inactive == 0) {
            return total + " employee(s) loaded, all active.";
        }
        return total + " employee(s) loaded: " + active + " active, " + inactive + " inactive.";
    }
}
