package com.questiu.scheduler.ui;

import com.questiu.scheduler.model.UserRole;
import org.junit.jupiter.api.Test;


import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccessPolicyTest {

    @Test
    void managerNeverSeesPay() {
        assertFalse(AccessPolicy.seesPay(UserRole.MANAGER));
        assertFalse(AccessPolicy.screens(UserRole.MANAGER).contains(AdminShell.Screen.PAYROLL));
        assertFalse(AccessPolicy.screens(UserRole.MANAGER).contains(AdminShell.Screen.WEIGHTS));
    }

    @Test
    void hrSeesPayButDoesNotManageTime() {
        assertTrue(AccessPolicy.seesPay(UserRole.HR));
        assertFalse(AccessPolicy.managesTime(UserRole.HR));
        assertFalse(AccessPolicy.screens(UserRole.HR).contains(AdminShell.Screen.ROSTER));
        assertFalse(AccessPolicy.screens(UserRole.HR).contains(AdminShell.Screen.LEAVE));
    }

    @Test
    void managerManagesTime() {
        assertTrue(AccessPolicy.managesTime(UserRole.MANAGER));
        assertTrue(AccessPolicy.screens(UserRole.MANAGER).contains(AdminShell.Screen.ROSTER));
        assertTrue(AccessPolicy.screens(UserRole.MANAGER).contains(AdminShell.Screen.LEAVE));
    }

    @Test
    void adminSeesPayButChangesNeitherRosterNorStaffRecords() {
        assertTrue(AccessPolicy.seesPay(UserRole.ADMIN));
        assertFalse(AccessPolicy.managesTime(UserRole.ADMIN));
        assertFalse(AccessPolicy.managesStaffRecords(UserRole.ADMIN));
        assertFalse(AccessPolicy.screens(UserRole.ADMIN).contains(AdminShell.Screen.ROSTER));
    }

    @Test
    void onlyAdminHasSystemSetupAndAllThreeHaveFeedback() {
        for (UserRole role : new UserRole[]{UserRole.ADMIN, UserRole.MANAGER, UserRole.HR}) {
            assertTrue(AccessPolicy.screens(role).contains(AdminShell.Screen.FEEDBACK));
            assertEquals(role == UserRole.ADMIN, AccessPolicy.screens(role).contains(AdminShell.Screen.ACCOUNTS));
        }
    }

    @Test
    void staffHaveNoDeskScreens() {
        assertTrue(AccessPolicy.screens(UserRole.STAFF).isEmpty());
        assertFalse(AccessPolicy.seesPay(UserRole.STAFF));
    }
}
