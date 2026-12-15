package com.chatapp.admin.dao;

import com.chatapp.admin.db.Db;
import com.chatapp.admin.model.ActiveRow;
import com.chatapp.admin.model.FriendStatRow;
import com.chatapp.admin.model.NewUserRow;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/** S15–S17. Report periods include both selected days in Vietnam time. */
public final class StatsDao {

    private final Db db;

    public StatsDao(Db db) {
        this.db = db;
    }

    private static OffsetDateTime midnight(LocalDate date) {
        return date.atStartOfDay(Db.ZONE).toOffsetDateTime();
    }

    /** Q06 counts historical self-registrations even after an account is soft-deleted. */
    public List<NewUserRow> newUsers(LocalDate from, LocalDate to) throws SQLException {
        return db.read(c -> Db.query(c, """
                SELECT username, full_name, email, created_at FROM users
                WHERE registration_source = 'SELF_REGISTERED' AND created_at >= ? AND created_at < ?
                ORDER BY created_at DESC, user_id
                """, r -> new NewUserRow(r.getString("username"), r.getString("full_name"),
                r.getString("email"), Db.localDateTime(r, "created_at")), midnight(from), midnight(to.plusDays(1))));
    }

    /** Q02 uses the stored friendship graph in both directions, including retained identities. */
    public List<FriendStatRow> friendCounts() throws SQLException {
        return db.read(c -> Db.query(c, """
                WITH edges AS (
                    SELECT user_low_id AS src, user_high_id AS dst FROM friendships
                    UNION ALL SELECT user_high_id, user_low_id FROM friendships
                ), direct AS (
                    SELECT src, count(*) AS n FROM edges GROUP BY src
                ), second_degree AS (
                    SELECT a.src, count(DISTINCT b.dst) AS n
                    FROM edges a JOIN edges b ON b.src = a.dst
                    WHERE a.src <> b.dst
                      AND NOT EXISTS (SELECT 1 FROM edges d WHERE d.src = a.src AND d.dst = b.dst)
                    GROUP BY a.src
                )
                SELECT u.username, u.full_name, u.created_at,
                       coalesce(d.n, 0) AS direct_count, coalesce(s.n, 0) AS second_count
                FROM users u LEFT JOIN direct d ON d.src = u.user_id
                LEFT JOIN second_degree s ON s.src = u.user_id
                ORDER BY u.user_id
                """, r -> new FriendStatRow(r.getString("username"), r.getString("full_name"),
                Db.localDateTime(r, "created_at"), r.getInt("direct_count"), r.getInt("second_count"))));
    }

    /** Q05. Only successful UserApp logins qualify a user. Aggregate sends separately to avoid multiplying opens. */
    public List<ActiveRow> activity(LocalDate from, LocalDate to) throws SQLException {
        OffsetDateTime start = midnight(from);
        OffsetDateTime end = midnight(to.plusDays(1));
        return db.read(c -> Db.query(c, """
                WITH logins AS (
                    SELECT user_id, count(*) AS opens FROM login_history
                    WHERE logged_in_at >= ? AND logged_in_at < ? GROUP BY user_id
                ), sends AS (
                    SELECT m.sender_user_id AS user_id,
                           count(DISTINCT CASE WHEN c.private_user_low_id = m.sender_user_id
                               THEN c.private_user_high_id ELSE c.private_user_low_id END)
                               FILTER (WHERE m.conversation_type = 'PRIVATE') AS people,
                           count(DISTINCT m.conversation_id) FILTER (WHERE m.conversation_type = 'GROUP') AS groups_sent
                    FROM messages m JOIN conversations c USING (conversation_id)
                    WHERE m.sent_at >= ? AND m.sent_at < ? GROUP BY m.sender_user_id
                )
                SELECT u.username, u.full_name, u.created_at, l.opens,
                       coalesce(s.people, 0) AS people, coalesce(s.groups_sent, 0) AS groups_sent
                FROM logins l JOIN users u USING (user_id) LEFT JOIN sends s USING (user_id)
                ORDER BY u.user_id
                """, r -> new ActiveRow(r.getString("username"), r.getString("full_name"),
                Db.localDateTime(r, "created_at"), r.getInt("opens"), r.getInt("people"), r.getInt("groups_sent")),
                start, end, start, end));
    }

    // Q04: local month boundaries keep months with zero events in both charts.
    private static final String MONTHS = """
            WITH months AS (
                SELECT n, make_date(?, n, 1)::timestamp AS first_day FROM generate_series(1, 12) n
            )
            """;

    public Integer[] newUsersMonthly(int year) throws SQLException {
        return db.read(c -> Db.query(c, MONTHS + """
                SELECT count(u.user_id) FROM months m LEFT JOIN users u
                  ON u.registration_source = 'SELF_REGISTERED'
                 AND u.created_at >= (m.first_day AT TIME ZONE 'Asia/Ho_Chi_Minh')
                 AND u.created_at < ((m.first_day + interval '1 month') AT TIME ZONE 'Asia/Ho_Chi_Minh')
                GROUP BY m.n ORDER BY m.n
                """, r -> r.getInt(1), year).toArray(Integer[]::new));
    }

    public Integer[] activityMonthly(int year) throws SQLException {
        return db.read(c -> Db.query(c, MONTHS + """
                SELECT count(DISTINCT l.user_id) FROM months m LEFT JOIN login_history l
                  ON l.logged_in_at >= (m.first_day AT TIME ZONE 'Asia/Ho_Chi_Minh')
                 AND l.logged_in_at < ((m.first_day + interval '1 month') AT TIME ZONE 'Asia/Ho_Chi_Minh')
                GROUP BY m.n ORDER BY m.n
                """, r -> r.getInt(1), year).toArray(Integer[]::new));
    }
}
