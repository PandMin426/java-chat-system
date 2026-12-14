package com.chatapp.server.repository;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class DatabaseConnectionCheck {
    private final JdbcTemplate jdbc;

    public DatabaseConnectionCheck(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void verify() {
        try {
            if (Integer.valueOf(1).equals(jdbc.queryForObject("SELECT 1", Integer.class))) {
                return;
            }
        } catch (DataAccessException ignored) {
            // Do not include details from the configured JDBC URL in the startup exception.
        }
        throw new IllegalStateException("PostgreSQL connection check failed. Check db.url, db.user and db.password.");
    }
}
