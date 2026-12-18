package com.chatapp.admin;

import com.chatapp.admin.dao.AdminAuthDao;
import com.chatapp.admin.dao.DaoException;
import com.chatapp.admin.dao.SpamDao;
import com.chatapp.admin.dao.UserDao;
import com.chatapp.admin.db.Db;
import com.chatapp.admin.model.AdminUser;
import com.chatapp.admin.model.Page;
import com.chatapp.admin.model.SpamRow;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** admin-spam plan step 1 on a throw-away schema (see {@link TestDb}). Users made here start with "sp_". */
class SpamDaoTest {

    private static final LocalDate SEP_1 = LocalDate.of(2026, 9, 1);
    private static final LocalDate SEP_30 = LocalDate.of(2026, 9, 30);

    private static TestDb test;
    private static AdminUser admin;
    private static SpamDao spam;
    private static int nextReporter = 53;

    @BeforeAll
    static void open() throws Exception {
        test = TestDb.create();
        admin = new AdminAuthDao(test.db).login("demo_admin", "DemoAdmin2026");
        spam = new SpamDao(test.db);
        // One PENDING report per (reporter, reported) pair (spam_reports_pending_pair_uidx), so every report gets
        // its own reporter sp_r<n>.
        test.execute("""
                INSERT INTO users (username, email, password_hash, full_name, registration_source)
                SELECT 'sp_r' || n, 'sp_r' || n || '@example.test', 'x', 'Người Báo Cáo ' || n, 'SELF_REGISTERED'
                FROM generate_series(1, 70) AS n;
                INSERT INTO users (username, email, password_hash, full_name, registration_source)
                VALUES ('sp_lan', 'tranlan.work@example.test', 'x', 'Trần Lan', 'SELF_REGISTERED'),
                       ('sp_minh', 'sp_minh@example.test', 'x', 'Đỗ Minh', 'SELF_REGISTERED'),
                       ('sp_lock', 'sp_lock@example.test', 'x', 'Bị Khóa', 'SELF_REGISTERED'),
                       ('sp_other', 'sp_other@example.test', 'x', 'Người Khác', 'SELF_REGISTERED'),
                       ('sp_many', 'sp_many@example.test', 'x', 'Nhiều Báo Cáo', 'SELF_REGISTERED');
                """);
        // September window: three reports inside, one just before and one just after (Vietnam time).
        report("sp_minh", "2026-08-31 23:59+07", "trước");
        report("sp_minh", "2026-09-01 00:00+07", "đầu tháng");
        report("sp_lan", "2026-09-15 10:00+07", null);
        report("sp_minh", "2026-09-30 23:59+07", "cuối tháng");
        report("sp_lan", "2026-10-01 00:00+07", "sau");
        // July: 52 reports for paging.
        test.execute("""
                INSERT INTO spam_reports (reporter_id, reported_user_id, reason, reported_at)
                SELECT r.user_id, t.user_id, 'Lô ' || n, timestamptz '2026-07-01 08:00+07' + n * interval '1 minute'
                FROM generate_series(1, 52) AS n
                JOIN users r ON r.username = 'sp_r' || n
                JOIN users t ON t.username = 'sp_many'
                """);
    }

    @AfterAll
    static void close() throws Exception {
        if (test != null) {
            test.close();
        }
    }

    @Test
    void pageFiltersByVietnamDatesAndReportedUsernameOrEmail() throws Exception {
        Page<SpamRow> all = spam.page(SEP_1, SEP_30, null, SpamDao.Sort.TIME_DESC, 1);
        assertEquals(3, all.total());
        assertEquals(List.of("cuối tháng", "-", "đầu tháng"), reasons(all));
        SpamRow first = all.items().get(0);
        assertEquals(LocalDateTime.of(2026, 9, 30, 23, 59), first.reportedAt());
        assertEquals("sp_r56", first.reporterUsername());
        assertEquals("Đỗ Minh", first.reportedFullName());
        assertEquals("PENDING", first.status());

        Page<SpamRow> minh = spam.page(SEP_1, SEP_30, " MINH ", SpamDao.Sort.TIME_DESC, 1);
        assertEquals(2, minh.total());
        assertEquals(List.of("sp_minh", "sp_minh"), minh.items().stream().map(SpamRow::reportedUsername).toList());
        // Excel 4.2: part of the reported user's email, which does not contain the username.
        Page<SpamRow> lan = spam.page(SEP_1, SEP_30, "TRANLAN.WORK", SpamDao.Sort.TIME_DESC, 1);
        assertEquals(1, lan.total());
        assertEquals("sp_lan", lan.items().get(0).reportedUsername());
        assertEquals("tranlan.work@example.test", lan.items().get(0).reportedEmail());
        // The reporter's name and email are not searched.
        assertEquals(0, spam.page(SEP_1, SEP_30, "sp_r56", SpamDao.Sort.TIME_DESC, 1).total());
    }

    @Test
    void sortsByTimeAndByUsernameInTheDatabase() throws Exception {
        assertEquals(List.of("đầu tháng", "-", "cuối tháng"),
                reasons(spam.page(SEP_1, SEP_30, null, SpamDao.Sort.TIME_ASC, 1)));
        assertEquals(List.of("-", "cuối tháng", "đầu tháng"),
                reasons(spam.page(SEP_1, SEP_30, null, SpamDao.Sort.USERNAME_ASC, 1)));
        assertEquals(List.of("cuối tháng", "đầu tháng", "-"),
                reasons(spam.page(SEP_1, SEP_30, null, SpamDao.Sort.USERNAME_DESC, 1)));
    }

    @Test
    void pagesFiftyAtATime() throws Exception {
        LocalDate july = LocalDate.of(2026, 7, 1);
        Page<SpamRow> first = spam.page(july, july, "sp_many", SpamDao.Sort.TIME_DESC, 1);
        Page<SpamRow> second = spam.page(july, july, "sp_many", SpamDao.Sort.TIME_DESC, 2);
        assertEquals(52, first.total());
        assertEquals(2, first.pages());
        assertEquals(50, first.items().size());
        assertEquals(List.of("Lô 2", "Lô 1"), reasons(second));
        assertEquals("Hiển thị 51–52 / 52", second.summary());
    }

    @Test
    void dismissClosesOnlyThatReportOnce() throws Exception {
        long kept = report("sp_other", "2026-11-02 09:00+07", "giữ");
        long dismissed = report("sp_other", "2026-11-03 09:00+07", "bỏ qua");
        spam.dismiss(admin, dismissed);
        assertEquals(1, test.count("""
                SELECT count(*) FROM spam_reports
                WHERE report_id = ? AND status = 'DISMISSED' AND resolved_by_user_id = ? AND resolved_at IS NOT NULL
                """, dismissed, admin.userId()));
        assertEquals(1, test.count("SELECT count(*) FROM spam_reports WHERE report_id = ? AND status = 'PENDING'", kept));
        assertEquals(1, test.count("""
                SELECT count(*) FROM admin_audit_log
                WHERE event_type = 'SPAM_DISMISSED' AND target_report_id = ? AND target_user_id = ? AND actor_user_id = ?
                """, dismissed, test.userId("sp_other"), admin.userId()));
        assertEquals("Báo cáo đã được xử lý. Tải lại danh sách.",
                assertThrows(DaoException.class, () -> spam.dismiss(admin, dismissed)).getMessage());
    }

    @Test
    void lockResolvesEveryPendingReportAboutThatUserInOneTransaction() throws Exception {
        long userId = test.userId("sp_lock");
        long a = report("sp_lock", "2026-11-04 09:00+07", "một");
        long b = report("sp_lock", "2026-11-05 09:00+07", "hai");
        long dismissed = report("sp_lock", "2026-11-06 09:00+07", "đã bỏ qua");
        long otherUser = report("sp_lan", "2026-11-07 09:00+07", "người khác");
        spam.dismiss(admin, dismissed);

        new UserDao(test.db).setLocked(admin, userId, true, "Spam");

        assertEquals(1, test.count("SELECT count(*) FROM users WHERE user_id = ? AND account_status = 'LOCKED'", userId));
        assertEquals(2, test.count("""
                SELECT count(*) FROM spam_reports
                WHERE report_id IN (?, ?) AND status = 'RESOLVED' AND resolved_by_user_id = ?
                """, a, b, admin.userId()));
        assertEquals(1, test.count("SELECT count(*) FROM spam_reports WHERE report_id = ? AND status = 'DISMISSED'", dismissed));
        assertEquals(1, test.count("SELECT count(*) FROM spam_reports WHERE report_id = ? AND status = 'PENDING'", otherUser));
        assertEquals(1, test.count("""
                SELECT count(*) FROM admin_audit_log WHERE event_type = 'USER_LOCKED' AND target_user_id = ?
                """, userId));
        assertEquals(2, test.count("""
                SELECT count(*) FROM admin_audit_log
                WHERE event_type = 'SPAM_RESOLVED' AND target_user_id = ? AND target_report_id IN (?, ?)
                """, userId, a, b));
    }

    /** Adds a PENDING report from the next unused reporter (sp_r53, sp_r54, ...) at a fixed time; returns its id. */
    private static long report(String reported, String at, String reason) throws Exception {
        return test.db.read(c -> Db.query(c, """
                INSERT INTO spam_reports (reporter_id, reported_user_id, reason, reported_at)
                SELECT r.user_id, t.user_id, ?, ?::timestamptz FROM users r, users t
                WHERE r.username = 'sp_r' || ? AND t.username = ?
                RETURNING report_id
                """, row -> row.getLong(1), reason, at, nextReporter++, reported).get(0));
    }

    /** Reasons in row order, "-" for a NULL reason. */
    private static List<String> reasons(Page<SpamRow> page) {
        return page.items().stream().map(r -> r.reason() == null ? "-" : r.reason()).toList();
    }
}
