-- ============================================================
-- SmartShift demo data: the fictional restaurant "EugeneFood" (Ipoh).
-- ALL DATA IS INVENTED (realistic-format IC, bank, EPF and phone numbers that belong to no real person; example e-mail, fictional address).
-- Run AFTER smartshift_schema.sql, on the freshly created, EMPTY smartshift database.
--
-- Contents: 2 roles, 7 job positions, 1 company, 15 employees (8 original + 7
-- added), availability, 7 shift preferences, 28 shift templates, 12 constraint
-- rules, 15 public holidays for 2026, 16 logins, 6 leave requests, and ONE
-- published sample roster (week of 02/11/2026) with its payroll.
--
-- Demo week: Monday 21/12/2026 (Christmas Day, Fri 25/12, is a stored holiday).
--   * Nur Aina has APPROVED leave on Tue 22/12.
--   * Ben has a PENDING leave request for Wed 23/12 (approve it in the demo).
--
-- Demo logins (change before any real use):
--   admin / admin123   (administrator)
--   aisha, ben, chong, devi, farid, eugene, ali, nuraina, priya, kaixuan, hafiz
--   (staff, password staff123)
-- ============================================================
USE smartshift;
SET FOREIGN_KEY_CHECKS=0;
SET NAMES utf8mb4;
/*M!999999\- enable the sandbox mode */ 

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;


INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (73,1,'TUE','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (74,1,'WED','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (75,1,'THU','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (76,1,'FRI','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (77,1,'SAT','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (78,1,'SUN','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (79,2,'MON','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (80,2,'WED','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (81,2,'THU','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (82,2,'FRI','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (83,2,'SAT','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (84,2,'SUN','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (85,3,'MON','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (86,3,'TUE','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (87,3,'THU','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (88,3,'FRI','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (89,3,'SAT','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (90,3,'SUN','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (91,4,'MON','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (92,4,'TUE','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (93,4,'WED','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (94,4,'FRI','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (95,4,'SAT','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (96,4,'SUN','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (97,5,'MON','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (98,5,'TUE','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (99,5,'WED','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (100,5,'THU','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (101,5,'SAT','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (102,5,'SUN','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (103,6,'MON','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (104,6,'TUE','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (105,6,'WED','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (106,6,'THU','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (107,6,'FRI','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (108,6,'SUN','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (109,7,'MON','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (110,7,'TUE','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (111,7,'WED','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (112,7,'THU','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (113,7,'FRI','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (114,7,'SAT','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (115,8,'MON','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (116,8,'TUE','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (117,8,'WED','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (118,8,'THU','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (119,8,'SAT','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (120,8,'SUN','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (121,9,'TUE','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (122,9,'WED','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (123,9,'THU','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (124,9,'FRI','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (125,9,'SAT','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (126,9,'SUN','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (128,10,'MON','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (129,10,'TUE','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (130,10,'WED','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (131,10,'FRI','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (132,10,'SAT','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (133,10,'SUN','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (135,11,'MON','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (136,11,'TUE','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (137,11,'WED','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (138,11,'THU','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (139,11,'SAT','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (140,11,'SUN','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (141,12,'TUE','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (142,12,'WED','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (143,12,'THU','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (144,12,'FRI','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (145,12,'SAT','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (146,12,'SUN','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (147,13,'WED','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (148,13,'FRI','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (149,13,'SAT','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (150,13,'SUN','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (151,14,'MON','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (152,14,'TUE','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (153,14,'THU','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (154,14,'FRI','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (155,14,'SAT','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (156,14,'SUN','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (157,15,'MON','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (158,15,'TUE','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (159,15,'THU','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (160,15,'SAT','11:00:00','22:00:00');
INSERT INTO `availability` (`availability_id`, `employee_id`, `day_of_week`, `start_time`, `end_time`) VALUES (161,15,'SUN','11:00:00','22:00:00');


INSERT INTO `company` (`company_id`, `company_name`, `registration_no`, `business_type`, `address`, `contact_number`, `email`, `opening_time`, `closing_time`, `description`, `created_at`) VALUES (1,'EugeneFood','TEST-SSM-0001','Restaurant','No. 1, Jalan Contoh, 30000 Ipoh, Perak (fictional address)','05-000 0000','info@eugenefood.example','11:00:00','22:00:00','A fictional single-outlet restaurant in Ipoh, Perak, used as the test company for the SmartShift prototype. Lunch and dinner service, seven days a week.','2026-11-01 22:44:48');


INSERT INTO `constraint_rule` (`rule_id`, `rule_code`, `rule_name`, `rule_type`, `weight`, `is_enabled`) VALUES (1,'AVAILABILITY','Employee must be available for the shift','HARD',1.00,1);
INSERT INTO `constraint_rule` (`rule_id`, `rule_code`, `rule_name`, `rule_type`, `weight`, `is_enabled`) VALUES (2,'COVERAGE','Shift staffing requirement must be met','HARD',1.00,1);
INSERT INTO `constraint_rule` (`rule_id`, `rule_code`, `rule_name`, `rule_type`, `weight`, `is_enabled`) VALUES (3,'NO_OVERLAP','No employee double-booked on the same day','HARD',1.00,1);
INSERT INTO `constraint_rule` (`rule_id`, `rule_code`, `rule_name`, `rule_type`, `weight`, `is_enabled`) VALUES (4,'MAX_HOURS','Weekly hour cap (Employment Act 1955)','HARD',1.00,1);
INSERT INTO `constraint_rule` (`rule_id`, `rule_code`, `rule_name`, `rule_type`, `weight`, `is_enabled`) VALUES (5,'ROLE_MATCH','Employee role must match shift role','HARD',1.00,1);
INSERT INTO `constraint_rule` (`rule_id`, `rule_code`, `rule_name`, `rule_type`, `weight`, `is_enabled`) VALUES (6,'OVERTIME','Overtime penalty (RM per overtime hour)','SOFT',100.00,1);
INSERT INTO `constraint_rule` (`rule_id`, `rule_code`, `rule_name`, `rule_type`, `weight`, `is_enabled`) VALUES (7,'WORKLOAD','Workload imbalance within a role (RM per hour of difference)','SOFT',5.00,1);
INSERT INTO `constraint_rule` (`rule_id`, `rule_code`, `rule_name`, `rule_type`, `weight`, `is_enabled`) VALUES (8,'PREFERENCE','Value of one shift preference level (RM per level)','SOFT',2.00,1);
INSERT INTO `constraint_rule` (`rule_id`, `rule_code`, `rule_name`, `rule_type`, `weight`, `is_enabled`) VALUES (9,'UNFILLED','Price of one unfilled position (RM)','SOFT',10000.00,1);
INSERT INTO `constraint_rule` (`rule_id`, `rule_code`, `rule_name`, `rule_type`, `weight`, `is_enabled`) VALUES (10,'LABOUR_COST','Importance of the wage bill (1.00 = real pay, 0 = ignore pay)','SOFT',1.00,1);
INSERT INTO `constraint_rule` (`rule_id`, `rule_code`, `rule_name`, `rule_type`, `weight`, `is_enabled`) VALUES (11,'LEAVE','No assignment on a day of approved leave','HARD',1.00,1);
INSERT INTO `constraint_rule` (`rule_id`, `rule_code`, `rule_name`, `rule_type`, `weight`, `is_enabled`) VALUES (12,'REST_DAY','At least one rest day per week (nobody rostered on all seven days)','HARD',1.00,1);


INSERT INTO `employee` (`employee_id`, `role_id`, `job_position_id`, `full_name`, `ic_number`, `contact_number`, `bank_account_number`, `epf_number`, `socso_number`, `eis_number`, `employment_type`, `date_joined`, `hourly_rate`, `max_hours_week`, `is_active`, `created_at`) VALUES (1,2,3,'Aisha binti Rahman','960418-08-2656','013-5550001','132322183406','29042147','960418-08-2656','960418-08-2656','FULL_TIME','2023-03-01',12.00,45.00,1,'2026-09-26 11:24:47');
INSERT INTO `employee` (`employee_id`, `role_id`, `job_position_id`, `full_name`, `ic_number`, `contact_number`, `bank_account_number`, `epf_number`, `socso_number`, `eis_number`, `employment_type`, `date_joined`, `hourly_rate`, `max_hours_week`, `is_active`, `created_at`) VALUES (2,2,2,'Ben Lim Jun Hao','980902-08-9723','011-5550002','3253789656','51594789','980902-08-9723','980902-08-9723','FULL_TIME','2024-01-15',12.50,45.00,1,'2026-09-26 11:24:47');
INSERT INTO `employee` (`employee_id`, `role_id`, `job_position_id`, `full_name`, `ic_number`, `contact_number`, `bank_account_number`, `epf_number`, `socso_number`, `eis_number`, `employment_type`, `date_joined`, `hourly_rate`, `max_hours_week`, `is_active`, `created_at`) VALUES (3,2,2,'Chong Wei Hong','951227-07-4507','011-5550003','7043285457','49462978','951227-07-4507','951227-07-4507','FULL_TIME','2024-06-10',11.50,45.00,1,'2026-09-26 11:24:47');
INSERT INTO `employee` (`employee_id`, `role_id`, `job_position_id`, `full_name`, `ic_number`, `contact_number`, `bank_account_number`, `epf_number`, `socso_number`, `eis_number`, `employment_type`, `date_joined`, `hourly_rate`, `max_hours_week`, `is_active`, `created_at`) VALUES (4,1,7,'Devi a/p Krishnan','900611-08-5784','011-5550004','21521676060327','74264535','900611-08-5784','900611-08-5784','FULL_TIME','2022-06-01',13.00,45.00,1,'2026-09-26 11:24:47');
INSERT INTO `employee` (`employee_id`, `role_id`, `job_position_id`, `full_name`, `ic_number`, `contact_number`, `bank_account_number`, `epf_number`, `socso_number`, `eis_number`, `employment_type`, `date_joined`, `hourly_rate`, `max_hours_week`, `is_active`, `created_at`) VALUES (5,1,4,'Farid bin Ismail','030325-08-9239','013-5550005','12739099059952','43281321','030325-08-9239','030325-08-9239','PART_TIME','2024-09-02',13.50,30.00,1,'2026-09-26 11:24:47');
INSERT INTO `employee` (`employee_id`, `role_id`, `job_position_id`, `full_name`, `ic_number`, `contact_number`, `bank_account_number`, `epf_number`, `socso_number`, `eis_number`, `employment_type`, `date_joined`, `hourly_rate`, `max_hours_week`, `is_active`, `created_at`) VALUES (6,2,1,'Eugene','050814-08-6589','012-5550006','175180241644','99178500','050814-08-6589','050814-08-6589','PART_TIME','2025-02-03',12.00,30.00,1,'2026-09-26 11:25:34');
INSERT INTO `employee` (`employee_id`, `role_id`, `job_position_id`, `full_name`, `ic_number`, `contact_number`, `bank_account_number`, `epf_number`, `socso_number`, `eis_number`, `employment_type`, `date_joined`, `hourly_rate`, `max_hours_week`, `is_active`, `created_at`) VALUES (7,1,6,'Ali bin Hassan','880130-06-3423','011-5550007','38887334068','22463469','880130-06-3423','880130-06-3423','FULL_TIME','2023-11-20',15.00,45.00,1,'2026-09-27 14:18:10');
INSERT INTO `employee` (`employee_id`, `role_id`, `job_position_id`, `full_name`, `ic_number`, `contact_number`, `bank_account_number`, `epf_number`, `socso_number`, `eis_number`, `employment_type`, `date_joined`, `hourly_rate`, `max_hours_week`, `is_active`, `created_at`) VALUES (8,2,1,'Nur Aina binti Zakaria','010709-10-3644','013-5550008','3263560567','11090437','010709-10-3644','010709-10-3644','FULL_TIME','2025-05-19',15.00,45.00,1,'2026-10-16 14:50:49');
INSERT INTO `employee` (`employee_id`, `role_id`, `job_position_id`, `full_name`, `ic_number`, `contact_number`, `bank_account_number`, `epf_number`, `socso_number`, `eis_number`, `employment_type`, `date_joined`, `hourly_rate`, `max_hours_week`, `is_active`, `created_at`) VALUES (9,2,2,'Priya a/p Subramaniam','991121-08-5678','010-5550009','8004862201','52344964','991121-08-5678','991121-08-5678','FULL_TIME','2025-08-04',12.50,45.00,1,'2026-12-08 02:54:37');
INSERT INTO `employee` (`employee_id`, `role_id`, `job_position_id`, `full_name`, `ic_number`, `contact_number`, `bank_account_number`, `epf_number`, `socso_number`, `eis_number`, `employment_type`, `date_joined`, `hourly_rate`, `max_hours_week`, `is_active`, `created_at`) VALUES (10,1,5,'Lee Kai Xuan','970214-14-3553','010-5550010','157799605842','05282032','970214-14-3553','970214-14-3553','FULL_TIME','2025-10-13',13.50,45.00,1,'2026-12-08 02:54:37');
INSERT INTO `employee` (`employee_id`, `role_id`, `job_position_id`, `full_name`, `ic_number`, `contact_number`, `bank_account_number`, `epf_number`, `socso_number`, `eis_number`, `employment_type`, `date_joined`, `hourly_rate`, `max_hours_week`, `is_active`, `created_at`) VALUES (11,2,1,'Hafiz bin Omar','041005-08-4905','013-5550011','21543033873969','08019285','041005-08-4905','041005-08-4905','PART_TIME','2026-01-12',11.00,30.00,1,'2026-12-08 02:54:37');
INSERT INTO `employee` (`employee_id`, `role_id`, `job_position_id`, `full_name`, `ic_number`, `contact_number`, `bank_account_number`, `epf_number`, `socso_number`, `eis_number`, `employment_type`, `date_joined`, `hourly_rate`, `max_hours_week`, `is_active`, `created_at`) VALUES (12,1,4,'Siti Hajar binti Yusof','001005-08-9490','012-5550012','171056262592','44915414','001005-08-9490','001005-08-9490','FULL_TIME','2026-03-02',11.50,45.00,1,'2026-12-21 10:00:00');
INSERT INTO `employee` (`employee_id`, `role_id`, `job_position_id`, `full_name`, `ic_number`, `contact_number`, `bank_account_number`, `epf_number`, `socso_number`, `eis_number`, `employment_type`, `date_joined`, `hourly_rate`, `max_hours_week`, `is_active`, `created_at`) VALUES (13,1,5,'Raj a/l Murugan','930819-08-5187','012-5550013','3132553676','27559130','930819-08-5187','930819-08-5187','PART_TIME','2026-05-04',13.00,30.00,1,'2026-12-21 10:00:00');
INSERT INTO `employee` (`employee_id`, `role_id`, `job_position_id`, `full_name`, `ic_number`, `contact_number`, `bank_account_number`, `epf_number`, `socso_number`, `eis_number`, `employment_type`, `date_joined`, `hourly_rate`, `max_hours_week`, `is_active`, `created_at`) VALUES (14,2,2,'Tan Mei Ling','970523-10-2646','010-5550014','21814669124911','98861733','970523-10-2646','970523-10-2646','FULL_TIME','2026-02-09',12.50,45.00,1,'2026-12-21 10:00:00');
INSERT INTO `employee` (`employee_id`, `role_id`, `job_position_id`, `full_name`, `ic_number`, `contact_number`, `bank_account_number`, `epf_number`, `socso_number`, `eis_number`, `employment_type`, `date_joined`, `hourly_rate`, `max_hours_week`, `is_active`, `created_at`) VALUES (15,2,1,'Daniel Wong Kah Meng','020111-08-3101','012-5550015','7098180919','25702005','020111-08-3101','020111-08-3101','PART_TIME','2026-08-17',11.00,30.00,1,'2026-12-21 10:00:00');

INSERT INTO `employee_preference` (`preference_id`, `employee_id`, `shift_id`, `preference_level`) VALUES (1,1,1,2);
INSERT INTO `employee_preference` (`preference_id`, `employee_id`, `shift_id`, `preference_level`) VALUES (2,1,8,-1);
INSERT INTO `employee_preference` (`preference_id`, `employee_id`, `shift_id`, `preference_level`) VALUES (3,1,2,-1);
INSERT INTO `employee_preference` (`preference_id`, `employee_id`, `shift_id`, `preference_level`) VALUES (4,1,3,-2);
INSERT INTO `employee_preference` (`preference_id`, `employee_id`, `shift_id`, `preference_level`) VALUES (5,1,10,-2);
INSERT INTO `employee_preference` (`preference_id`, `employee_id`, `shift_id`, `preference_level`) VALUES (6,1,11,2);
INSERT INTO `employee_preference` (`preference_id`, `employee_id`, `shift_id`, `preference_level`) VALUES (7,8,1,-2);


INSERT INTO `job_position` (`job_position_id`, `role_id`, `position_name`, `rank_level`, `description`) VALUES (1,2,'Service Crew',1,'Serves customers and clears tables');
INSERT INTO `job_position` (`job_position_id`, `role_id`, `position_name`, `rank_level`, `description`) VALUES (2,2,'Cashier',2,'Takes payments and orders at the counter');
INSERT INTO `job_position` (`job_position_id`, `role_id`, `position_name`, `rank_level`, `description`) VALUES (3,2,'Supervisor',3,'Leads the front-of-house team on shift');
INSERT INTO `job_position` (`job_position_id`, `role_id`, `position_name`, `rank_level`, `description`) VALUES (4,1,'Kitchen Helper',1,'Prepares ingredients and washes up');
INSERT INTO `job_position` (`job_position_id`, `role_id`, `position_name`, `rank_level`, `description`) VALUES (5,1,'Cook',2,'Cooks dishes on the line');
INSERT INTO `job_position` (`job_position_id`, `role_id`, `position_name`, `rank_level`, `description`) VALUES (6,1,'Second Chef',3,'Assists the head chef and runs the line');
INSERT INTO `job_position` (`job_position_id`, `role_id`, `position_name`, `rank_level`, `description`) VALUES (7,1,'Head Chef',4,'Leads the kitchen and plans the menu');

INSERT INTO `leave_request` (`leave_id`, `employee_id`, `leave_type`, `start_date`, `end_date`, `reason`, `status`, `requested_at`, `decided_by`, `decided_at`, `admin_note`) VALUES (1,1,'ANNUAL','2026-11-04','2026-11-04',NULL,'APPROVED','2026-11-04 11:49:20',1,'2026-11-04 03:50:58',NULL);
INSERT INTO `leave_request` (`leave_id`, `employee_id`, `leave_type`, `start_date`, `end_date`, `reason`, `status`, `requested_at`, `decided_by`, `decided_at`, `admin_note`) VALUES (2,2,'ANNUAL','2026-11-04','2026-11-04','Sick','CANCELLED','2026-11-04 11:52:18',1,'2026-11-17 08:51:59','Cancelled by administrator');
INSERT INTO `leave_request` (`leave_id`, `employee_id`, `leave_type`, `start_date`, `end_date`, `reason`, `status`, `requested_at`, `decided_by`, `decided_at`, `admin_note`) VALUES (3,4,'ANNUAL','2026-11-04','2026-11-04',NULL,'REJECTED','2026-11-04 11:53:12',1,'2026-11-04 03:53:46','No reason');
INSERT INTO `leave_request` (`leave_id`, `employee_id`, `leave_type`, `start_date`, `end_date`, `reason`, `status`, `requested_at`, `decided_by`, `decided_at`, `admin_note`) VALUES (5,1,'ANNUAL','2026-11-13','2026-11-13',NULL,'APPROVED','2026-11-13 12:09:04',1,'2026-11-13 04:13:04',NULL);
-- (leave 6 and 7: request/decision times are stored 8 hours earlier, in the form the app itself writes them, so the app shows 09:00 / 10:00)
INSERT INTO `leave_request` (`leave_id`, `employee_id`, `leave_type`, `start_date`, `end_date`, `reason`, `status`, `requested_at`, `decided_by`, `decided_at`, `admin_note`) VALUES (6,8,'ANNUAL','2026-12-22','2026-12-22','Family visit (invented)','APPROVED','2026-12-07 01:00:00',1,'2026-12-07 02:00:00',NULL);
INSERT INTO `leave_request` (`leave_id`, `employee_id`, `leave_type`, `start_date`, `end_date`, `reason`, `status`, `requested_at`, `decided_by`, `decided_at`, `admin_note`) VALUES (7,2,'ANNUAL','2026-12-23','2026-12-23','Personal errand (invented)','PENDING','2026-12-08 01:00:00',NULL,NULL,NULL);


INSERT INTO `payroll_record` (`payroll_id`, `schedule_id`, `employee_id`, `regular_hours`, `overtime_hours`, `holiday_hours`, `regular_pay`, `overtime_pay`, `holiday_pay`, `employee_epf`, `employer_epf`, `employee_socso`, `employer_socso`, `employee_eis`, `employer_eis`, `net_pay`, `employer_total_cost`, `computed_at`) VALUES (16, 4, 1, 16.00, 0.00, 4.00, 192.00, 0.00, 96.00, 31.68, 37.44, 1.44, 5.04, 0.58, 0.58, 254.30, 331.06, '2026-11-07 13:02:04');
INSERT INTO `payroll_record` (`payroll_id`, `schedule_id`, `employee_id`, `regular_hours`, `overtime_hours`, `holiday_hours`, `regular_pay`, `overtime_pay`, `holiday_pay`, `employee_epf`, `employer_epf`, `employee_socso`, `employer_socso`, `employee_eis`, `employer_eis`, `net_pay`, `employer_total_cost`, `computed_at`) VALUES (17, 4, 2, 20.00, 0.00, 0.00, 250.00, 0.00, 0.00, 27.50, 32.50, 1.25, 4.38, 0.50, 0.50, 220.75, 287.38, '2026-11-07 13:02:04');
INSERT INTO `payroll_record` (`payroll_id`, `schedule_id`, `employee_id`, `regular_hours`, `overtime_hours`, `holiday_hours`, `regular_pay`, `overtime_pay`, `holiday_pay`, `employee_epf`, `employer_epf`, `employee_socso`, `employer_socso`, `employee_eis`, `employer_eis`, `net_pay`, `employer_total_cost`, `computed_at`) VALUES (18, 4, 3, 20.00, 0.00, 4.00, 230.00, 0.00, 92.00, 35.42, 41.86, 1.61, 5.64, 0.64, 0.64, 284.33, 370.14, '2026-11-07 13:02:04');
INSERT INTO `payroll_record` (`payroll_id`, `schedule_id`, `employee_id`, `regular_hours`, `overtime_hours`, `holiday_hours`, `regular_pay`, `overtime_pay`, `holiday_pay`, `employee_epf`, `employer_epf`, `employee_socso`, `employer_socso`, `employee_eis`, `employer_eis`, `net_pay`, `employer_total_cost`, `computed_at`) VALUES (19, 4, 4, 12.00, 0.00, 4.00, 156.00, 0.00, 104.00, 28.60, 33.80, 1.30, 4.55, 0.52, 0.52, 229.58, 298.87, '2026-11-07 13:02:04');
INSERT INTO `payroll_record` (`payroll_id`, `schedule_id`, `employee_id`, `regular_hours`, `overtime_hours`, `holiday_hours`, `regular_pay`, `overtime_pay`, `holiday_pay`, `employee_epf`, `employer_epf`, `employee_socso`, `employer_socso`, `employee_eis`, `employer_eis`, `net_pay`, `employer_total_cost`, `computed_at`) VALUES (20, 4, 5, 16.00, 0.00, 4.00, 216.00, 0.00, 108.00, 35.64, 42.12, 1.62, 5.67, 0.65, 0.65, 286.09, 372.44, '2026-11-07 13:02:04');
INSERT INTO `payroll_record` (`payroll_id`, `schedule_id`, `employee_id`, `regular_hours`, `overtime_hours`, `holiday_hours`, `regular_pay`, `overtime_pay`, `holiday_pay`, `employee_epf`, `employer_epf`, `employee_socso`, `employer_socso`, `employee_eis`, `employer_eis`, `net_pay`, `employer_total_cost`, `computed_at`) VALUES (21, 4, 6, 20.00, 0.00, 4.00, 240.00, 0.00, 96.00, 36.96, 43.68, 1.68, 5.88, 0.67, 0.67, 296.69, 386.23, '2026-11-07 13:02:04');
INSERT INTO `payroll_record` (`payroll_id`, `schedule_id`, `employee_id`, `regular_hours`, `overtime_hours`, `holiday_hours`, `regular_pay`, `overtime_pay`, `holiday_pay`, `employee_epf`, `employer_epf`, `employee_socso`, `employer_socso`, `employee_eis`, `employer_eis`, `net_pay`, `employer_total_cost`, `computed_at`) VALUES (22, 4, 7, 20.00, 0.00, 0.00, 300.00, 0.00, 0.00, 33.00, 39.00, 1.50, 5.25, 0.60, 0.60, 264.90, 344.85, '2026-11-07 13:02:04');
INSERT INTO `payroll_record` (`payroll_id`, `schedule_id`, `employee_id`, `regular_hours`, `overtime_hours`, `holiday_hours`, `regular_pay`, `overtime_pay`, `holiday_pay`, `employee_epf`, `employer_epf`, `employee_socso`, `employer_socso`, `employee_eis`, `employer_eis`, `net_pay`, `employer_total_cost`, `computed_at`) VALUES (23, 4, 8, 20.00, 0.00, 4.00, 300.00, 0.00, 120.00, 46.20, 54.60, 2.10, 7.35, 0.84, 0.84, 370.86, 482.79, '2026-11-07 13:02:04');

INSERT INTO `public_holiday` (`holiday_id`, `holiday_date`, `description`) VALUES (1,'2026-01-01','New Year\'s Day');
INSERT INTO `public_holiday` (`holiday_id`, `holiday_date`, `description`) VALUES (2,'2026-02-17','Chinese New Year (Day 1)');
INSERT INTO `public_holiday` (`holiday_id`, `holiday_date`, `description`) VALUES (3,'2026-02-18','Chinese New Year (Day 2)');
INSERT INTO `public_holiday` (`holiday_id`, `holiday_date`, `description`) VALUES (4,'2026-03-21','Hari Raya Aidilfitri (Day 1)');
INSERT INTO `public_holiday` (`holiday_id`, `holiday_date`, `description`) VALUES (5,'2026-03-22','Hari Raya Aidilfitri (Day 2)');
INSERT INTO `public_holiday` (`holiday_id`, `holiday_date`, `description`) VALUES (6,'2026-05-01','Labour Day');
INSERT INTO `public_holiday` (`holiday_id`, `holiday_date`, `description`) VALUES (7,'2026-05-27','Hari Raya Haji');
INSERT INTO `public_holiday` (`holiday_id`, `holiday_date`, `description`) VALUES (8,'2026-05-31','Wesak Day');
INSERT INTO `public_holiday` (`holiday_id`, `holiday_date`, `description`) VALUES (9,'2026-06-01','Yang di-Pertuan Agong\'s Birthday');
INSERT INTO `public_holiday` (`holiday_id`, `holiday_date`, `description`) VALUES (10,'2026-06-17','Awal Muharram');
INSERT INTO `public_holiday` (`holiday_id`, `holiday_date`, `description`) VALUES (11,'2026-08-25','Maulidur Rasul');
INSERT INTO `public_holiday` (`holiday_id`, `holiday_date`, `description`) VALUES (12,'2026-08-31','Merdeka Day');
INSERT INTO `public_holiday` (`holiday_id`, `holiday_date`, `description`) VALUES (13,'2026-09-16','Malaysia Day');
INSERT INTO `public_holiday` (`holiday_id`, `holiday_date`, `description`) VALUES (14,'2026-11-08','Deepavali');
INSERT INTO `public_holiday` (`holiday_id`, `holiday_date`, `description`) VALUES (15,'2026-12-25','Christmas Day');

INSERT INTO `role` (`role_id`, `role_name`, `description`) VALUES (1,'Kitchen','Prepares food');
INSERT INTO `role` (`role_id`, `role_name`, `description`) VALUES (2,'Front-of-House','Cashier / customer-facing service');

INSERT INTO `schedule` (`schedule_id`, `week_start_date`, `status`, `objective_value`, `generated_by`, `generated_at`, `published_by`, `published_at`) VALUES (4,'2026-11-02','APPROVED',NULL,1,'2026-11-07 13:02:04',NULL,NULL);

INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (85,4,9,1,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (86,4,11,1,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (87,4,12,1,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (88,4,13,1,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (89,4,14,1,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (90,4,1,2,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (91,4,5,2,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (92,4,8,2,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (93,4,11,2,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (94,4,12,2,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (95,4,2,3,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (96,4,4,3,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (97,4,6,3,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (98,4,7,3,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (99,4,9,3,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (100,4,13,3,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (101,4,19,4,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (102,4,21,4,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (103,4,22,4,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (104,4,24,4,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (105,4,15,5,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (106,4,17,5,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (107,4,23,5,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (108,4,25,5,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (109,4,28,5,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (110,4,1,6,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (111,4,3,6,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (112,4,4,6,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (113,4,5,6,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (114,4,7,6,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (115,4,10,6,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (116,4,16,7,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (117,4,18,7,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (118,4,20,7,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (119,4,26,7,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (120,4,27,7,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (121,4,2,8,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (122,4,3,8,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (123,4,6,8,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (124,4,8,8,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (125,4,10,8,4.00);
INSERT INTO `schedule_assignment` (`assignment_id`, `schedule_id`, `shift_id`, `employee_id`, `assigned_hours`) VALUES (126,4,14,8,4.00);

INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (1,2,'MON','11:00:00','15:00:00',2);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (2,2,'TUE','11:00:00','15:00:00',2);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (3,2,'WED','11:00:00','15:00:00',2);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (4,2,'THU','11:00:00','15:00:00',2);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (5,2,'FRI','11:00:00','15:00:00',2);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (6,2,'SAT','11:00:00','15:00:00',2);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (7,2,'SUN','11:00:00','15:00:00',2);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (8,2,'MON','18:00:00','22:00:00',2);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (9,2,'TUE','18:00:00','22:00:00',2);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (10,2,'WED','18:00:00','22:00:00',2);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (11,2,'THU','18:00:00','22:00:00',2);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (12,2,'FRI','18:00:00','22:00:00',2);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (13,2,'SAT','18:00:00','22:00:00',2);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (14,2,'SUN','18:00:00','22:00:00',2);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (15,1,'MON','11:00:00','15:00:00',1);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (16,1,'TUE','11:00:00','15:00:00',1);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (17,1,'WED','11:00:00','15:00:00',1);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (18,1,'THU','11:00:00','15:00:00',1);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (19,1,'FRI','11:00:00','15:00:00',1);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (20,1,'SAT','11:00:00','15:00:00',1);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (21,1,'SUN','11:00:00','15:00:00',1);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (22,1,'MON','18:00:00','22:00:00',1);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (23,1,'TUE','18:00:00','22:00:00',1);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (24,1,'WED','18:00:00','22:00:00',1);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (25,1,'THU','18:00:00','22:00:00',1);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (26,1,'FRI','18:00:00','22:00:00',1);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (27,1,'SAT','18:00:00','22:00:00',1);
INSERT INTO `shift_definition` (`shift_id`, `role_id`, `day_of_week`, `start_time`, `end_time`, `required_staff`) VALUES (28,1,'SUN','18:00:00','22:00:00',1);

INSERT INTO `user_account` (`user_id`, `username`, `password_hash`, `full_name`, `role`, `employee_id`, `created_at`) VALUES (1,'admin','240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9','Fong U Kin','ADMIN',NULL,'2026-09-26 11:46:42');
INSERT INTO `user_account` (`user_id`, `username`, `password_hash`, `full_name`, `role`, `employee_id`, `created_at`) VALUES (2,'aisha','10176e7b7b24d317acfcf8d2064cfd2f24e154f7b5a96603077d5ef813d6a6b6','Aisha binti Rahman','STAFF',1,'2026-11-02 16:52:49');
INSERT INTO `user_account` (`user_id`, `username`, `password_hash`, `full_name`, `role`, `employee_id`, `created_at`) VALUES (3,'ben','10176e7b7b24d317acfcf8d2064cfd2f24e154f7b5a96603077d5ef813d6a6b6','Ben Lim Jun Hao','STAFF',2,'2026-11-02 16:52:49');
INSERT INTO `user_account` (`user_id`, `username`, `password_hash`, `full_name`, `role`, `employee_id`, `created_at`) VALUES (4,'chong','10176e7b7b24d317acfcf8d2064cfd2f24e154f7b5a96603077d5ef813d6a6b6','Chong Wei Hong','STAFF',3,'2026-11-02 16:52:49');
INSERT INTO `user_account` (`user_id`, `username`, `password_hash`, `full_name`, `role`, `employee_id`, `created_at`) VALUES (5,'devi','10176e7b7b24d317acfcf8d2064cfd2f24e154f7b5a96603077d5ef813d6a6b6','Devi a/p Krishnan','STAFF',4,'2026-11-02 16:52:49');
INSERT INTO `user_account` (`user_id`, `username`, `password_hash`, `full_name`, `role`, `employee_id`, `created_at`) VALUES (6,'farid','10176e7b7b24d317acfcf8d2064cfd2f24e154f7b5a96603077d5ef813d6a6b6','Farid bin Ismail','STAFF',5,'2026-11-02 16:52:49');
INSERT INTO `user_account` (`user_id`, `username`, `password_hash`, `full_name`, `role`, `employee_id`, `created_at`) VALUES (7,'eugene','10176e7b7b24d317acfcf8d2064cfd2f24e154f7b5a96603077d5ef813d6a6b6','Eugene','STAFF',6,'2026-11-02 16:52:49');
INSERT INTO `user_account` (`user_id`, `username`, `password_hash`, `full_name`, `role`, `employee_id`, `created_at`) VALUES (8,'ali','10176e7b7b24d317acfcf8d2064cfd2f24e154f7b5a96603077d5ef813d6a6b6','Ali bin Hassan','STAFF',7,'2026-11-02 16:52:49');
INSERT INTO `user_account` (`user_id`, `username`, `password_hash`, `full_name`, `role`, `employee_id`, `created_at`) VALUES (9,'nuraina','10176e7b7b24d317acfcf8d2064cfd2f24e154f7b5a96603077d5ef813d6a6b6','Nur Aina binti Zakaria','STAFF',8,'2026-11-02 16:52:49');
INSERT INTO `user_account` (`user_id`, `username`, `password_hash`, `full_name`, `role`, `employee_id`, `created_at`) VALUES (11,'priya','10176e7b7b24d317acfcf8d2064cfd2f24e154f7b5a96603077d5ef813d6a6b6','Priya a/p Subramaniam','STAFF',9,'2026-12-08 02:54:37');
INSERT INTO `user_account` (`user_id`, `username`, `password_hash`, `full_name`, `role`, `employee_id`, `created_at`) VALUES (12,'kaixuan','10176e7b7b24d317acfcf8d2064cfd2f24e154f7b5a96603077d5ef813d6a6b6','Lee Kai Xuan','STAFF',10,'2026-12-08 02:54:37');
INSERT INTO `user_account` (`user_id`, `username`, `password_hash`, `full_name`, `role`, `employee_id`, `created_at`) VALUES (13,'hafiz','10176e7b7b24d317acfcf8d2064cfd2f24e154f7b5a96603077d5ef813d6a6b6','Hafiz bin Omar','STAFF',11,'2026-12-08 02:54:37');
INSERT INTO `user_account` (`user_id`, `username`, `password_hash`, `full_name`, `role`, `employee_id`, `created_at`) VALUES (14,'sitihajar','10176e7b7b24d317acfcf8d2064cfd2f24e154f7b5a96603077d5ef813d6a6b6','Siti Hajar binti Yusof','STAFF',12,'2026-12-21 10:00:00');
INSERT INTO `user_account` (`user_id`, `username`, `password_hash`, `full_name`, `role`, `employee_id`, `created_at`) VALUES (15,'raj','10176e7b7b24d317acfcf8d2064cfd2f24e154f7b5a96603077d5ef813d6a6b6','Raj a/l Murugan','STAFF',13,'2026-12-21 10:00:00');
INSERT INTO `user_account` (`user_id`, `username`, `password_hash`, `full_name`, `role`, `employee_id`, `created_at`) VALUES (16,'meiling','10176e7b7b24d317acfcf8d2064cfd2f24e154f7b5a96603077d5ef813d6a6b6','Tan Mei Ling','STAFF',14,'2026-12-21 10:00:00');
INSERT INTO `user_account` (`user_id`, `username`, `password_hash`, `full_name`, `role`, `employee_id`, `created_at`) VALUES (17,'daniel','10176e7b7b24d317acfcf8d2064cfd2f24e154f7b5a96603077d5ef813d6a6b6','Daniel Wong Kah Meng','STAFF',15,'2026-12-21 10:00:00');
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;


-- Manager and HR demo logins (migration 015): manager / manager123, hr / hrpay123
INSERT INTO user_account (username, password_hash, full_name, role)
SELECT 'manager', '866485796cfa8d7c0cf7111640205b83076433547577511d81f8030ae99ecea5', 'Manager', 'MANAGER'
WHERE NOT EXISTS (SELECT 1 FROM user_account WHERE username = 'manager');

INSERT INTO user_account (username, password_hash, full_name, role)
SELECT 'hr', '9c2748a173158d6837af69389a90766c799891cf1e1cd69ee9bb797295da53ff', 'HR Officer', 'HR'
WHERE NOT EXISTS (SELECT 1 FROM user_account WHERE username = 'hr');

SET FOREIGN_KEY_CHECKS=1;
