package com.chatapp.server.repository;

import com.chatapp.common.protocol.dto.AuthDto;
import com.chatapp.server.model.UserAccount;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;

@Repository
public class UserRepository {
    private static final RowMapper<UserAccount> ACCOUNT = (row, index) -> {
        OffsetDateTime deletedAt = row.getObject("deleted_at", OffsetDateTime.class);
        return new UserAccount(row.getLong("user_id"), row.getString("username"),
                row.getString("email"), row.getString("password_hash"), row.getString("full_name"),
                row.getString("address"), row.getObject("birth_date", LocalDate.class), row.getString("gender"),
                row.getString("system_role"), row.getString("account_status"), row.getBoolean("must_change_password"),
                row.getObject("created_at", OffsetDateTime.class).toInstant(),
                deletedAt == null ? null : deletedAt.toInstant());
    };

    private final JdbcTemplate jdbc;

    public UserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<UserAccount> insert(AuthDto.RegisterRequest request, String passwordHash) {
        return jdbc.query("""
                INSERT INTO users (username, full_name, email, password_hash, address, birth_date, gender,
                                   registration_source)
                VALUES (?, ?, ?, ?, ?, ?, ?, 'SELF_REGISTERED')
                ON CONFLICT DO NOTHING
                RETURNING *
                """, ACCOUNT, request.username(), request.fullName(), request.email(), passwordHash,
                request.address(), request.birthDate(), request.gender()).stream().findFirst();
    }

    public UserAccount updateProfile(long userId, AuthDto.ProfilePatch patch) {
        return jdbc.queryForObject("""
                UPDATE users
                SET full_name = COALESCE(?, full_name),
                    email = COALESCE(?, email),
                    address = CASE WHEN ? THEN ? ELSE address END,
                    birth_date = CASE WHEN ? THEN ?::date ELSE birth_date END,
                    gender = CASE WHEN ? THEN ? ELSE gender END
                WHERE user_id = ?
                RETURNING *
                """, ACCOUNT, patch.fullName(), patch.email(),
                patch.fields().contains("address"), patch.address(),
                patch.fields().contains("birthDate"), patch.birthDate(),
                patch.fields().contains("gender"), patch.gender(), userId);
    }

    public void changePassword(long userId, String hash) {
        jdbc.update("UPDATE users SET password_hash = ?, must_change_password = false WHERE user_id = ?", hash, userId);
    }

    public void resetPassword(long userId, String hash) {
        jdbc.update("UPDATE users SET password_hash = ?, must_change_password = true WHERE user_id = ?", hash, userId);
    }

    public String conflictingField(String username, String email) {
        return jdbc.queryForObject("""
                SELECT CASE
                    WHEN EXISTS (SELECT 1 FROM users WHERE lower(username COLLATE "C") = lower(? COLLATE "C"))
                        THEN 'username'
                    WHEN EXISTS (SELECT 1 FROM users WHERE lower(email) = lower(?))
                        THEN 'email'
                END
                """, String.class, username, email);
    }

    public Optional<UserAccount> findByUsername(String username) {
        return jdbc.query("""
                SELECT * FROM users
                WHERE lower(username COLLATE "C") = lower(? COLLATE "C")
                """, ACCOUNT, username).stream().findFirst();
    }

    public Optional<UserAccount> findByEmail(String email) {
        return jdbc.query("SELECT * FROM users WHERE lower(email) = lower(?)", ACCOUNT, email).stream().findFirst();
    }

    public Optional<UserAccount> lockById(long userId) {
        return jdbc.query("""
                SELECT * FROM users WHERE user_id = ? FOR UPDATE
                """, ACCOUNT, userId).stream().findFirst();
    }

    public Optional<UserAccount> findById(long userId) {
        return jdbc.query("SELECT * FROM users WHERE user_id = ?", ACCOUNT, userId).stream().findFirst();
    }

    public boolean isActiveUser(long userId) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM users WHERE user_id = ? AND account_status = 'ACTIVE'
                        AND deleted_at IS NULL AND system_role = 'USER'
                )
                """, Boolean.class, userId));
    }
}
