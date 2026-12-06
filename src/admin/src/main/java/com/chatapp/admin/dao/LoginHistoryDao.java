package com.chatapp.admin.dao;

import com.chatapp.admin.db.Db;
import com.chatapp.admin.model.LoginRow;
import com.chatapp.admin.model.Page;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** UserApp login history (Q03): S12 for every user, the S11 tab for one user. Names are the login-time snapshots. */
public final class LoginHistoryDao {

    private static final String COLUMNS = "logged_in_at, user_id, username_snapshot, full_name_snapshot";

    private final Db db;

    public LoginHistoryDao(Db db) {
        this.db = db;
    }

    /** S12: logins between two Vietnam-local dates (both included), newest first; {@code query} matches the snapshots. */
    public Page<LoginRow> page(LocalDate from, LocalDate to, String query, int page) throws SQLException {
        StringBuilder where = new StringBuilder("""
                logged_in_at >= (?::timestamp AT TIME ZONE 'Asia/Ho_Chi_Minh')
                AND logged_in_at < ((?::date + 1)::timestamp AT TIME ZONE 'Asia/Ho_Chi_Minh')
                """);
        List<Object> args = new ArrayList<>(List.of(from, to));
        if (query != null && !query.isBlank()) {
            where.append(" AND (strpos(lower(username_snapshot), lower(?)) > 0"
                    + " OR strpos(lower(full_name_snapshot), lower(?)) > 0)");
            args.add(query.strip());
            args.add(query.strip());
        }
        return db.read(c -> {
            long total = Db.count(c, "SELECT count(*) FROM login_history WHERE " + where, args.toArray());
            List<Object> pageArgs = new ArrayList<>(args);
            pageArgs.add(Page.SIZE);
            pageArgs.add((page - 1) * Page.SIZE);
            List<LoginRow> rows = Db.query(c, "SELECT " + COLUMNS + " FROM login_history WHERE " + where
                    + " ORDER BY logged_in_at DESC, login_id DESC LIMIT ? OFFSET ?",
                    LoginHistoryDao::login, pageArgs.toArray());
            return new Page<>(rows, page, Page.SIZE, total);
        });
    }

    /** UC-37: the latest 50 logins of one user. */
    public List<LoginRow> recentFor(long userId) throws SQLException {
        return db.read(c -> Db.query(c, "SELECT " + COLUMNS + " FROM login_history WHERE user_id = ?"
                + " ORDER BY logged_in_at DESC, login_id DESC LIMIT ?", LoginHistoryDao::login, userId, Page.SIZE));
    }

    private static LoginRow login(ResultSet row) throws SQLException {
        return new LoginRow(Db.localDateTime(row, "logged_in_at"), row.getLong("user_id"),
                row.getString("username_snapshot"), row.getString("full_name_snapshot"));
    }
}
