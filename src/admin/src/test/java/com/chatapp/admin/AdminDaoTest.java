package com.chatapp.admin;

import com.chatapp.admin.dao.AdminAuthDao;
import com.chatapp.admin.dao.DaoException;
import com.chatapp.admin.dao.GroupDao;
import com.chatapp.admin.dao.LoginHistoryDao;
import com.chatapp.admin.dao.UserDao;
import com.chatapp.admin.db.Db;
import com.chatapp.admin.model.AdminUser;
import com.chatapp.admin.model.GroupMember;
import com.chatapp.admin.model.GroupRow;
import com.chatapp.admin.model.LoginRow;
import com.chatapp.admin.model.Page;
import com.chatapp.admin.model.UserRow;
import com.chatapp.common.security.Passwords;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** DAO checks of plan step 2 on a throw-away schema (see {@link TestDb}). Users made here start with "new_". */
class AdminDaoTest {

    private static TestDb test;
    private static AdminUser admin;
    private static UserDao users;

    @BeforeAll
    static void open() throws Exception {
        test = TestDb.create();
        admin = new AdminAuthDao(test.db).login("demo_admin", "DemoAdmin2026");
        users = new UserDao(test.db);
    }

    @AfterAll
    static void close() throws Exception {
        if (test != null) {
            test.close();
        }
    }

    @Test
    void loginAcceptsOnlyAnActiveAdminAndWritesAuditNotLoginHistory() throws Exception {
        AdminAuthDao auth = new AdminAuthDao(test.db);
        assertEquals("demo_admin", admin.username());
        assertEquals("demo_admin", auth.login("DEMO_ADMIN", "DemoAdmin2026").username());
        assertEquals(2, test.count("SELECT count(*) FROM admin_audit_log WHERE actor_user_id = ? AND event_type = 'LOGIN_SUCCESS'",
                admin.userId()));
        assertEquals(0, test.count("SELECT count(*) FROM login_history WHERE user_id = ?", admin.userId()));

        refused("Tên đăng nhập hoặc mật khẩu không đúng.", () -> auth.login("demo_admin", "wrong-password1"));
        refused("Tên đăng nhập hoặc mật khẩu không đúng.", () -> auth.login("nobody_here", "DemoAdmin2026"));
        refused("Tài khoản không có quyền quản trị.", () -> auth.login("demo_an", "DemoAn2026"));
        test.execute("""
                INSERT INTO users (username, email, password_hash, full_name, system_role, registration_source,
                                   account_status)
                VALUES ('locked_admin', 'locked_admin@example.test', '%s', 'Admin Bị Khóa', 'ADMIN', 'INTERNAL', 'LOCKED')
                """.formatted(Passwords.hash("Locked2026")));
        refused("Tài khoản đã bị khóa.", () -> auth.login("locked_admin", "Locked2026"));
    }

    @Test
    void pageFiltersSortsAndCountsUsersOnly() throws Exception {
        Page<UserRow> all = users.page("fx_", null, UserDao.Sort.CREATED_ASC, 1);
        assertEquals(3, all.total(), "fx_gone is deleted");
        assertEquals(List.of("fx_an", "fx_binh", "fx_chi"), usernames(all));
        assertEquals(List.of("fx_binh", "fx_an", "fx_chi"), usernames(users.page("fx_", null, UserDao.Sort.NAME_ASC, 1)));
        assertEquals(List.of("fx_chi", "fx_an", "fx_binh"), usernames(users.page("fx_", null, UserDao.Sort.NAME_DESC, 1)));
        assertEquals(List.of("fx_chi"), usernames(users.page("fx_", true, UserDao.Sort.CREATED_ASC, 1)));
        assertEquals(List.of("fx_an", "fx_binh"), usernames(users.page("fx_", false, UserDao.Sort.CREATED_ASC, 1)));
        assertEquals(List.of("fx_binh"), usernames(users.page("FX Bình", null, UserDao.Sort.CREATED_ASC, 1)));
        assertEquals(0, users.page("demo_admin", null, UserDao.Sort.CREATED_ASC, 1).total(), "admins are not listed");

        Page<UserRow> second = users.page("fx_", null, UserDao.Sort.CREATED_ASC, 2);
        assertTrue(second.items().isEmpty());
        assertEquals(3, second.total());
        assertEquals("Hiển thị 1–3 / 3", all.summary());
        UserRow chi = all.items().get(2);
        assertTrue(chi.locked());
        assertEquals(LocalDate.of(2026, 10, 3), chi.created());
    }

    @Test
    void createValidatesLikeRegisterAndMapsDuplicatesToTheirField() throws Exception {
        long id = users.create(admin, form("new_one", "new_one@example.test"), "Initial2026");
        assertEquals(1, test.count("""
                SELECT count(*) FROM users WHERE user_id = ? AND registration_source = 'INTERNAL'
                  AND must_change_password AND system_role = 'USER'
                """, id));
        String hash = test.db.read(c -> Db.query(c,
                "SELECT password_hash FROM users WHERE user_id = ?", row -> row.getString(1), id).get(0));
        assertTrue(Passwords.matches("Initial2026", hash));
        assertAudit("USER_CREATED", id);

        field("username", () -> users.create(admin, form("NEW_ONE", "other@example.test"), "Initial2026"));
        field("username", () -> users.create(admin, form("fx_gone", "other@example.test"), "Initial2026"));
        field("email", () -> users.create(admin, form("new_two", "FX_GONE@example.test"), "Initial2026"));
        field("username", () -> users.create(admin, form("ab", "ab@example.test"), "Initial2026"));
        field("email", () -> users.create(admin, form("new_three", "not-an-email"), "Initial2026"));
        field("password", () -> users.create(admin, form("new_three", "new_three@example.test"), "short1"));
        field("password", () -> users.create(admin, form("new_three", "new_three@example.test"), "onlyletters"));
        field("password", () -> users.create(admin, form("new_three", "new_three@example.test"),
                "Aa1" + "é".repeat(40)));
        field("fullName", () -> users.create(admin, new UserRow(0, "new_three", " ", "n3@example.test", null, null,
                null, null, false), "Initial2026"));
        field("gender", () -> users.create(admin, new UserRow(0, "new_three", "Tên", "n3@example.test", "X", null,
                null, null, false), "Initial2026"));
        assertEquals(0, test.count("SELECT count(*) FROM users WHERE username = 'new_three'"));
    }

    @Test
    void updateChangesTheProfileButNeverTheUsername() throws Exception {
        long id = users.create(admin, form("new_upd", "new_upd@example.test"), "Initial2026");
        users.update(admin, new UserRow(id, "renamed_attempt", "Tên Mới", "new_upd2@example.test", "Nữ",
                LocalDate.of(2004, 2, 29), "Quận 5", null, false));
        UserRow saved = users.page("new_upd", null, UserDao.Sort.CREATED_ASC, 1).items().get(0);
        assertEquals("new_upd", saved.username());
        assertEquals("Tên Mới", saved.fullName());
        assertEquals("new_upd2@example.test", saved.email());
        assertEquals("Nữ", saved.gender());
        assertEquals(LocalDate.of(2004, 2, 29), saved.birthDate());
        assertEquals("Quận 5", saved.address());
        assertAudit("USER_UPDATED", id);
        field("email", () -> users.update(admin, new UserRow(id, "new_upd", "Tên Mới", "Demo_An@example.test", null,
                null, null, null, false)));
    }

    @Test
    void resetStoresANewHashAndAsksTheUserToChangeIt() throws Exception {
        long id = users.create(admin, form("new_reset", "new_reset@example.test"), "Initial2026");
        test.execute("UPDATE users SET must_change_password = false WHERE user_id = " + id);
        users.resetPassword(admin, id, "Reset2026x");
        String hash = test.db.read(c -> Db.query(c,
                "SELECT password_hash FROM users WHERE user_id = ? AND must_change_password", row -> row.getString(1),
                id).get(0));
        assertTrue(Passwords.matches("Reset2026x", hash));
        assertAudit("PASSWORD_RESET", id);
        field("password", () -> users.resetPassword(admin, id, "1234567"));
    }

    @Test
    void lockResolvesPendingReportsAndUnlockRestores() throws Exception {
        long id = users.create(admin, form("new_lock", "new_lock@example.test"), "Initial2026");
        test.execute("""
                INSERT INTO spam_reports (reporter_id, reported_user_id, reason)
                SELECT user_id, %d, 'Lừa đảo' FROM users WHERE username = 'fx_an'
                """.formatted(id));
        users.setLocked(admin, id, true, "Spam nhiều lần");
        assertEquals(1, test.count("SELECT count(*) FROM users WHERE user_id = ? AND account_status = 'LOCKED'", id));
        assertEquals(1, test.count("""
                SELECT count(*) FROM spam_reports
                WHERE reported_user_id = ? AND status = 'RESOLVED' AND resolved_by_user_id = ?
                """, id, admin.userId()));
        assertEquals(1, test.count("""
                SELECT count(*) FROM admin_audit_log
                WHERE event_type = 'USER_LOCKED' AND target_user_id = ? AND detail = 'Spam nhiều lần'
                """, id));
        users.setLocked(admin, id, false, null);
        assertEquals(1, test.count("SELECT count(*) FROM users WHERE user_id = ? AND account_status = 'ACTIVE'", id));
        assertAudit("USER_UNLOCKED", id);
    }

    @Test
    void softDeleteHidesTheUserButNotTheLastAdminOfAnOpenGroup() throws Exception {
        long id = users.create(admin, form("new_del", "new_del@example.test"), "Initial2026");
        users.softDelete(admin, id);
        assertEquals(1, test.count("SELECT count(*) FROM users WHERE user_id = ? AND deleted_at IS NOT NULL", id));
        assertEquals(0, users.page("new_del", null, UserDao.Sort.CREATED_ASC, 1).total());
        assertAudit("USER_SOFT_DELETED", id);
        refused("Người dùng không còn tồn tại. Tải lại danh sách.", () -> users.softDelete(admin, id));

        long an = test.userId("fx_an");
        DaoException refusal = assertThrows(DaoException.class, () -> users.softDelete(admin, an));
        assertTrue(refusal.getMessage().contains("Nhóm Fx mở"), refusal.getMessage());
        assertEquals(0, test.count("SELECT count(*) FROM users WHERE user_id = ? AND deleted_at IS NOT NULL", an));
    }

    @Test
    void detailTabsListFriendsAndRecentLogins() throws Exception {
        long an = test.userId("fx_an");
        List<GroupMember> friends = users.friendsOf(an);
        assertEquals(1, friends.size());
        assertEquals("fx_binh", friends.get(0).username());
        assertEquals(LocalDate.of(2026, 10, 10), friends.get(0).since());

        List<LoginRow> logins = new LoginHistoryDao(test.db).recentFor(an);
        assertEquals(4, logins.size());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 1), logins.get(0).time(), "newest first, Vietnam time");
    }

    @Test
    void loginLogUsesInclusiveVietnamDates() throws Exception {
        LoginHistoryDao log = new LoginHistoryDao(test.db);
        Page<LoginRow> november = log.page(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), "fx_an", 1);
        assertEquals(3, november.total());
        assertEquals(LocalDateTime.of(2026, 11, 30, 23, 59), november.items().get(0).time());
        assertEquals(LocalDateTime.of(2026, 11, 1, 0, 30), november.items().get(2).time());
        assertEquals(3, log.page(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), "Fx An", 1).total());
        assertEquals(1, log.page(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), "fx_an", 1).total());
    }

    @Test
    void groupsShowOpenMembershipAndClosedStatus() throws Exception {
        GroupDao groups = new GroupDao(test.db);
        Page<GroupRow> page = groups.page("nhóm fx", GroupDao.Sort.CREATED_ASC, 1);
        assertEquals(2, page.total());
        GroupRow open = page.items().get(0);
        GroupRow closed = page.items().get(1);
        assertEquals("Nhóm Fx mở", open.name());
        assertEquals(3, open.members());
        assertEquals(1, open.admins());
        assertEquals(null, open.closed());
        assertEquals(LocalDate.of(2026, 11, 20), closed.closed());
        assertEquals("Nhóm Fx đóng", groups.page("fx", GroupDao.Sort.CREATED_DESC, 1).items().get(0).name());

        List<GroupMember> members = groups.members(open.conversationId());
        assertEquals(3, members.size());
        assertTrue(members.get(0).admin(), "admins first");
        assertEquals("fx_an", members.get(0).username());
    }

    private static UserRow form(String username, String email) {
        return new UserRow(0, username, "Người " + username, email, null, null, null, null, false);
    }

    private static List<String> usernames(Page<UserRow> page) {
        return page.items().stream().map(UserRow::username).toList();
    }

    private static void assertAudit(String eventType, long targetUserId) throws Exception {
        assertEquals(1, test.count("""
                SELECT count(*) FROM admin_audit_log
                WHERE event_type = ? AND target_user_id = ? AND actor_user_id = ? AND outcome = 'SUCCESS'
                """, eventType, targetUserId, admin.userId()));
    }

    private static void refused(String message, Executable call) {
        assertEquals(message, assertThrows(DaoException.class, call).getMessage());
    }

    private static void field(String field, Executable call) {
        DaoException refusal = assertThrows(DaoException.class, call);
        assertEquals(field, refusal.field(), refusal.getMessage());
    }
}
