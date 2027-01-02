package com.marketplace.backend;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.*;

/**
 * BUILDBID - DIRECT BUY SCHEMA COMPATIBILITY MIGRATION SERVICE (Phase B)
 *
 * Inspects live relational database tables and safely migrates column definitions for Direct Buy
 * order compatibility when explicitly enabled by configuration:
 * 1. material_orders.quotation_id -> Allow NULL (Direct Buy orders originate from MaterialRequest, not Quotation)
 * 2. material_order_items.material_id -> Allow NULL (Direct Buy custom or unmatched items)
 *
 * Safety properties:
 * - Disabled by default: app.database.migration.auto-apply=false (never runs DDL in production unless explicitly enabled).
 * - Non-destructive: preserves all existing data, indexes, and relationships.
 * - Idempotent: checks DatabaseMetaData and information_schema before attempting DDL.
 * - Dialect-aware: supports both production MySQL and test/in-memory H2.
 * - Verified post-condition: confirms column nullability after execution.
 * - Clear diagnostics: logs explicit administrator instructions if DDL permissions fail.
 */
@Component
public class DatabaseSchemaMigrationService implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseSchemaMigrationService.class);

    private final DataSource dataSource;
    private boolean autoApplyMigration;

    public enum MigrationStatus {
        ALREADY_COMPLIANT,
        MIGRATED,
        SKIPPED_DISABLED,
        SKIPPED_TABLES_NOT_FOUND,
        FAILED
    }

    public static class MigrationResult {
        private final MigrationStatus status;
        private final boolean quotationIdNullable;
        private final boolean materialIdNullable;
        private final String message;

        public MigrationResult(MigrationStatus status, boolean quotationIdNullable, boolean materialIdNullable, String message) {
            this.status = status;
            this.quotationIdNullable = quotationIdNullable;
            this.materialIdNullable = materialIdNullable;
            this.message = message;
        }

        public MigrationStatus getStatus() { return status; }
        public boolean isQuotationIdNullable() { return quotationIdNullable; }
        public boolean isMaterialIdNullable() { return materialIdNullable; }
        public String getMessage() { return message; }
    }

    @Autowired
    public DatabaseSchemaMigrationService(
            DataSource dataSource,
            @Value("${app.database.migration.auto-apply:${AUTO_MIGRATE_SCHEMA:false}}") boolean autoApplyMigration) {
        this.dataSource = dataSource;
        this.autoApplyMigration = autoApplyMigration;
    }

    public DatabaseSchemaMigrationService(DataSource dataSource) {
        this(dataSource, false);
    }

    public boolean isAutoApplyEnabled() {
        return autoApplyMigration;
    }

    public void setAutoApplyEnabled(boolean autoApplyMigration) {
        this.autoApplyMigration = autoApplyMigration;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!autoApplyMigration) {
            log.info("Direct Buy schema automatic migration is disabled by default (app.database.migration.auto-apply=false). Skipping startup DDL.");
            return;
        }
        log.info("Checking Direct Buy schema compatibility for material_orders and material_order_items...");
        try {
            MigrationResult result = checkAndApplyMigrations();
            log.info("Direct Buy schema compatibility check result: status={}, quotationIdNullable={}, materialIdNullable={}, message={}",
                    result.getStatus(), result.isQuotationIdNullable(), result.isMaterialIdNullable(), result.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error during Direct Buy schema compatibility verification: {}", e.getMessage(), e);
        }
    }

    /**
     * Inspects column nullability and applies the necessary ALTER statements if needed.
     * Evaluates autoApplyMigration configuration before executing DDL.
     * Safe to invoke multiple times (idempotent).
     */
    public synchronized MigrationResult checkAndApplyMigrations() {
        return checkAndApplyMigrations(false);
    }

    /**
     * Inspects column nullability and applies the necessary ALTER statements if needed.
     * When force is false, respects the autoApplyMigration property.
     * When force is true, applies migration regardless of property (used by explicit administrator/test invocations).
     */
    public synchronized MigrationResult checkAndApplyMigrations(boolean force) {
        if (!force && !autoApplyMigration) {
            log.info("Direct Buy schema migration skipped: automatic migration is disabled by configuration (app.database.migration.auto-apply=false).");
            return new MigrationResult(
                    MigrationStatus.SKIPPED_DISABLED,
                    false,
                    false,
                    "Automatic schema migration is disabled by configuration (app.database.migration.auto-apply=false)."
            );
        }

        if (dataSource == null) {
            return new MigrationResult(MigrationStatus.FAILED, false, false, "DataSource is null");
        }

        try (Connection conn = dataSource.getConnection()) {
            DatabaseMetaData metaData = conn.getMetaData();
            String dbProduct = metaData.getDatabaseProductName() != null ? metaData.getDatabaseProductName().toLowerCase() : "";
            boolean isH2 = dbProduct.contains("h2");

            try {
                ensureEmailOutboxTable(conn, metaData, isH2);
            } catch (SQLException outboxEx) {
                log.error("Email outbox schema migration DDL failed [SQLState: {}, ErrorCode: {}]: {}. " +
                          "If the database user lacks CREATE TABLE privileges, run src/main/resources/schema-update.sql manually.",
                        outboxEx.getSQLState(), outboxEx.getErrorCode(), outboxEx.getMessage(), outboxEx);
                return new MigrationResult(MigrationStatus.FAILED, false, false,
                        "Email outbox migration failed: " + outboxEx.getMessage());
            }

            try {
                ensureUserRolesColumnCompatibility(conn, metaData, isH2);
            } catch (SQLException roleColEx) {
                log.error("user_roles.role schema compatibility migration DDL failed [SQLState: {}, ErrorCode: {}]: {}. " +
                          "Inspect SHOW CREATE TABLE user_roles and run the user_roles block in src/main/resources/schema-update.sql manually.",
                        roleColEx.getSQLState(), roleColEx.getErrorCode(), roleColEx.getMessage(), roleColEx);
                return new MigrationResult(MigrationStatus.FAILED, false, false,
                        "user_roles.role migration failed: " + roleColEx.getMessage());
            }

            boolean ordersTableExists = tableExists(conn, metaData, "material_orders");
            boolean itemsTableExists = tableExists(conn, metaData, "material_order_items");

            if (!ordersTableExists && !itemsTableExists) {
                return new MigrationResult(
                        MigrationStatus.SKIPPED_TABLES_NOT_FOUND,
                        true,
                        true,
                        "Neither material_orders nor material_order_items table exists yet; skipped migration."
                );
            }

            boolean quotationNullable = !ordersTableExists || isColumnNullable(conn, metaData, "material_orders", "quotation_id");
            boolean materialNullable = !itemsTableExists || isColumnNullable(conn, metaData, "material_order_items", "material_id");

            if (quotationNullable && materialNullable) {
                return new MigrationResult(
                        MigrationStatus.ALREADY_COMPLIANT,
                        true,
                        true,
                        "Schema is already compatible: material_orders.quotation_id and material_order_items.material_id permit NULL."
                );
            }

            log.info("Direct Buy schema requires modification: quotation_id nullable={}, material_id nullable={}. Applying DDL...",
                    quotationNullable, materialNullable);

            try (Statement stmt = conn.createStatement()) {
                if (!quotationNullable && ordersTableExists) {
                    if (isH2) {
                        executeH2AlterNullable(stmt, "material_orders", "quotation_id");
                    } else {
                        stmt.execute("ALTER TABLE material_orders MODIFY COLUMN quotation_id BIGINT NULL");
                    }
                    log.info("Executed ALTER TABLE material_orders to make quotation_id NULLABLE.");
                }

                if (!materialNullable && itemsTableExists) {
                    if (isH2) {
                        executeH2AlterNullable(stmt, "material_order_items", "material_id");
                    } else {
                        stmt.execute("ALTER TABLE material_order_items MODIFY COLUMN material_id BIGINT NULL");
                    }
                    log.info("Executed ALTER TABLE material_order_items to make material_id NULLABLE.");
                }
            } catch (SQLException ddlEx) {
                log.error("Direct Buy schema migration DDL failed [SQLState: {}, ErrorCode: {}]: {}. " +
                          "If the database user lacks ALTER privileges, run src/main/resources/schema-update.sql manually.",
                        ddlEx.getSQLState(), ddlEx.getErrorCode(), ddlEx.getMessage(), ddlEx);
                return new MigrationResult(MigrationStatus.FAILED, quotationNullable, materialNullable,
                        "DDL execution failed: " + ddlEx.getMessage());
            }

            // Post-migration verification
            boolean postQuotationNullable = !ordersTableExists || isColumnNullable(conn, metaData, "material_orders", "quotation_id");
            boolean postMaterialNullable = !itemsTableExists || isColumnNullable(conn, metaData, "material_order_items", "material_id");

            if (postQuotationNullable && postMaterialNullable) {
                return new MigrationResult(
                        MigrationStatus.MIGRATED,
                        true,
                        true,
                        "Successfully migrated material_orders.quotation_id and material_order_items.material_id to NULLABLE."
                );
            } else {
                return new MigrationResult(
                        MigrationStatus.FAILED,
                        postQuotationNullable,
                        postMaterialNullable,
                        "Post-migration check failed: columns are still NOT NULL after ALTER TABLE execution."
                );
            }

        } catch (SQLException e) {
            log.error("Direct Buy schema inspection/migration encountered database error: {}", e.getMessage(), e);
            return new MigrationResult(MigrationStatus.FAILED, false, false, "Database error: " + e.getMessage());
        }
    }

    private void executeH2AlterNullable(Statement stmt, String tableName, String columnName) throws SQLException {
        // H2 supports: ALTER TABLE <table> ALTER COLUMN <column> DROP NOT NULL; or SET NULL;
        try {
            stmt.execute("ALTER TABLE " + tableName + " ALTER COLUMN " + columnName + " DROP NOT NULL");
        } catch (SQLException e) {
            try {
                stmt.execute("ALTER TABLE " + tableName + " ALTER COLUMN " + columnName + " SET NULL");
            } catch (SQLException e2) {
                stmt.execute("ALTER TABLE " + tableName + " ALTER COLUMN " + columnName + " BIGINT NULL");
            }
        }
    }

    public void ensureEmailOutboxTable(Connection conn) throws SQLException {
        DatabaseMetaData metaData = conn.getMetaData();
        String dbProduct = metaData.getDatabaseProductName() != null ? metaData.getDatabaseProductName().toLowerCase() : "";
        boolean isH2 = dbProduct.contains("h2");
        ensureEmailOutboxTable(conn, metaData, isH2);
    }

    public void ensureEmailOutboxTable(Connection conn, DatabaseMetaData metaData, boolean isH2) throws SQLException {
        boolean outboxExists = tableExists(conn, metaData, "email_outbox");
        if (!outboxExists) {
            log.info("Outbox schema check: email_outbox table does not exist. Creating table...");
            createEmailOutboxTableIfNotExists(conn, isH2);
            if (!tableExists(conn, metaData, "email_outbox")) {
                throw new SQLException("Post-creation verification failed: email_outbox table does not exist after creation attempt.");
            }
        }
    }

    public void createEmailOutboxTableIfNotExists(Connection conn, boolean isH2) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            if (isH2) {
                stmt.execute("""
                    CREATE TABLE IF NOT EXISTS email_outbox (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        event_id VARCHAR(64) NOT NULL,
                        user_id BIGINT NOT NULL,
                        verification_id BIGINT NULL,
                        recipient_email VARCHAR(150) NOT NULL,
                        recipient_name VARCHAR(150) NULL,
                        subject VARCHAR(255) NOT NULL,
                        template_type VARCHAR(50) NOT NULL,
                        encrypted_otp CLOB NULL,
                        encryption_key_version INT NOT NULL DEFAULT 1,
                        status VARCHAR(30) NOT NULL DEFAULT 'QUEUED',
                        attempt_count INT NOT NULL DEFAULT 0,
                        max_attempts INT NOT NULL DEFAULT 3,
                        next_attempt_at TIMESTAMP NOT NULL,
                        lease_owner VARCHAR(100) NULL,
                        lease_expires_at TIMESTAMP NULL,
                        last_error CLOB NULL,
                        provider_message_id VARCHAR(150) NULL,
                        payload_cleared_at TIMESTAMP NULL,
                        sent_at TIMESTAMP NULL,
                        created_at TIMESTAMP NOT NULL,
                        updated_at TIMESTAMP NOT NULL,
                        CONSTRAINT uk_email_outbox_event_id UNIQUE (event_id)
                    )
                """);
            } else {
                stmt.execute("""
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
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                """);
            }
            log.info("Executed CREATE TABLE IF NOT EXISTS email_outbox.");
        }
    }

    /**
     * Non-destructively verifies that user_roles.role can store all four canonical BuildBid roles
     * (CUSTOMER, CONTRACTOR, MATERIAL_SELLER, PROFESSIONAL) as well as legacy roles
     * (SELLER, SERVICE_PROVIDER). When invoked with auto-migration enabled (or force=true),
     * widens a restrictive ENUM or narrow VARCHAR(< 50) to VARCHAR(50) without
     * dropping tables or modifying existing rows.
     */
    public void ensureUserRolesColumnCompatibility(Connection conn, DatabaseMetaData metaData, boolean isH2) throws SQLException {
        if (!tableExists(conn, metaData, "user_roles")) {
            return;
        }

        if (isH2) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT DATA_TYPE, CHARACTER_MAXIMUM_LENGTH FROM information_schema.COLUMNS " +
                    "WHERE LOWER(TABLE_NAME) = 'user_roles' AND LOWER(COLUMN_NAME) = 'role'")) {
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String dataType = rs.getString("DATA_TYPE");
                        long maxLen = rs.getLong("CHARACTER_MAXIMUM_LENGTH");
                        boolean tooNarrow = dataType == null
                                || dataType.toLowerCase().contains("enum")
                                || (maxLen > 0 && maxLen < 50);
                        if (tooNarrow) {
                            try (Statement stmt = conn.createStatement()) {
                                stmt.execute("ALTER TABLE user_roles ALTER COLUMN role VARCHAR(50) NOT NULL");
                            }
                            log.info("Migrated H2 user_roles.role to VARCHAR(50) NOT NULL.");
                        }
                    }
                }
            }
            return;
        }

        // MySQL: inspect information_schema.COLUMNS for exact COLUMN_TYPE (ENUM vs VARCHAR(N))
        String columnType = null;
        String dataType = null;
        long maxLen = 0;
        String isNullable = "YES";
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COLUMN_TYPE, DATA_TYPE, CHARACTER_MAXIMUM_LENGTH, IS_NULLABLE " +
                "FROM information_schema.COLUMNS " +
                "WHERE TABLE_SCHEMA = DATABASE() AND LOWER(TABLE_NAME) = 'user_roles' AND LOWER(COLUMN_NAME) = 'role'")) {
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    columnType = rs.getString("COLUMN_TYPE");
                    dataType = rs.getString("DATA_TYPE");
                    maxLen = rs.getLong("CHARACTER_MAXIMUM_LENGTH");
                    isNullable = rs.getString("IS_NULLABLE");
                }
            }
        }

        if (columnType == null || dataType == null) {
            return;
        }

        String lowerDataType = dataType.toLowerCase();
        boolean isEnum = lowerDataType.contains("enum");
        boolean isNarrowVarchar = lowerDataType.contains("varchar") && maxLen < 50;
        if (!isEnum && !isNarrowVarchar) {
            return;
        }

        // Preserve existing rows even if NULL values existed historically
        String nullabilityClause = "YES".equalsIgnoreCase(isNullable) ? "NULL" : "NOT NULL";
        log.info("Detected incompatible user_roles.role column (COLUMN_TYPE={}, maxLen={}). Widening safely to VARCHAR(50) {}...",
                columnType, maxLen, nullabilityClause);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("ALTER TABLE user_roles MODIFY COLUMN role VARCHAR(50) " + nullabilityClause);
        }
        log.info("Migrated MySQL user_roles.role from {} to VARCHAR(50) {}.", columnType, nullabilityClause);
    }

    public boolean tableExists(Connection conn, DatabaseMetaData meta, String tableName) throws SQLException {
        String catalog = conn.getCatalog();
        try (ResultSet rs = meta.getTables(catalog, null, tableName, new String[]{"TABLE"})) {
            if (rs.next()) return true;
        }
        try (ResultSet rs = meta.getTables(catalog, null, tableName.toUpperCase(), new String[]{"TABLE"})) {
            if (rs.next()) return true;
        }
        try (ResultSet rs = meta.getTables(catalog, null, tableName.toLowerCase(), new String[]{"TABLE"})) {
            if (rs.next()) return true;
        }
        return false;
    }

    public boolean isColumnNullable(Connection conn, DatabaseMetaData meta, String tableName, String columnName) throws SQLException {
        String catalog = conn.getCatalog();

        // 1. Check via DatabaseMetaData.getColumns
        for (String tName : new String[]{tableName, tableName.toUpperCase(), tableName.toLowerCase()}) {
            for (String cName : new String[]{columnName, columnName.toUpperCase(), columnName.toLowerCase()}) {
                try (ResultSet rs = meta.getColumns(catalog, null, tName, cName)) {
                    if (rs.next()) {
                        int nullable = rs.getInt("NULLABLE");
                        if (nullable == DatabaseMetaData.columnNullable) {
                            return true;
                        } else if (nullable == DatabaseMetaData.columnNoNulls) {
                            return false;
                        }
                        String isNullableStr = rs.getString("IS_NULLABLE");
                        if ("YES".equalsIgnoreCase(isNullableStr)) {
                            return true;
                        } else if ("NO".equalsIgnoreCase(isNullableStr)) {
                            return false;
                        }
                    }
                }
            }
        }

        // 2. Fallback check via information_schema
        String dbProduct = meta.getDatabaseProductName() != null ? meta.getDatabaseProductName().toLowerCase() : "";
        String sql;
        if (dbProduct.contains("mysql")) {
            sql = "SELECT IS_NULLABLE FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND LOWER(TABLE_NAME) = LOWER(?) AND LOWER(COLUMN_NAME) = LOWER(?)";
        } else {
            sql = "SELECT IS_NULLABLE FROM INFORMATION_SCHEMA.COLUMNS WHERE LOWER(TABLE_NAME) = LOWER(?) AND LOWER(COLUMN_NAME) = LOWER(?)";
        }

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tableName);
            ps.setString(2, columnName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String isNullable = rs.getString("IS_NULLABLE");
                    return "YES".equalsIgnoreCase(isNullable);
                }
            }
        } catch (SQLException ignored) {
            // If information_schema query fails, default to assuming nullable to avoid blocking startup
        }

        return true;
    }
}
