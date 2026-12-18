package com.chatapp.admin;

import com.chatapp.admin.db.Db;
import com.chatapp.common.config.AppConfig;
import com.zaxxer.hikari.HikariConfig;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * A throw-away schema on the database named by {@code -Dchat.config} (Supabase for this team): created, loaded with
 * {@code script/schema.sql} + {@link #ACCOUNTS} + {@link #FIXTURE}, and dropped by {@link #close()}.
 * Nothing outside that schema is touched. Without {@code -Dchat.config} the calling test class is skipped.
 */
final class TestDb implements AutoCloseable {

    /**
     * The four accounts {@code script/demo_data.sql} had before M11. The tests count rows, so they keep their own
     * copy instead of the video data, which has logins, chats and reports of its own.
     */
    static final String ACCOUNTS = """
            INSERT INTO users (username, email, password_hash, full_name, system_role, registration_source)
            VALUES ('demo_admin', 'demo_admin@example.test',
                    '$2a$10$ox2m2PORaWddZelqZN05EenO53b37wPkdd4.9MqiQGt9wGeaJE2.u', 'Quản trị Demo', 'ADMIN', 'INTERNAL'),
                   ('demo_an', 'demo_an@example.test',
                    '$2a$10$aVie9tZqfihuFpC6NNlN5u/kaOTXcMIkJ2LJ9F3dgGJAu2yMdbU/W', 'Nguyễn Văn An', 'USER', 'SELF_REGISTERED'),
                   ('demo_binh', 'demo_binh@example.test',
                    '$2a$10$6q4wLgLaszw1ZNCiPxgtMO6a/hdUarCRA4VTkN9OsqrS2avyGySA.', 'Trần Gia Bình', 'USER', 'SELF_REGISTERED'),
                   ('demo_chi', 'demo_chi@example.test',
                    '$2a$10$Tpj6TqaQgUvz7SxjiGdRuON/GqXAczlrcudU3AxDMOWnlOc5jX5rK', 'Lê Mai Chi', 'USER', 'SELF_REGISTERED');
            """;

    /** Fixture on top of the demo accounts; times are fixed so date filters can be checked. */
    static final String FIXTURE = """
            INSERT INTO users (username, email, password_hash, full_name, registration_source, account_status,
                               created_at, deleted_at)
            VALUES ('fx_an', 'fx_an@example.test', 'x', 'Phạm Fx An', 'SELF_REGISTERED', 'ACTIVE',
                    '2026-10-01 09:00+07', NULL),
                   ('fx_binh', 'fx_binh@example.test', 'x', 'Lê Fx Bình', 'SELF_REGISTERED', 'ACTIVE',
                    '2026-10-02 09:00+07', NULL),
                   ('fx_chi', 'fx_chi@example.test', 'x', 'Võ Fx Chi', 'SELF_REGISTERED', 'LOCKED',
                    '2026-10-03 09:00+07', NULL),
                   ('fx_gone', 'fx_gone@example.test', 'x', 'Fx Đã Xóa', 'SELF_REGISTERED', 'ACTIVE',
                    '2026-10-04 09:00+07', '2026-10-05 09:00+07');
            INSERT INTO friendships (user_low_id, user_high_id, created_at)
            SELECT least(a.user_id, b.user_id), greatest(a.user_id, b.user_id), timestamptz '2026-10-10 10:00+07'
            FROM users a, users b WHERE a.username = 'fx_an' AND b.username = 'fx_binh';
            INSERT INTO login_history (user_id, logged_in_at, username_snapshot, full_name_snapshot)
            SELECT user_id, t, username, full_name FROM users,
                   (VALUES (timestamptz '2026-11-01 00:30+07'), ('2026-11-15 10:00+07'), ('2026-11-30 23:59+07'),
                           ('2026-12-01 00:01+07')) AS v(t)
            WHERE username = 'fx_an';
            INSERT INTO spam_reports (reporter_id, reported_user_id, reason)
            SELECT r.user_id, t.user_id, 'Quảng cáo' FROM users r, users t
            WHERE r.username = 'fx_an' AND t.username = 'fx_binh';
            INSERT INTO conversations (conversation_type, created_by_user_id, group_name, created_at, closed_at)
            SELECT 'GROUP', user_id, 'Nhóm Fx mở', timestamptz '2026-11-02 08:00+07', NULL::timestamptz
            FROM users WHERE username = 'fx_an'
            UNION ALL
            SELECT 'GROUP', user_id, 'Nhóm Fx đóng', timestamptz '2026-11-03 08:00+07', timestamptz '2026-11-20 08:00+07'
            FROM users WHERE username = 'fx_an';
            INSERT INTO conversation_members (conversation_id, user_id)
            SELECT c.conversation_id, u.user_id FROM conversations c, users u
            WHERE c.group_name LIKE 'Nhóm Fx%' AND u.username IN ('fx_an', 'fx_binh', 'fx_chi');
            INSERT INTO membership_periods (conversation_id, user_id, conversation_type, group_role, joined_at)
            SELECT c.conversation_id, u.user_id, 'GROUP',
                   CASE WHEN u.username = 'fx_an' THEN 'ADMIN' ELSE 'MEMBER' END, c.created_at
            FROM conversations c, users u
            WHERE c.group_name LIKE 'Nhóm Fx%' AND u.username IN ('fx_an', 'fx_binh', 'fx_chi');
            """;

    final Db db;
    private final AppConfig config;
    private final String schema;

    private TestDb(AppConfig config, String schema, Db db) {
        this.config = config;
        this.schema = schema;
        this.db = db;
    }

    static TestDb create() throws Exception {
        String file = System.getProperty("chat.config");
        assumeTrue(file != null && !file.isBlank(),
                "Database tests skipped: pass -Dchat.config=<config.properties with db.*> (Supabase)");
        AppConfig config = AppConfig.load();
        String schema = "admin_test_" + UUID.randomUUID().toString().substring(0, 8);
        try (Connection admin = connect(config); Statement statement = admin.createStatement()) {
            statement.execute("CREATE SCHEMA " + schema);
        }
        HikariConfig settings = Db.settings(config);
        settings.setSchema(schema);
        Db db = new Db(settings);
        TestDb test = new TestDb(config, schema, db);
        try {
            for (String sql : new String[]{script("schema.sql"), ACCOUNTS, FIXTURE}) {
                test.execute(sql);
            }
        } catch (Exception e) {
            test.close();
            throw e;
        }
        return test;
    }

    /** Runs one statement in the test schema (fixture changes inside a test). */
    void execute(String sql) throws Exception {
        db.read(c -> {
            try (Statement statement = c.createStatement()) {
                statement.execute(sql);
            }
            return null;
        });
    }

    long count(String sql, Object... args) throws Exception {
        return db.read(c -> Db.count(c, sql, args));
    }

    long userId(String username) throws Exception {
        return count("SELECT user_id FROM users WHERE username = ?", username);
    }

    private static Connection connect(AppConfig config) throws Exception {
        return DriverManager.getConnection(config.get("db.url", null), config.get("db.user", null),
                config.get("db.password", null));
    }

    /** {@code script/<name>} found by walking up from the module folder. */
    private static String script(String name) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null && !Files.isRegularFile(dir.resolve("script").resolve(name))) {
            dir = dir.getParent();
        }
        if (dir == null) {
            throw new IllegalStateException("script/" + name + " not found above " + Path.of("").toAbsolutePath());
        }
        return Files.readString(dir.resolve("script").resolve(name));
    }

    @Override
    public void close() throws Exception {
        db.close();
        try (Connection admin = connect(config); Statement statement = admin.createStatement()) {
            statement.execute("DROP SCHEMA " + schema + " CASCADE");
        }
    }
}
