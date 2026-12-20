-- ============================================================
-- Migration 013: realistic (but invented) identity numbers
-- Supervisor item 14. Replaces the TEST-IC-0001 style placeholders with
-- invented values in the REAL FORMAT:
--   IC       YYMMDD-PB-###G  (valid birth date, JPN state code PB,
--                             last digit G odd = male, even = female)
--   SOCSO/EIS for a Malaysian citizen is the IC number itself (PERKESO
--             identifies Malaysians by the National Registration IC number),
--             so socso_number and eis_number are set equal to ic_number.
--   EPF      8-digit invented member number.
--   Bank     invented digits with a typical Malaysian length (10 to 14).
--   Phone    01x-xxxxxxx, all in the 555 block.
-- ALL NUMBERS ARE INVENTED and belong to no real person.
--
-- Data only, no table change. Safe to run twice: each row is matched by
-- its employee name AND its old TEST-IC value, so a second run, a renamed
-- employee, or the live 'Test Person' row (id 11) is left untouched.
-- Run on the scratch database first, then live (back up first).
-- ============================================================

USE smartshift;

UPDATE employee SET ic_number = '960418-08-2656', socso_number = '960418-08-2656', eis_number = '960418-08-2656',
    epf_number = '29042147', bank_account_number = '132322183406', contact_number = '013-5550001'
WHERE full_name = 'Aisha binti Rahman' AND ic_number = 'TEST-IC-0001';

UPDATE employee SET ic_number = '980902-08-9723', socso_number = '980902-08-9723', eis_number = '980902-08-9723',
    epf_number = '51594789', bank_account_number = '3253789656', contact_number = '011-5550002'
WHERE full_name = 'Ben Lim Jun Hao' AND ic_number = 'TEST-IC-0002';

UPDATE employee SET ic_number = '951227-07-4507', socso_number = '951227-07-4507', eis_number = '951227-07-4507',
    epf_number = '49462978', bank_account_number = '7043285457', contact_number = '011-5550003'
WHERE full_name = 'Chong Wei Hong' AND ic_number = 'TEST-IC-0003';

UPDATE employee SET ic_number = '900611-08-5784', socso_number = '900611-08-5784', eis_number = '900611-08-5784',
    epf_number = '74264535', bank_account_number = '21521676060327', contact_number = '011-5550004'
WHERE full_name = 'Devi a/p Krishnan' AND ic_number = 'TEST-IC-0004';

UPDATE employee SET ic_number = '030325-08-9239', socso_number = '030325-08-9239', eis_number = '030325-08-9239',
    epf_number = '43281321', bank_account_number = '12739099059952', contact_number = '013-5550005'
WHERE full_name = 'Farid bin Ismail' AND ic_number = 'TEST-IC-0005';

UPDATE employee SET ic_number = '050814-08-6589', socso_number = '050814-08-6589', eis_number = '050814-08-6589',
    epf_number = '99178500', bank_account_number = '175180241644', contact_number = '012-5550006'
WHERE full_name = 'Eugene' AND ic_number = 'TEST-IC-0006';

UPDATE employee SET ic_number = '880130-06-3423', socso_number = '880130-06-3423', eis_number = '880130-06-3423',
    epf_number = '22463469', bank_account_number = '38887334068', contact_number = '011-5550007'
WHERE full_name = 'Ali bin Hassan' AND ic_number = 'TEST-IC-0007';

UPDATE employee SET ic_number = '010709-10-3644', socso_number = '010709-10-3644', eis_number = '010709-10-3644',
    epf_number = '11090437', bank_account_number = '3263560567', contact_number = '013-5550008'
WHERE full_name = 'Nur Aina binti Zakaria' AND ic_number = 'TEST-IC-0008';

UPDATE employee SET ic_number = '991121-08-5678', socso_number = '991121-08-5678', eis_number = '991121-08-5678',
    epf_number = '52344964', bank_account_number = '8004862201', contact_number = '010-5550009'
WHERE full_name = 'Priya a/p Subramaniam' AND ic_number = 'TEST-IC-0009';

UPDATE employee SET ic_number = '970214-14-3553', socso_number = '970214-14-3553', eis_number = '970214-14-3553',
    epf_number = '05282032', bank_account_number = '157799605842', contact_number = '010-5550010'
WHERE full_name = 'Lee Kai Xuan' AND ic_number = 'TEST-IC-0010';

UPDATE employee SET ic_number = '041005-08-4905', socso_number = '041005-08-4905', eis_number = '041005-08-4905',
    epf_number = '08019285', bank_account_number = '21543033873969', contact_number = '013-5550011'
WHERE full_name = 'Hafiz bin Omar' AND ic_number = 'TEST-IC-0011';

SELECT employee_id, full_name, ic_number, bank_account_number, epf_number, contact_number
FROM employee ORDER BY employee_id;
