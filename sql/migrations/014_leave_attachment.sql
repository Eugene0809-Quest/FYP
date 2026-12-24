-- Migration 014 (FYP2): optional file (medical certificate) on a leave request.
-- Adds one table: 20 tables become 21. Existing data is not changed.
-- Safe to run more than once.

USE smartshift;

CREATE TABLE IF NOT EXISTS leave_attachment (
    leave_id        INT PRIMARY KEY,
    file_name       VARCHAR(100) NOT NULL,
    mime_type       VARCHAR(50) NOT NULL,
    content         MEDIUMBLOB NOT NULL,
    uploaded_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_attachment_leave
        FOREIGN KEY (leave_id) REFERENCES leave_request(leave_id)
        ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB;
