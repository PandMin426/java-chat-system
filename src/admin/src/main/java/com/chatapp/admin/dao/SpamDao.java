package com.chatapp.admin.dao;

import com.chatapp.admin.db.Db;
import com.chatapp.admin.model.AdminUser;
import com.chatapp.admin.model.Page;
import com.chatapp.admin.model.SpamRow;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** S14 (UC-41, Q07): spam reports in a Vietnam-local date range. Locking the reported user is {@link UserDao#setLocked}. */
public final class SpamDao {

    public enum Sort {
        TIME_DESC("r.reported_at DESC, r.report_id DESC"),
        TIME_ASC("r.reported_at ASC, r.report_id ASC"),
        USERNAME_ASC("lower(t.username) ASC, r.reported_at DESC, r.report_id DESC"),
        USERNAME_DESC("lower(t.username) DESC, r.reported_at DESC, r.report_id DESC");

        private final String orderBy;

        Sort(String orderBy) {
            this.orderBy = orderBy;
        }
    }

    private static final String FROM = """
            FROM spam_reports r
            JOIN users t ON t.user_id = r.reported_user_id
            JOIN users s ON s.user_id = r.reporter_id
            """;

    private final Db db;

    public SpamDao(Db db) {
        this.db = db;
    }

    /** Reports between two dates (both included); {@code query} matches the reported username or email (Excel 4.2). */
    public Page<SpamRow> page(LocalDate from, LocalDate to, String query, Sort sort, int page) throws SQLException {
        StringBuilder where = new StringBuilder("""
                WHERE r.reported_at >= (?::timestamp AT TIME ZONE 'Asia/Ho_Chi_Minh')
                AND r.reported_at < ((?::date + 1)::timestamp AT TIME ZONE 'Asia/Ho_Chi_Minh')
                """);
        List<Object> args = new ArrayList<>(List.of(from, to));
        if (query != null && !query.isBlank()) {
            where.append(" AND (strpos(lower(t.username), lower(?)) > 0 OR strpos(lower(t.email), lower(?)) > 0)");
            args.add(query.strip());
            args.add(query.strip());
        }
        return db.read(c -> {
            long total = Db.count(c, "SELECT count(*) " + FROM + where, args.toArray());
            List<Object> pageArgs = new ArrayList<>(args);
            pageArgs.add(Page.SIZE);
            pageArgs.add((page - 1) * Page.SIZE);
            List<SpamRow> rows = Db.query(c, """
                    SELECT r.report_id, r.reported_at, s.username AS reporter, r.reported_user_id,
                           t.username, t.full_name, t.email, r.reason, r.status
                    """ + FROM + where + " ORDER BY " + sort.orderBy + " LIMIT ? OFFSET ?",
                    SpamDao::report, pageArgs.toArray());
            return new Page<>(rows, page, Page.SIZE, total);
        });
    }

    /** "Bỏ qua" closes this one report (D38); a report already handled is refused. */
    public void dismiss(AdminUser actor, long reportId) throws SQLException {
        db.inTransaction(c -> {
            List<Long> users = Db.query(c, """
                    UPDATE spam_reports
                    SET status = 'DISMISSED', resolved_at = GREATEST(CURRENT_TIMESTAMP, reported_at),
                        resolved_by_user_id = ?
                    WHERE report_id = ? AND status = 'PENDING'
                    RETURNING reported_user_id
                    """, row -> row.getLong(1), actor.userId(), reportId);
            if (users.isEmpty()) {
                throw new DaoException("Báo cáo đã được xử lý. Tải lại danh sách.");
            }
            AuditDao.append(c, actor, "SPAM_DISMISSED", users.get(0), reportId, null);
            return null;
        });
    }

    private static SpamRow report(ResultSet row) throws SQLException {
        return new SpamRow(row.getLong("report_id"), Db.localDateTime(row, "reported_at"), row.getString("reporter"),
                row.getLong("reported_user_id"), row.getString("username"), row.getString("full_name"),
                row.getString("email"), row.getString("reason"), row.getString("status"));
    }
}
