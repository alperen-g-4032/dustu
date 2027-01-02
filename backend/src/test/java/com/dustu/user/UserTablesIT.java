package com.dustu.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.dustu.IntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.postgresql.util.PSQLException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

class UserTablesIT extends IntegrationTest {

    private static final String POINT = "'SRID=4326;POINT(28.97 41.01)'";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String email;
    private long userId;

    @BeforeEach
    void createUser() {
        email = UUID.randomUUID() + "@test.com";
        userId = jdbcTemplate.queryForObject("""
                INSERT INTO users (full_name, email, password_hash, status)
                VALUES ('Ayşe', ?, 'x', 'ACTIVE') RETURNING id""", Long.class, email);
    }

    @Test
    @DisplayName("Aynı e-posta ikinci kez kaydedilemez")
    void emailIsUnique() {
        expectRejected("ux_user_email",
                "INSERT INTO users (full_name, email, password_hash, status) VALUES ('A', ?, 'x', 'ACTIVE')", email);
    }

    @ParameterizedTest(name = "{0}: {1}, {2}, {3}, {4}, {5}")
    @DisplayName("K-02: hatalı kullanıcı satırı reddedilir")
    @CsvSource(nullValues = "-", value = {
            "ck_user_email_lower, A, BUYUK@test.com, x, ACTIVE, -",
            "ck_user_deleted, -, a1@test.com, x, ACTIVE, -",
            "ck_user_deleted, A, -, x, ACTIVE, -",
            "ck_user_deleted, A, a2@test.com, -, BLOCKED, -",
            "ck_user_deleted, A, a3@test.com, x, ACTIVE, 2027-01-01T00:00:00Z",
            "ck_user_deleted, -, -, -, DELETED, -",
            "ck_user_deleted, A, -, -, DELETED, 2027-01-01T00:00:00Z",
            "ck_user_deleted, -, a4@test.com, -, DELETED, 2027-01-01T00:00:00Z",
            "ck_user_deleted, -, -, x, DELETED, 2027-01-01T00:00:00Z"})
    void invalidUserIsRejected(
            String constraint, String name, String mail, String hash, String status, String deletedAt) {
        expectRejected(constraint, """
                INSERT INTO users (full_name, email, password_hash, status, deleted_at)
                VALUES (?, ?, ?, ?, ?::timestamptz)""", name, mail, hash, status, deletedAt);
    }

    @Test
    @DisplayName("Bilinmeyen kullanıcı durumu reddedilir")
    void unknownStatusIsRejected() {
        expectRejected("ck_user_status", "UPDATE users SET status = 'PASSIVE' WHERE id = ?", userId);
    }

    @Test
    @DisplayName("K-02: birden fazla silinmiş hesap yan yana durabilir")
    void deletedUsersDoNotConflict() {
        for (int i = 0; i < 2; i++) {
            assertThatCode(() -> jdbcTemplate.update(
                    "INSERT INTO users (status, deleted_at) VALUES ('DELETED', now())")).doesNotThrowAnyException();
        }
    }

    @Test
    @DisplayName("G-07: konumda mesafe 5000, varsayılan işareti false başlar")
    void locationDefaults() {
        assertThat(jdbcTemplate.queryForMap("INSERT INTO user_locations (user_id, title, location) VALUES (?, 'Ev', "
                + POINT + ") RETURNING radius_m, is_default", userId))
                .containsEntry("radius_m", 5000)
                .containsEntry("is_default", false);
    }

    @Test
    @DisplayName("G-07: kullanıcının yalnızca bir varsayılan konumu olur")
    void singleDefaultLocation() {
        String insert = "INSERT INTO user_locations (user_id, title, location, is_default) VALUES (?, 'Ev', "
                + POINT + ", ?)";
        jdbcTemplate.update(insert, userId, true);
        jdbcTemplate.update(insert, userId, false);
        jdbcTemplate.update(insert, userId, false);

        expectRejected("ux_user_location_default", insert, userId, true);
    }

    @ParameterizedTest
    @DisplayName("Arama mesafesinin sınır değerleri kabul edilir")
    @ValueSource(ints = {500, 50000})
    void acceptsRadiusLimits(int radius) {
        assertThatCode(() -> insertRadius(radius)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @DisplayName("Sınırın dışındaki arama mesafesi reddedilir")
    @ValueSource(ints = {499, 50001})
    void rejectsRadiusOutsideLimits(int radius) {
        expectRejected("ck_user_location_radius", RADIUS_INSERT, userId, radius);
    }

    @Test
    @DisplayName("Yenileme anahtarı iptal edilmemiş başlar, aynı özet ikinci kez eklenemez")
    void refreshTokenHashIsUnique() {
        String insert = "INSERT INTO refresh_tokens (user_id, token_hash, expires_at) VALUES (?, ?, now())";
        String hash = UUID.randomUUID().toString();

        assertThat(jdbcTemplate.queryForObject(insert + " RETURNING revoked", Boolean.class, userId, hash)).isFalse();
        expectRejected("ux_refresh_token_hash", insert, userId, hash);
    }

    @Test
    @DisplayName("Aynı rol, yetki ve eşlemeler ikinci kez eklenemez")
    void rolesAndPermissionsAreUnique() {
        String giveRole = "INSERT INTO user_roles (user_id, role_id) SELECT ?, id FROM roles WHERE name = 'CUSTOMER'";
        jdbcTemplate.update(giveRole, userId);

        expectRejected("ux_user_role", giveRole, userId);
        expectRejected("ux_role_name", "INSERT INTO roles (name) VALUES ('ADMIN')");
        expectRejected("ux_permission_code", "INSERT INTO permissions (code) VALUES ('ROLE_READ')");
        expectRejected("ux_role_permission", """
                INSERT INTO role_permissions (role_id, permission_id)
                SELECT role_id, permission_id FROM role_permissions LIMIT 1""");
    }

    private static final String RADIUS_INSERT =
            "INSERT INTO user_locations (user_id, title, location, radius_m) VALUES (?, 'Ev', " + POINT + ", ?)";

    private void insertRadius(int radius) {
        jdbcTemplate.update(RADIUS_INSERT, userId, radius);
    }

    private void expectRejected(String constraint, String sql, Object... args) {
        DataAccessException error =
                catchThrowableOfType(DataAccessException.class, () -> jdbcTemplate.update(sql, args));

        assertThat(error).as("reddedilmedi").isNotNull();
        assertThat(((PSQLException) error.getMostSpecificCause()).getServerErrorMessage().getConstraint())
                .isEqualTo(constraint);
    }
}
