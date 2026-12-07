package com.homie.backend.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProfileColumnMigration implements ApplicationRunner {
    private static final long REQUIRED_CAPACITY = 5_000_000L;

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        Long capacity = jdbcTemplate.queryForObject(
                "select character_maximum_length from information_schema.columns " +
                        "where table_schema = database() and table_name = 'users' and column_name = 'profile'",
                Long.class);

        if (capacity != null && capacity < REQUIRED_CAPACITY) {
            jdbcTemplate.execute("alter table users modify column profile MEDIUMTEXT null");
        }
    }
}
