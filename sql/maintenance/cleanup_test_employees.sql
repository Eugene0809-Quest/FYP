-- ============================================================
-- Clean-up: remove the two test employees left in the live database
--   id 11  "Test Person"  (login testuser1, IC TEST-IC-9001)
--   id 13  "q"            (no login, entered while testing the form)
-- NOT a migration: it changes data only, once, and is safe to run twice.
--
-- Every DELETE is narrow: the employee id AND the exact name must both
-- match (so on the demo database, where id 11 is a different person,
-- nothing happens), and an employee who has ANY saved roster assignment,
-- payroll row or baseline row is skipped, because that history must stay.
-- Order matters: the login is deleted before the employee (the database
-- refuses the other way round). Availability, shift preferences and leave
-- requests of the two employees are removed automatically (ON DELETE CASCADE).
--
-- Back up first. Run on smartshift_verify first (nothing should change
-- there), then on live.
-- ============================================================

USE smartshift;

SELECT 'BEFORE' AS step, e.employee_id, e.full_name, e.ic_number,
       (SELECT COUNT(*) FROM schedule_assignment a WHERE a.employee_id = e.employee_id) AS assignments,
       (SELECT COUNT(*) FROM payroll_record p WHERE p.employee_id = e.employee_id) AS payroll_rows,
       (SELECT COUNT(*) FROM baseline_schedule b WHERE b.employee_id = e.employee_id) AS baseline_rows,
       (SELECT COUNT(*) FROM user_account u WHERE u.employee_id = e.employee_id) AS logins
FROM employee e
WHERE (e.employee_id = 11 AND e.full_name = 'Test Person')
   OR (e.employee_id = 13 AND e.full_name = 'q');

DELETE u FROM user_account u
JOIN employee e ON e.employee_id = u.employee_id
WHERE u.role = 'STAFF'
  AND ((e.employee_id = 11 AND e.full_name = 'Test Person') OR (e.employee_id = 13 AND e.full_name = 'q'))
  AND NOT EXISTS (SELECT 1 FROM schedule_assignment a WHERE a.employee_id = e.employee_id)
  AND NOT EXISTS (SELECT 1 FROM payroll_record p WHERE p.employee_id = e.employee_id)
  AND NOT EXISTS (SELECT 1 FROM baseline_schedule b WHERE b.employee_id = e.employee_id);

DELETE FROM employee
WHERE ((employee_id = 11 AND full_name = 'Test Person') OR (employee_id = 13 AND full_name = 'q'))
  AND NOT EXISTS (SELECT 1 FROM schedule_assignment a WHERE a.employee_id = employee.employee_id)
  AND NOT EXISTS (SELECT 1 FROM payroll_record p WHERE p.employee_id = employee.employee_id)
  AND NOT EXISTS (SELECT 1 FROM baseline_schedule b WHERE b.employee_id = employee.employee_id);

SELECT 'AFTER' AS step, employee_id, full_name, is_active FROM employee ORDER BY employee_id;
