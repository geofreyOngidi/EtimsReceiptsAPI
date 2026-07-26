-- ============================================================
-- V1: baseline schema — mirrors Taxscanner_m::install() in the existing
-- CodeIgniter WhatsApp bot EXACTLY (same table/column names and types),
-- so this Spring app operates on the identical ts_* tables.
--
-- If you're pointing this at a database where the PHP app has ALREADY
-- created these tables, don't run this migration at all — instead run
-- `mvn flyway:baseline -Dflyway.baselineVersion=1` once, so Flyway just
-- records "V1 already applied" without trying to re-run these
-- CREATE TABLEs. See README.md → "Pointing at an existing database".
-- ============================================================

CREATE TABLE ts_users (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    phone_number VARCHAR(20) NOT NULL,
    company_name VARCHAR(150) NULL,
    first_name VARCHAR(100) NULL,
    last_name VARCHAR(100) NULL,
    kra_pin VARCHAR(20) NULL,
    taxpayer_type VARCHAR(30) NULL COMMENT 'Individual or Non Individual, as returned by KRA',
    pin_status VARCHAR(30) NULL COMMENT 'e.g. Active — as returned by KRA at registration time',
    email VARCHAR(150) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'active',
    created_on DATETIME NOT NULL,
    modified_on DATETIME NOT NULL,
    UNIQUE (phone_number),
    INDEX (kra_pin)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE ts_accounts (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    kra_pin VARCHAR(20) NOT NULL,
    taxpayer_type VARCHAR(30) NULL,
    pin_status VARCHAR(30) NULL,
    company_name VARCHAR(150) NULL,
    first_name VARCHAR(100) NULL,
    last_name VARCHAR(100) NULL,
    created_on DATETIME NOT NULL,
    modified_on DATETIME NOT NULL,
    UNIQUE (kra_pin)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE ts_user_accounts (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    account_id INT NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'owner' COMMENT 'owner or delegate',
    created_on DATETIME NOT NULL,
    UNIQUE (user_id, account_id),
    INDEX (account_id),
    CONSTRAINT fk_ua_user FOREIGN KEY (user_id) REFERENCES ts_users (id) ON DELETE CASCADE,
    CONSTRAINT fk_ua_account FOREIGN KEY (account_id) REFERENCES ts_accounts (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE ts_receipts (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id INT NULL COMMENT 'who uploaded it — owner or delegate',
    account_id INT NULL COMMENT 'which KRA PIN this receipt is filed under',
    phone_number VARCHAR(20) NOT NULL,
    image_path VARCHAR(255) NULL,
    image_url VARCHAR(500) NULL,
    pdf_path VARCHAR(255) NULL COMMENT 'cached generated PDF copy of the receipt image',
    supplier_pin VARCHAR(20) NULL,
    supplier_name VARCHAR(150) NULL,
    buyer_pin VARCHAR(20) NULL,
    customer_name VARCHAR(150) NULL,
    invoice_number VARCHAR(100) NULL,
    cu_invoice_number VARCHAR(100) NULL,
    cu_serial_number VARCHAR(100) NULL,
    invoice_amount DECIMAL(14,2) NULL,
    total_excl_tax DECIMAL(14,2) NULL,
    tax_amount DECIMAL(14,2) NULL,
    invoice_date DATE NULL,
    source_channel VARCHAR(30) NOT NULL DEFAULT 'whatsapp_upload',
    extraction_method VARCHAR(20) NOT NULL DEFAULT 'manual'
        COMMENT 'manual = user typed every field; ai_vision = Claude read the image',
    raw_extraction_json TEXT NULL COMMENT 'Raw JSON returned by the AI extraction call, for audit/debugging',
    status VARCHAR(20) NOT NULL DEFAULT 'draft',
    verification_status VARCHAR(20) NOT NULL DEFAULT 'not_verified'
        COMMENT 'not_verified (Pending Verification), verified, or non_compliant — eTIMS check result',
    last_downloaded_on DATETIME NULL,
    created_on DATETIME NOT NULL,
    modified_on DATETIME NOT NULL,
    INDEX (phone_number),
    INDEX (user_id),
    INDEX (account_id),
    INDEX (invoice_date),
    INDEX (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE ts_receipt_items (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    receipt_id INT NOT NULL,
    item_name VARCHAR(150) NOT NULL,
    quantity DECIMAL(10,2) NOT NULL DEFAULT 1,
    unit_price DECIMAL(14,2) NOT NULL DEFAULT 0,
    line_amount DECIMAL(14,2) NOT NULL DEFAULT 0,
    created_on DATETIME NOT NULL,
    INDEX (receipt_id),
    CONSTRAINT fk_items_receipt FOREIGN KEY (receipt_id) REFERENCES ts_receipts (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE ts_receipt_downloads (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    receipt_id INT NULL,
    phone_number VARCHAR(20) NOT NULL,
    download_type VARCHAR(20) NOT NULL DEFAULT 'single_receipt',
    filter_applied VARCHAR(20) NULL,
    file_path VARCHAR(255) NULL,
    created_on DATETIME NOT NULL,
    INDEX (phone_number),
    INDEX (receipt_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
