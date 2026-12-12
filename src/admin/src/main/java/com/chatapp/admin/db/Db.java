package com.chatapp.admin.db;

import com.chatapp.common.config.AppConfig;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/** AdminApp's JDBC access: a small HikariCP pool from {@code db.*} plus read / transaction helpers. */
public final class Db implements AutoCloseable {

    /** Reports and dates on screen use Vietnam time. */
    public static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final HikariDataSource pool;

    public Db(HikariConfig config) {
        pool = new HikariDataSource(config);
    }

    /** Pool from {@code db.url}, {@code db.user}, {@code db.password} in {@code config.properties}. */
    public static Db fromConfig(AppConfig config) {
        return new Db(settings(config));
    }

    /** Pool settings without opening a connection, so tests can add a schema before the pool starts. */
    public static HikariConfig settings(AppConfig config) {
        String url = config.get("db.url", null);
        if (url == null) {
            throw new IllegalStateException("db.url is missing in config.properties");
        }
        HikariConfig hikari = new HikariConfig();
        hikari.setJdbcUrl(url);
        hikari.setUsername(config.get("db.user", null));
        hikari.setPassword(config.get("db.password", null));
        hikari.setMaximumPoolSize(4);
        hikari.setConnectionTimeout(10_000);
        hikari.setPoolName("admin-db");
        return hikari;
    }

    @FunctionalInterface
    public interface Work<T> {
        T run(Connection connection) throws SQLException;
    }

    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet row) throws SQLException;
    }

    /** Runs read-only work on one pooled connection (auto-commit). */
    public <T> T read(Work<T> work) throws SQLException {
        try (Connection connection = pool.getConnection()) {
            return work.run(connection);
        }
    }

    /** Runs work in one transaction: commit on success, rollback on any exception. */
    public <T> T inTransaction(Work<T> work) throws SQLException {
        try (Connection connection = pool.getConnection()) {
            connection.setAutoCommit(false);
            try {
                T result = work.run(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public static <T> List<T> query(Connection connection, String sql, RowMapper<T> mapper, Object... args)
            throws SQLException {
        try (PreparedStatement statement = prepare(connection, sql, args); ResultSet rows = statement.executeQuery()) {
            List<T> result = new ArrayList<>();
            while (rows.next()) {
                result.add(mapper.map(rows));
            }
            return result;
        }
    }

    public static int update(Connection connection, String sql, Object... args) throws SQLException {
        try (PreparedStatement statement = prepare(connection, sql, args)) {
            return statement.executeUpdate();
        }
    }

    public static long count(Connection connection, String sql, Object... args) throws SQLException {
        return query(connection, sql, row -> row.getLong(1), args).get(0);
    }

    /** A {@code timestamptz} column as a Vietnam-local date, or null. */
    public static LocalDate localDate(ResultSet row, String column) throws SQLException {
        OffsetDateTime value = row.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.atZoneSameInstant(ZONE).toLocalDate();
    }

    /** A {@code timestamptz} column as Vietnam-local date and time, or null. */
    public static LocalDateTime localDateTime(ResultSet row, String column) throws SQLException {
        OffsetDateTime value = row.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.atZoneSameInstant(ZONE).toLocalDateTime();
    }

    private static PreparedStatement prepare(Connection connection, String sql, Object... args) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        for (int i = 0; i < args.length; i++) {
            statement.setObject(i + 1, args[i]);
        }
        return statement;
    }

    @Override
    public void close() {
        pool.close();
    }
}
