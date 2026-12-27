package com.questiu.scheduler.ui;

import com.questiu.scheduler.model.UserRole;

import java.util.EnumSet;
import java.util.Set;

/**
 * Who may see and do what. The manager looks after time and never sees money,
 * HR looks after money and staff records, and the admin (owner) sees both
 * without changing them, sends feedback and looks after system setup.
 * This limits the screens; it is not a database permission.
 */
public final class AccessPolicy {

    private AccessPolicy() {}

    /** Pay, hourly rates, bank and statutory numbers. */
    public static boolean seesPay(UserRole role) {
        return role == UserRole.ADMIN || role == UserRole.HR;
    }

    /** Generate, save, publish and delete rosters; leave, availability and staff logins. */
    public static boolean managesTime(UserRole role) {
        return role == UserRole.MANAGER;
    }

    /** Register, edit and deactivate employees; add or remove holidays. */
    public static boolean managesStaffRecords(UserRole role) {
        return role == UserRole.HR;
    }

    /** The sidebar screens of one role. */
    public static Set<AdminShell.Screen> screens(UserRole role) {
        if (role == UserRole.ADMIN) {
            return EnumSet.of(AdminShell.Screen.DASHBOARD, AdminShell.Screen.PAYROLL, AdminShell.Screen.SAVED,
                    AdminShell.Screen.HOLIDAYS, AdminShell.Screen.EMPLOYEES, AdminShell.Screen.FEEDBACK,
                    AdminShell.Screen.WEIGHTS, AdminShell.Screen.ACCOUNTS);
        }
        if (role == UserRole.MANAGER) {
            return EnumSet.of(AdminShell.Screen.DASHBOARD, AdminShell.Screen.ROSTER, AdminShell.Screen.SAVED,
                    AdminShell.Screen.STAFFING, AdminShell.Screen.HOLIDAYS, AdminShell.Screen.EMPLOYEES,
                    AdminShell.Screen.LEAVE, AdminShell.Screen.FEEDBACK);
        }
        if (role == UserRole.HR) {
            return EnumSet.of(AdminShell.Screen.DASHBOARD, AdminShell.Screen.PAYROLL, AdminShell.Screen.SAVED,
                    AdminShell.Screen.HOLIDAYS, AdminShell.Screen.EMPLOYEES, AdminShell.Screen.FEEDBACK);
        }
        return EnumSet.noneOf(AdminShell.Screen.class);
    }
}
