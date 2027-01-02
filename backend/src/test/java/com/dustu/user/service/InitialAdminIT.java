package com.dustu.user.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.dustu.IntegrationTest;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.AopTestUtils;
import org.springframework.transaction.annotation.Transactional;

/** Her test, başka testlerin yöneticileri yokmuş gibi çalışır ve geri alınır. */
@Transactional
class InitialAdminIT extends IntegrationTest {

    @Autowired
    private InitialAdmin initialAdmin;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwords;

    private final String email = "admin-" + UUID.randomUUID() + "@test.com";

    @BeforeEach
    void removeAdmins() {
        jdbcTemplate.update("DELETE FROM user_roles WHERE role_id = (SELECT id FROM roles WHERE name = 'ADMIN')");
    }

    private void start(String email, String password) {
        ((InitialAdmin) AopTestUtils.getTargetObject(initialAdmin))
                .createIfMissing(new AdminProperties(email, password));
    }

    private List<String> admins() {
        return jdbcTemplate.queryForList("""
                SELECT u.email FROM users u JOIN user_roles ur ON ur.user_id = u.id
                JOIN roles r ON r.id = ur.role_id WHERE r.name = 'ADMIN'""", String.class);
    }

    @Test
    @DisplayName("Etkin yönetici yoksa oluşur, ikinci açılışta yenisi oluşmaz")
    void createsOnce() {
        start(email.toUpperCase(java.util.Locale.ROOT), "yonetici1234");
        start("ikinci-" + email, "yonetici1234");

        assertThat(admins()).containsExactly(email);
        assertThat(jdbcTemplate.queryForObject("SELECT full_name FROM users WHERE email = ?", String.class, email))
                .isEqualTo("Yönetici");
        assertThat(passwords.matches("yonetici1234", jdbcTemplate.queryForObject(
                "SELECT password_hash FROM users WHERE email = ?", String.class, email))).isTrue();
    }

    @Test
    @DisplayName("E-posta başka hesaptaysa o hesaba yetki verilmez")
    void doesNotPromoteExistingAccount() {
        start(accounts.create("CUSTOMER").email(), "yonetici1234");

        assertThat(admins()).isEmpty();
    }

    @Test
    @DisplayName("Ayar eksik ya da kurallara uymuyorsa yönetici oluşmaz")
    void needsValidSettings() {
        start("", "yonetici1234");
        start(email, "kisa");

        assertThat(admins()).isEmpty();
    }
}
