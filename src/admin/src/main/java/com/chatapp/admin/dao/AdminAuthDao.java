package com.chatapp.admin.dao;

import com.chatapp.admin.db.Db;
import com.chatapp.admin.model.AdminUser;
import com.chatapp.common.security.Passwords;

import java.sql.SQLException;
import java.util.List;

/** S10: AdminApp checks the account in the database itself (D1, D7). Writes LOGIN_SUCCESS, never login_history. */
public final class AdminAuthDao {

    private final Db db;

    public AdminAuthDao(Db db) {
        this.db = db;
    }

    private record Account(AdminUser user, String passwordHash, String role, String status) {
    }

    /** The password is checked before the role and lock, so a wrong password never reveals either. */
    public AdminUser login(String username, String password) throws SQLException {
        return db.inTransaction(c -> {
            List<Account> found = Db.query(c, """
                    SELECT user_id, username, full_name, password_hash, system_role, account_status
                    FROM users
                    WHERE lower(username COLLATE "C") = lower(? COLLATE "C") AND deleted_at IS NULL
                    """, row -> new Account(
                    new AdminUser(row.getLong("user_id"), row.getString("username"), row.getString("full_name")),
                    row.getString("password_hash"), row.getString("system_role"), row.getString("account_status")),
                    username.strip());
            if (found.isEmpty() || !Passwords.matches(password, found.get(0).passwordHash())) {
                throw new DaoException("Tên đăng nhập hoặc mật khẩu không đúng.");
            }
            Account account = found.get(0);
            if (!"ADMIN".equals(account.role())) {
                throw new DaoException("Tài khoản không có quyền quản trị.");
            }
            if ("LOCKED".equals(account.status())) {
                throw new DaoException("Tài khoản đã bị khóa.");
            }
            AuditDao.append(c, account.user(), "LOGIN_SUCCESS", null, null);
            return account.user();
        });
    }
}
