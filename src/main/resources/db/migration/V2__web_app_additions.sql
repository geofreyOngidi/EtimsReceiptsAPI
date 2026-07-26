-- ============================================================
-- V2: additive-only changes for the web dashboard. Nothing here removes
-- or renames anything the PHP bot relies on — it's purely new columns/
-- tables, so the WhatsApp bot keeps working unmodified against the same
-- database.
-- ============================================================

-- The WhatsApp bot has no concept of "admin" (it's a phone-first, PIN-
-- verified identity system with just owner/delegate). The web dashboard's
-- Admin tab needs a platform-admin flag that lives outside that model —
-- this is deliberately NOT inferable from ts_user_accounts.role.
ALTER TABLE ts_users
    ADD COLUMN is_admin TINYINT(1) NOT NULL DEFAULT 0 AFTER status;

-- The WhatsApp bot never needed OTP — a phone number is trusted the
-- moment it's texting from WhatsApp. The web login flow is a different
-- channel (a browser), so it needs its own step to prove "the person
-- typing on this website controls this WhatsApp number" — hence OTP,
-- delivered over WhatsApp using the same Twilio credentials the bot uses.
CREATE TABLE ts_otp_codes (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    phone_number VARCHAR(20) NOT NULL,
    code_hash VARCHAR(255) NOT NULL,
    expires_on DATETIME NOT NULL,
    consumed TINYINT(1) NOT NULL DEFAULT 0,
    created_on DATETIME NOT NULL,
    INDEX (phone_number),
    INDEX (expires_on)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
