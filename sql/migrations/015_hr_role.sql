-- ============================================================
-- Migration 015: separate Manager (time) and HR (money) logins.
-- Adds HR to user_account.role and creates one demo account of each.
-- Demo passwords: manager / manager123, hr / hrpay123.
-- Change them after the first login on any real database.
-- ============================================================

USE smartshift;

ALTER TABLE user_account
    MODIFY COLUMN role ENUM('MANAGER','ADMIN','STAFF','HR') NOT NULL DEFAULT 'MANAGER';

INSERT INTO user_account (username, password_hash, full_name, role)
SELECT 'manager', '866485796cfa8d7c0cf7111640205b83076433547577511d81f8030ae99ecea5', 'Manager', 'MANAGER'
WHERE NOT EXISTS (SELECT 1 FROM user_account WHERE username = 'manager');

INSERT INTO user_account (username, password_hash, full_name, role)
SELECT 'hr', '9c2748a173158d6837af69389a90766c799891cf1e1cd69ee9bb797295da53ff', 'HR Officer', 'HR'
WHERE NOT EXISTS (SELECT 1 FROM user_account WHERE username = 'hr');
