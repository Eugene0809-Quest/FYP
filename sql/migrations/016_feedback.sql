-- Migration 016: feedback from the admin to the manager and HR.

USE smartshift;

CREATE TABLE IF NOT EXISTS feedback (
    feedback_id  INT AUTO_INCREMENT PRIMARY KEY,
    sender_id    INT NULL,
    recipient    ENUM('MANAGER','HR') NOT NULL,
    message      VARCHAR(500) NOT NULL,
    reply        VARCHAR(500) NULL,
    created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    done_at      DATETIME NULL,
    CONSTRAINT fk_feedback_sender FOREIGN KEY (sender_id)
        REFERENCES user_account(user_id) ON DELETE SET NULL
) ENGINE=InnoDB;
