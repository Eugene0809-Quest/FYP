package com.questiu.scheduler.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EmployeeCountTextTest {

    @Test
    void allActive() {
        assertEquals("15 employee(s) loaded, all active.", EmployeeCountText.describe(15, 0));
    }

    @Test
    void mixOfActiveAndInactiveIsSplitAndTheTotalIncludesBoth() {
        assertEquals("11 employee(s) loaded: 10 active, 1 inactive.", EmployeeCountText.describe(10, 1));
    }

    @Test
    void noEmployeesAtAll() {
        assertEquals("0 employee(s) loaded, all active.", EmployeeCountText.describe(0, 0));
    }

    @Test
    void everyoneInactive() {
        assertEquals("3 employee(s) loaded: 0 active, 3 inactive.", EmployeeCountText.describe(0, 3));
    }
}
