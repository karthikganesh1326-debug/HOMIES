package com.homie.backend.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class AdminSchemaMigration implements ApplicationRunner {
    private final JdbcTemplate jdbc;

    public AdminSchemaMigration(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public void run(ApplicationArguments args) {
        addColumn("users", "role", "VARCHAR(16) NOT NULL DEFAULT 'USER'");
        addColumn("users", "created_at", "DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)");
        addColumn("users", "account_status", "VARCHAR(16) NOT NULL DEFAULT 'ACTIVE'");
        addColumn("users", "suspension_reason", "VARCHAR(1000) NULL");
        addColumn("users", "suspended_at", "DATETIME(6) NULL");
        addColumn("users", "suspended_by_admin_id", "BIGINT NULL");
        addColumn("users", "suspended_by_admin_email", "VARCHAR(255) NULL");
        jdbc.execute("CREATE TABLE IF NOT EXISTS admin_activity_logs (id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, admin_id BIGINT NOT NULL, admin_email VARCHAR(255) NOT NULL, action_type VARCHAR(48) NOT NULL, target_type VARCHAR(32) NOT NULL, target_id BIGINT NULL, target_label VARCHAR(255) NULL, reason VARCHAR(1000) NULL, created_at DATETIME(6) NOT NULL, INDEX idx_admin_activity_created(created_at))");
        jdbc.execute("CREATE TABLE IF NOT EXISTS content_reports (id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, reporter_id BIGINT NOT NULL, reporter_email VARCHAR(255) NOT NULL, target_type VARCHAR(16) NOT NULL, target_id BIGINT NOT NULL, target_owner_id BIGINT NULL, reason VARCHAR(32) NOT NULL, details VARCHAR(1000) NULL, status VARCHAR(16) NOT NULL DEFAULT 'PENDING', decision VARCHAR(1000) NULL, reviewed_by_admin_id BIGINT NULL, reviewed_by_admin_email VARCHAR(255) NULL, created_at DATETIME(6) NOT NULL, reviewed_at DATETIME(6) NULL, INDEX idx_reports_status_created(status,created_at), UNIQUE KEY uq_reporter_target(reporter_id,target_type,target_id))");
        repairUnmarkedLegacyStatuses();
        jdbc.execute("ALTER TABLE users MODIFY COLUMN account_status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE'");
    }

    private void addColumn(String table, String column, String definition) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?", Integer.class, table, column);
        if (count == null || count == 0) jdbc.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
    }

    public int repairUnmarkedLegacyStatuses() {
        int repaired = jdbc.update("""
                UPDATE users u
                   SET u.account_status = 'ACTIVE'
                 WHERE (u.account_status IS NULL OR TRIM(u.account_status) = '')
                   AND (u.suspension_reason IS NULL OR TRIM(u.suspension_reason) = '')
                   AND u.suspended_at IS NULL
                   AND u.suspended_by_admin_id IS NULL
                   AND (u.suspended_by_admin_email IS NULL OR TRIM(u.suspended_by_admin_email) = '')
                   AND NOT EXISTS (
                       SELECT 1 FROM admin_activity_logs a
                        WHERE a.action_type = 'USER_SUSPENDED'
                          AND a.target_type = 'USER'
                          AND a.target_id = u.id
                   )
                """);
        if (repaired > 0) {
            org.slf4j.LoggerFactory.getLogger(AdminSchemaMigration.class)
                    .info("Restored {} legacy user account statuses with no suspension metadata or audit record to ACTIVE", repaired);
        }
        return repaired;
    }
}
