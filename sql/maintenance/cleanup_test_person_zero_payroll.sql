-- ============================================================
-- Step 1 of removing the test employee "Test Person" (id 11).
-- Saving a roster writes one payroll row for EVERY active employee,
-- including someone with no availability who worked 0 hours. Test Person
-- has three such rows (rosters #7, #8, #9, all unpublished), and they
-- make cleanup_test_employees.sql refuse to delete him.
--
-- This script removes ONLY his payroll rows that are completely empty
-- (0 regular, overtime and holiday hours, RM0.00 pay), and only if he has
-- no saved roster assignment. A row with any hours or pay is never touched.
-- Afterwards, run cleanup_test_employees.sql again: it will now remove him.
-- Back up first. Safe to run twice.
-- ============================================================

USE smartshift;

SELECT 'BEFORE' AS step, p.schedule_id, p.regular_hours, p.overtime_hours, p.holiday_hours, p.total_pay
FROM payroll_record p JOIN employee e ON e.employee_id = p.employee_id
WHERE e.employee_id = 11 AND e.full_name = 'Test Person';

DELETE p FROM payroll_record p
JOIN employee e ON e.employee_id = p.employee_id
WHERE e.employee_id = 11 AND e.full_name = 'Test Person'
  AND p.regular_hours = 0 AND p.overtime_hours = 0 AND p.holiday_hours = 0 AND p.total_pay = 0
  AND NOT EXISTS (SELECT 1 FROM schedule_assignment a WHERE a.employee_id = e.employee_id);

SELECT 'AFTER' AS step, COUNT(*) AS payroll_rows_left
FROM payroll_record WHERE employee_id = 11;
