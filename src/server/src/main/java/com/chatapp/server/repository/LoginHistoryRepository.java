package com.chatapp.server.repository;

import com.chatapp.server.model.UserAccount;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class LoginHistoryRepository {
    private final JdbcTemplate jdbc;

    public LoginHistoryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void record(UserAccount account, String remoteAddress) {
        jdbc.update("""
                INSERT INTO login_history (user_id, username_snapshot, full_name_snapshot, remote_ip)
                VALUES (?, ?, ?, CAST(? AS inet))
                """, account.userId(), account.username(), account.fullName(), remoteAddress);
    }
}
