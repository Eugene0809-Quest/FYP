package com.questiu.scheduler.ui;

import com.questiu.scheduler.model.Shift;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class StaffingPlanTest {

    private static Shift shift(int id, int day, int start, int role, int needed) {
        return new Shift(id, day, LocalTime.of(start, 0), LocalTime.of(start + 4, 0), role, needed);
    }

    // Monday and Tuesday, lunch: department 1 and department 2
    private static StaffingPlan plan() {
        return new StaffingPlan(List.of(shift(1, 1, 11, 1, 2), shift(2, 1, 11, 2, 1),
                shift(3, 2, 11, 1, 5), shift(4, 2, 11, 2, 1), shift(5, 2, 18, 1, 3)));
    }

    @Test
    void onlyNumbersFromOneToThirtyAreAccepted() {
        assertEquals(1, StaffingPlan.parse("1"));
        assertEquals(30, StaffingPlan.parse(" 30 "));
        assertNull(StaffingPlan.parse("0"));
        assertNull(StaffingPlan.parse("-2"));
        assertNull(StaffingPlan.parse("31"));
        assertNull(StaffingPlan.parse(""));
        assertThrows(IllegalArgumentException.class, () -> plan().set(1, 0));
        assertThrows(IllegalArgumentException.class, () -> plan().set(1, 31));
    }

    @Test
    void totalsFollowTheEdits() {
        StaffingPlan plan = plan();
        assertEquals(3, plan.placesOn(1));
        assertEquals(12, plan.totalPlaces());
        plan.set(1, 4);
        assertEquals(14, plan.totalPlaces());
        assertEquals(56.0, plan.totalHours());
    }

    @Test
    void changesListOnlyWhatDiffersAndUndoClearsThem() {
        StaffingPlan plan = plan();
        plan.set(1, 4);
        plan.set(2, 1);
        assertEquals(Map.of(1, 4), plan.changes());
        plan.undo();
        assertTrue(plan.changes().isEmpty());
        plan.set(1, 4);
        plan.markSaved();
        assertTrue(plan.changes().isEmpty());
        assertEquals(4, plan.get(1));
    }

    @Test
    void copyMondayMatchesTimeAndDepartment() {
        StaffingPlan plan = plan();
        plan.copyMondayToAll();
        assertEquals(2, plan.get(3));
        assertEquals(1, plan.get(4));
        assertEquals(3, plan.get(5)); // Monday has no dinner to copy from
    }

    @Test
    void warnsOnlyForADepartmentThatIsTooSmall() {
        List<String> warnings = plan().warnings(Map.of(1, "Front", 2, "Kitchen"), Map.of(1, 4, 2, 1));
        assertEquals(1, warnings.size());
        assertTrue(warnings.get(0).startsWith("Front"));
        assertTrue(plan().warnings(Map.of(1, "Front"), Map.of(1, 5)).isEmpty());
    }

    @Test
    void timeColumnsAreListedOnceInOrder() {
        assertEquals(List.of(new StaffingPlan.Slot(LocalTime.of(11, 0), LocalTime.of(15, 0)),
                new StaffingPlan.Slot(LocalTime.of(18, 0), LocalTime.of(22, 0))), plan().slots());
    }
}
