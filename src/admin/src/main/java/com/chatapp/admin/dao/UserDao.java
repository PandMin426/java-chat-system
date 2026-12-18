package com.chatapp.admin.dao;

import com.chatapp.admin.db.Db;
import com.chatapp.admin.model.AdminUser;
import com.chatapp.admin.model.GroupMember;
import com.chatapp.admin.model.Page;
import com.chatapp.admin.model.UserRow;
import com.chatapp.common.GenderFields;
import com.chatapp.common.security.Passwords;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** S11: UserApp accounts (system role USER, not soft-deleted). Every write appends its audit row in the same transaction. */
public final class UserDao {

    public enum Sort {
        NAME_ASC("lower(full_name) ASC, user_id ASC"),
        NAME_DESC("lower(full_name) DESC, user_id DESC"),
        CREATED_ASC("created_at ASC, user_id ASC"),
        CREATED_DESC("created_at DESC, user_id DESC");

        private final String orderBy;

        Sort(String orderBy) {
            this.orderBy = orderBy;
        }
    }

    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_]{3,30}");
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
    private static final String COLUMNS = """
            user_id, username, full_name, email, gender, birth_date, address, created_at, account_status
            """;

    private final Db db;

    public UserDao(Db db) {
        this.db = db;
    }

    /**
     * One page of accounts. {@code query} matches username or full name (case-insensitive, accents as typed);
     * {@code locked} null = every status.
     */
    public Page<UserRow> page(String query, Boolean locked, Sort sort, int page) throws SQLException {
        StringBuilder where = new StringBuilder("system_role = 'USER' AND deleted_at IS NULL");
        List<Object> args = new ArrayList<>();
        if (query != null && !query.isBlank()) {
            where.append(" AND (strpos(lower(username), lower(?)) > 0 OR strpos(lower(full_name), lower(?)) > 0)");
            args.add(query.strip());
            args.add(query.strip());
        }
        if (locked != null) {
            where.append(" AND account_status = ?");
            args.add(locked ? "LOCKED" : "ACTIVE");
        }
        return db.read(c -> {
            long total = Db.count(c, "SELECT count(*) FROM users WHERE " + where, args.toArray());
            List<Object> pageArgs = new ArrayList<>(args);
            pageArgs.add(Page.SIZE);
            pageArgs.add((page - 1) * Page.SIZE);
            List<UserRow> rows = Db.query(c, "SELECT " + COLUMNS + " FROM users WHERE " + where
                    + " ORDER BY " + sort.orderBy + " LIMIT ? OFFSET ?", UserDao::user, pageArgs.toArray());
            return new Page<>(rows, page, Page.SIZE, total);
        });
    }

    /** Creates an INTERNAL account that must change its password at first login (plan assumption 3). Returns the new id. */
    public long create(AdminUser actor, UserRow user, String password) throws SQLException {
        validateUsername(user.username());
        validateProfile(user);
        validatePassword(password);
        String hash = Passwords.hash(password);
        return db.inTransaction(c -> {
            long id = uniqueChecked(() -> Db.query(c, """
                    INSERT INTO users (username, email, password_hash, full_name, address, birth_date, gender,
                                       registration_source, must_change_password)
                    VALUES (?, ?, ?, ?, ?, ?, ?, 'INTERNAL', true)
                    RETURNING user_id
                    """, row -> row.getLong(1), user.username().strip(), user.email().strip(), hash,
                    user.fullName().strip(), blankToNull(user.address()), user.birthDate(), user.gender()).get(0));
            AuditDao.append(c, actor, "USER_CREATED", id, null);
            return id;
        });
    }

    /** Changes everything but the username (UC-33). */
    public void update(AdminUser actor, UserRow user) throws SQLException {
        validateProfile(user);
        db.inTransaction(c -> {
            int changed = uniqueChecked(() -> Db.update(c, """
                    UPDATE users SET full_name = ?, email = ?, address = ?, birth_date = ?, gender = ?
                    WHERE user_id = ? AND system_role = 'USER' AND deleted_at IS NULL
                    """, user.fullName().strip(), user.email().strip(), blankToNull(user.address()),
                    user.birthDate(), user.gender(), user.userId()));
            requireFound(changed);
            AuditDao.append(c, actor, "USER_UPDATED", user.userId(), null);
            return null;
        });
    }

    /** UC-36 / D10: the admin types the password; the user is asked to change it at next login (Q7). */
    public void resetPassword(AdminUser actor, long userId, String password) throws SQLException {
        validatePassword(password);
        String hash = Passwords.hash(password);
        db.inTransaction(c -> {
            requireFound(Db.update(c, """
                    UPDATE users SET password_hash = ?, must_change_password = true
                    WHERE user_id = ? AND system_role = 'USER' AND deleted_at IS NULL
                    """, hash, userId));
            AuditDao.append(c, actor, "PASSWORD_RESET", userId, null);
            return null;
        });
    }

    /** T19: ChatServer already mailed a random password (RESET_PASSWORD ACK); only the audit row is written here. */
    public void logEmailReset(AdminUser actor, long userId) throws SQLException {
        db.inTransaction(c -> {
            requireFound(Db.query(c, """
                    SELECT 1 FROM users WHERE user_id = ? AND system_role = 'USER' AND deleted_at IS NULL
                    """, row -> 1, userId).size());
            AuditDao.append(c, actor, "PASSWORD_RESET", userId, "Gửi qua email");
            return null;
        });
    }

    /**
     * UC-35. Locking also resolves the PENDING spam reports about this user (D38), one SPAM_RESOLVED row each. The
     * caller ends the online session with {@code KickClient.kick} after this commits; the server already rechecks the
     * status on every command.
     */
    public void setLocked(AdminUser actor, long userId, boolean locked, String reason) throws SQLException {
        db.inTransaction(c -> {
            lockUser(c, userId);
            Db.update(c, "UPDATE users SET account_status = ? WHERE user_id = ?", locked ? "LOCKED" : "ACTIVE", userId);
            AuditDao.append(c, actor, locked ? "USER_LOCKED" : "USER_UNLOCKED", userId, blankToNull(reason));
            if (locked) {
                List<Long> reports = Db.query(c, """
                        UPDATE spam_reports
                        SET status = 'RESOLVED', resolved_at = GREATEST(CURRENT_TIMESTAMP, reported_at),
                            resolved_by_user_id = ?
                        WHERE reported_user_id = ? AND status = 'PENDING'
                        RETURNING report_id
                        """, row -> row.getLong(1), actor.userId(), userId);
                for (long reportId : reports) {
                    AuditDao.append(c, actor, "SPAM_RESOLVED", userId, reportId, null);
                }
            }
            return null;
        });
    }

    /**
     * UC-34 / D11: sets {@code deleted_at}, keeps every history row. Refused while the user is the last admin of an
     * open group, because transfer / closure (D33) is not built yet. Soft-deleted admins do not count, and the
     * user's open groups are locked first (by id) so two admins of one group deleted at once cannot both pass.
     */
    public void softDelete(AdminUser actor, long userId) throws SQLException {
        db.inTransaction(c -> {
            lockUser(c, userId);
            Db.query(c, """
                    SELECT c.conversation_id
                    FROM membership_periods p JOIN conversations c USING (conversation_id)
                    WHERE p.user_id = ? AND p.left_at IS NULL AND p.group_role = 'ADMIN'
                      AND c.conversation_type = 'GROUP' AND c.closed_at IS NULL
                    ORDER BY c.conversation_id
                    FOR NO KEY UPDATE OF c
                    """, row -> row.getLong(1), userId);
            List<String> groups = Db.query(c, """
                    SELECT c.group_name
                    FROM membership_periods p JOIN conversations c USING (conversation_id)
                    WHERE p.user_id = ? AND p.left_at IS NULL AND p.group_role = 'ADMIN'
                      AND c.conversation_type = 'GROUP' AND c.closed_at IS NULL
                      AND NOT EXISTS (
                          SELECT 1 FROM membership_periods o JOIN users u ON u.user_id = o.user_id
                          WHERE o.conversation_id = p.conversation_id AND o.left_at IS NULL
                            AND o.group_role = 'ADMIN' AND o.user_id <> p.user_id AND u.deleted_at IS NULL)
                    ORDER BY c.group_name
                    """, row -> row.getString(1), userId);
            if (!groups.isEmpty()) {
                throw new DaoException("Chưa xóa được: người này là admin cuối của nhóm “" + groups.get(0)
                        + "”. Cần chuyển quyền admin hoặc đóng nhóm trước.");
            }
            Db.update(c, "UPDATE users SET deleted_at = CURRENT_TIMESTAMP WHERE user_id = ?", userId);
            AuditDao.append(c, actor, "USER_SOFT_DELETED", userId, null);
            return null;
        });
    }

    /** UC-38: current friends with the friendship date; soft-deleted friends are left out. */
    public List<GroupMember> friendsOf(long userId) throws SQLException {
        return db.read(c -> Db.query(c, """
                SELECT u.full_name, u.username, f.created_at
                FROM friendships f
                JOIN users u ON u.user_id = CASE WHEN f.user_low_id = ? THEN f.user_high_id ELSE f.user_low_id END
                WHERE (f.user_low_id = ? OR f.user_high_id = ?) AND u.deleted_at IS NULL
                ORDER BY lower(u.full_name), u.user_id
                """, row -> new GroupMember(row.getString("full_name"), row.getString("username"), false,
                Db.localDate(row, "created_at")), userId, userId, userId));
    }

    private static UserRow user(ResultSet row) throws SQLException {
        return new UserRow(row.getLong("user_id"), row.getString("username"), row.getString("full_name"),
                row.getString("email"), row.getString("gender"), row.getObject("birth_date", LocalDate.class),
                row.getString("address"), Db.localDate(row, "created_at"), "LOCKED".equals(row.getString("account_status")));
    }

    /** Row lock on the target USER account (lock order user → others); missing / deleted / admin → error. */
    private static void lockUser(Connection c, long userId) throws SQLException {
        requireFound(Db.query(c, """
                SELECT user_id FROM users
                WHERE user_id = ? AND system_role = 'USER' AND deleted_at IS NULL
                FOR UPDATE
                """, row -> row.getLong(1), userId).size());
    }

    private static void requireFound(int rows) {
        if (rows == 0) {
            throw new DaoException("Người dùng không còn tồn tại. Tải lại danh sách.");
        }
    }

    @FunctionalInterface
    private interface Write<T> {
        T run() throws SQLException;
    }

    /** Duplicate username / email (case-insensitive, deleted accounts included) → error under that field. */
    private static <T> T uniqueChecked(Write<T> write) throws SQLException {
        try {
            return write.run();
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState()) && e.getMessage() != null) {
                if (e.getMessage().contains("users_username_ci_uidx")) {
                    throw new DaoException("Tên đăng nhập đã tồn tại.", "username");
                }
                if (e.getMessage().contains("users_email_ci_uidx")) {
                    throw new DaoException("Email đã được dùng.", "email");
                }
            }
            throw e;
        }
    }

    private static void validateUsername(String username) {
        if (username == null || !USERNAME.matcher(username.strip()).matches()) {
            throw new DaoException("Tên đăng nhập cần 3–30 ký tự: chữ cái không dấu, số hoặc dấu _.", "username");
        }
    }

    private static void validateProfile(UserRow user) {
        if (user.fullName() == null || user.fullName().isBlank()) {
            throw new DaoException("Nhập họ tên.", "fullName");
        }
        if (user.email() == null || !EMAIL.matcher(user.email().strip()).matches()) {
            throw new DaoException("Email không đúng định dạng.", "email");
        }
        if (user.gender() != null && !GenderFields.VALUES.contains(user.gender())) {
            throw new DaoException("Giới tính không hợp lệ.", "gender");
        }
        // Same rule as REGISTER / UPDATE_PROFILE: not after today in Vietnam time.
        if (user.birthDate() != null && (user.birthDate().getYear() <= 0
                || user.birthDate().isAfter(LocalDate.now(Db.ZONE)))) {
            throw new DaoException("Ngày sinh không hợp lệ.", "birthDate");
        }
    }

    /** Same rule as REGISTER: ≥ 8 characters with a letter and a digit, at most 72 UTF-8 bytes (BCrypt). */
    public static void validatePassword(String password) {
        if (password == null || password.codePointCount(0, password.length()) < 8
                || password.codePoints().noneMatch(Character::isLetter)
                || password.codePoints().noneMatch(Character::isDigit)) {
            throw new DaoException("Mật khẩu cần ít nhất 8 ký tự, có cả chữ và số.", "password");
        }
        if (!Passwords.fitsBcrypt(password)) {
            throw new DaoException("Mật khẩu dài quá 72 byte.", "password");
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
