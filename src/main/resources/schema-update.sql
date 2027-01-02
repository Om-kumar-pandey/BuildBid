-- ============================================================================
-- BUILDBID DIRECT BUY & MATERIAL ORDERS SCHEMA COMPATIBILITY MIGRATION
-- ============================================================================
-- Purpose:
-- Align live MySQL database schema with JPA entity definitions for Direct Buy:
-- 1. material_orders.quotation_id: Allow NULL (Direct Buy orders originate from
--    accepted MaterialRequest records, not Quotation records).
--    MySQL UNIQUE index permits multiple NULL values without conflict.
-- 2. material_order_items.material_id: Allow NULL (Direct Buy requirements can
--    specify custom materials or materials without exact catalog match).
--    Preserves foreign key integrity to materials(id) when not NULL.
--
-- Safety Guarantees:
-- - Non-destructive: No tables or columns are dropped. Existing data is preserved.
-- - Quotation Integrity: Existing quotation-based orders keep their quotation_id.
-- - Rollback Safe: Only alters column constraint from NOT NULL to NULL.
-- ============================================================================

-- Step 1: Pre-Migration Nullability Check
SELECT TABLE_NAME, COLUMN_NAME, IS_NULLABLE, COLUMN_TYPE
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME IN ('material_orders', 'material_order_items')
  AND COLUMN_NAME IN ('quotation_id', 'material_id');

-- Step 2: Modify quotation_id column in material_orders to allow NULL values
ALTER TABLE material_orders MODIFY COLUMN quotation_id BIGINT NULL;

-- Step 3: Modify material_id column in material_order_items to allow NULL values
ALTER TABLE material_order_items MODIFY COLUMN material_id BIGINT NULL;

-- Step 4: Post-Migration Verification (Both MUST return IS_NULLABLE = 'YES')
SELECT TABLE_NAME, COLUMN_NAME, IS_NULLABLE, COLUMN_TYPE
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME IN ('material_orders', 'material_order_items')
  AND COLUMN_NAME IN ('quotation_id', 'material_id');

-- ============================================================================
-- BUILDBID PROFESSIONAL ACCOUNT SETTINGS — PROFILE PHOTO PERSISTENCE TABLE
-- ============================================================================
CREATE TABLE IF NOT EXISTS professional_profile_photos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    photo_data LONGBLOB NOT NULL,
    content_type VARCHAR(50) NOT NULL,
    file_name VARCHAR(255) NULL,
    file_size BIGINT NOT NULL,
    width INT NULL,
    height INT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NULL,
    CONSTRAINT fk_pro_photo_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- BUILDBID PROFESSIONAL ACCOUNT SETTINGS — PERSONAL INFORMATION COLUMNS
-- ============================================================================
ALTER TABLE users ADD COLUMN IF NOT EXISTS title VARCHAR(150) NULL;
ALTER TABLE users ADD COLUMN IF NOT EXISTS pincode VARCHAR(20) NULL;
ALTER TABLE users ADD COLUMN IF NOT EXISTS bio TEXT NULL;

-- ============================================================================
-- BUILDBID SECURE TRANSACTIONAL EMAIL OUTBOX (PHASE 4)
-- ============================================================================
CREATE TABLE IF NOT EXISTS email_outbox (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id VARCHAR(64) NOT NULL,
    user_id BIGINT NOT NULL,
    verification_id BIGINT NULL,
    recipient_email VARCHAR(150) NOT NULL,
    recipient_name VARCHAR(150) NULL,
    subject VARCHAR(255) NOT NULL,
    template_type VARCHAR(50) NOT NULL,
    encrypted_otp TEXT NULL,
    encryption_key_version INT NOT NULL DEFAULT 1,
    status VARCHAR(30) NOT NULL DEFAULT 'QUEUED',
    attempt_count INT NOT NULL DEFAULT 0,
    max_attempts INT NOT NULL DEFAULT 3,
    next_attempt_at DATETIME(6) NOT NULL,
    lease_owner VARCHAR(100) NULL,
    lease_expires_at DATETIME(6) NULL,
    last_error TEXT NULL,
    provider_message_id VARCHAR(150) NULL,
    payload_cleared_at DATETIME(6) NULL,
    sent_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_email_outbox_event_id UNIQUE (event_id),
    INDEX idx_email_outbox_poll (status, next_attempt_at, lease_expires_at),
    INDEX idx_email_outbox_user_status (user_id, status),
    INDEX idx_email_outbox_recipient (recipient_email),
    CONSTRAINT fk_email_outbox_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    CONSTRAINT fk_email_outbox_verif FOREIGN KEY (verification_id) REFERENCES user_verifications(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- BUILDBID USER ROLES COLUMN COMPATIBILITY MIGRATION (NON-DESTRUCTIVE)
-- ============================================================================
-- IMPORTANT: Run Step A (read-only diagnostics) against the target MySQL
-- database FIRST and inspect the actual column definition and existing values
-- BEFORE executing Step B.
--
-- Why this exists:
-- Production signup can fail with:
--   Data truncated for column 'role' at row 1
-- on:
--   INSERT INTO user_roles (user_id, role) VALUES (?, ?)
-- when an older MySQL user_roles.role column is defined as a restrictive
-- ENUM (e.g. ENUM('CUSTOMER','SELLER','SERVICE_PROVIDER')) or a VARCHAR
-- shorter than 16 characters (MATERIAL_SELLER = 15, SERVICE_PROVIDER = 16).
--
-- Safety Guarantees:
-- - Non-destructive: No DROP TABLE, no DELETE, no truncation of existing rows.
-- - Preserves all existing values, including legacy SELLER and SERVICE_PROVIDER.
-- - Supports all four canonical roles: CUSTOMER, CONTRACTOR, MATERIAL_SELLER,
--   PROFESSIONAL (plus legacy SELLER and SERVICE_PROVIDER).
-- - VARCHAR(50) matches @Column(name = "role", length = 50, nullable = false).
--
-- Step A: Pre-migration read-only inspection (RUN FIRST)
SELECT TABLE_NAME, COLUMN_NAME, COLUMN_TYPE, DATA_TYPE, CHARACTER_MAXIMUM_LENGTH, IS_NULLABLE
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'user_roles'
  AND COLUMN_NAME = 'role';

SELECT role, COUNT(*) AS existing_count FROM user_roles GROUP BY role;

-- Step B: Safe non-destructive migration (run ONLY after reviewing Step A)
-- Converts restrictive ENUM or narrow VARCHAR to VARCHAR(50) NOT NULL without
-- deleting or rewriting any existing role strings.
-- ALTER TABLE user_roles MODIFY COLUMN role VARCHAR(50) NOT NULL;

-- Step C: Post-migration verification
-- SELECT TABLE_NAME, COLUMN_NAME, COLUMN_TYPE, DATA_TYPE, CHARACTER_MAXIMUM_LENGTH, IS_NULLABLE
-- FROM information_schema.COLUMNS
-- WHERE TABLE_SCHEMA = DATABASE()
--   AND TABLE_NAME = 'user_roles'
--   AND COLUMN_NAME = 'role';
-- SELECT role, COUNT(*) AS verified_count FROM user_roles GROUP BY role;

