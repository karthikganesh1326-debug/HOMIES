package com.homie.backend.config;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuthOtpPurposeColumnMigration implements ApplicationRunner {
    private static final Logger LOGGER = LoggerFactory.getLogger(AuthOtpPurposeColumnMigration.class);
    private static final int REQUIRED_LENGTH = 32;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        Boolean needsMigration = jdbcTemplate.query(
                "select data_type, character_maximum_length from information_schema.columns " +
                        "where table_schema = database() and table_name = 'auth_otps' and column_name = 'purpose'",
                resultSet -> {
                    if (!resultSet.next()) return false;
                    String dataType = resultSet.getString("data_type");
                    long length = resultSet.getLong("character_maximum_length");
                    return !"varchar".equalsIgnoreCase(dataType) || resultSet.wasNull() || length < REQUIRED_LENGTH;
                });

        if (Boolean.TRUE.equals(needsMigration)) {
            // This converts legacy MySQL ENUM columns and short VARCHAR columns without dropping existing values.
            jdbcTemplate.execute("alter table auth_otps modify column purpose varchar(32) not null");
            LOGGER.info("Migrated auth_otps.purpose to VARCHAR(32); existing OTP records were retained");
        }
    }
}
