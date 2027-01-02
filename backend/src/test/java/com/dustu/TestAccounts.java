package com.dustu;

import com.dustu.common.security.AccessTokens;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.JdbcTemplate;

/** Testlerde giriş yapmış kullanıcı oluşturur. */
@TestComponent
public class TestAccounts {

    public record Account(long id, String email, String token) {

        public String bearer() {
            return "Bearer " + token;
        }
    }

    private final JdbcTemplate jdbcTemplate;
    private final AccessTokens tokens;

    TestAccounts(JdbcTemplate jdbcTemplate, AccessTokens tokens) {
        this.jdbcTemplate = jdbcTemplate;
        this.tokens = tokens;
    }

    /** Şifresi girişte kullanılamaz; girişi deneyen test hesabını kayıt adresiyle açar. */
    public Account create(String... roles) {
        String email = UUID.randomUUID() + "@test.com";
        long id = jdbcTemplate.queryForObject("""
                INSERT INTO users (full_name, email, password_hash, status)
                VALUES ('Ayşe Yılmaz', ?, 'x', 'ACTIVE') RETURNING id""", Long.class, email);
        for (String role : roles) {
            jdbcTemplate.update(
                    "INSERT INTO user_roles (user_id, role_id) SELECT ?, id FROM roles WHERE name = ?", id, role);
        }
        return new Account(id, email, tokens.issue(id));
    }

    public void block(long userId) {
        jdbcTemplate.update("UPDATE users SET status = 'BLOCKED' WHERE id = ?", userId);
    }

    public void delete(long userId) {
        jdbcTemplate.update("""
                UPDATE users SET status = 'DELETED', deleted_at = now(),
                    full_name = NULL, email = NULL, password_hash = NULL
                WHERE id = ?""", userId);
    }
}
