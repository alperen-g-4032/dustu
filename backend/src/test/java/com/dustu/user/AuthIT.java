package com.dustu.user;

import static org.assertj.core.api.Assertions.assertThat;

import com.dustu.IntegrationTest;
import com.dustu.user.dto.TokenResponse;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

class AuthIT extends IntegrationTest {

    private static final String PASSWORD = "sifre1234";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final String email = UUID.randomUUID() + "@test.com";

    @ParameterizedTest
    @DisplayName("G-04: müşteri CUSTOMER, satıcı SELLER ve CUSTOMER rolü alır")
    @CsvSource({"CUSTOMER, CUSTOMER", "SELLER, CUSTOMER SELLER"})
    void registersWithRoles(String accountType, String roles) {
        TokenResponse token = register(email, PASSWORD, accountType).expectStatus().isCreated()
                .expectBody(TokenResponse.class).returnResult().getResponseBody();

        assertThat(token.expiresIn()).isEqualTo(900);
        assertThat(rolesOf(email)).containsExactly(roles.split(" "));
        assertSignedIn(token);
    }

    @Test
    @DisplayName("G-04: e-posta küçük harfe çevrilir ve boşlukları silinir, kayıtlı e-posta 409 döner")
    void normalizesEmail() {
        String typed = "  " + email.toUpperCase(Locale.ROOT) + " ";
        register(typed, PASSWORD, "CUSTOMER").expectStatus().isCreated();

        expectError(register(email, PASSWORD, "CUSTOMER"), 409, "EMAIL_ALREADY_EXISTS");
        expectError(register(typed, PASSWORD, "CUSTOMER"), 409, "EMAIL_ALREADY_EXISTS");
        login(typed, PASSWORD).expectStatus().isOk();
    }

    @Test
    @DisplayName("G-04: hatalı kayıt alanları birlikte döner, ADMIN seçilemez")
    void rejectsInvalidRegistration() {
        post("/register", """
                {"fullName": " ", "email": "ayse", "password": "1234567", "accountType": "ADMIN"}""")
                .expectStatus().isBadRequest().expectBody().json("""
                {"code": "VALIDATION_ERROR", "errors": [
                  {"field": "accountType", "message": "Geçersiz değer."},
                  {"field": "email", "message": "Geçerli bir e-posta adresi gir."},
                  {"field": "fullName", "message": "Bu alan zorunlu."},
                  {"field": "password", "message": "Şifre 8-72 karakter olmalı."}]}""");
        post("/register", "{}").expectStatus().isBadRequest().expectBody()
                .jsonPath("$.errors.length()").isEqualTo(4)
                .jsonPath("$.errors[?(@.message != 'Bu alan zorunlu.')]").isEmpty();
    }

    @ParameterizedTest(name = "{0} x {1}: {2}")
    @DisplayName("K-26: şifre 8-72 karakterdir ve 72 baytı geçmez")
    @CsvSource({"a, 7, false", "a, 8, true", "a, 72, true", "a, 73, false", "ş, 8, true", "ş, 36, true", "ş, 37, false"})
    void checksPasswordLength(String letter, int count, boolean accepted) {
        int status = register(email, letter.repeat(count), "CUSTOMER")
                .expectBody().returnResult().getStatus().value();

        assertThat(status).isEqualTo(accepted ? 201 : 400);
    }

    @Test
    @DisplayName("K-26: yalnızca BCrypt özeti saklanır, şifrenin boşlukları silinmez")
    void storesOnlyHash() {
        register(email, "  " + PASSWORD, "CUSTOMER").expectStatus().isCreated();

        assertThat(jdbcTemplate.queryForObject("SELECT password_hash FROM users WHERE email = ?", String.class, email))
                .matches("\\$2a\\$10\\$.{53}");
        expectError(login(email, PASSWORD), 401, "INVALID_CREDENTIALS");
        login(email, "  " + PASSWORD).expectStatus().isOk();
    }

    @Test
    @DisplayName("G-05: yanlış şifre ile kayıtlı olmayan e-posta aynı yanıtı alır")
    void loginErrorDoesNotRevealEmail() {
        open();

        byte[] wrongPassword = login(email, "yanlis1234").expectStatus().isUnauthorized()
                .expectBody().returnResult().getResponseBody();
        byte[] unknownEmail = login("yok-" + email, PASSWORD).expectStatus().isUnauthorized()
                .expectBody().returnResult().getResponseBody();

        assertThat(wrongPassword).isEqualTo(unknownEmail).asString().contains("INVALID_CREDENTIALS");
    }

    @Test
    @DisplayName("G-05: 5 hatalı denemeden sonra doğru şifre de 429 alır, 15 dakika sonra açılır")
    void limitsAttempts() {
        open();
        for (int i = 0; i < 5; i++) {
            expectError(login(email, "yanlis1234"), 401, "INVALID_CREDENTIALS");
        }

        expectError(login(email.toUpperCase(Locale.ROOT), PASSWORD), 429, "TOO_MANY_ATTEMPTS");
        clock.advance(Duration.ofMinutes(15));
        login(email, PASSWORD).expectStatus().isOk();
    }

    @Test
    @DisplayName("K-27: engelli hesap doğru şifreyle 403, yanlış şifreyle 401 alır ve anahtarını yenileyemez")
    void blockedAccountCannotSignIn() {
        TokenResponse token = open();
        accounts.block(userId());

        expectError(login(email, PASSWORD), 403, "ACCOUNT_BLOCKED");
        expectError(login(email, "yanlis1234"), 401, "INVALID_CREDENTIALS");
        expectError(refresh(token), 403, "ACCOUNT_BLOCKED");
    }

    @Test
    @DisplayName("G-05: yenilemede yeni çift verilir, veritabanında yalnızca özet durur")
    void refreshRotatesTokens() {
        TokenResponse first = open();
        TokenResponse second = refreshed(first);

        assertThat(second.refreshToken()).isNotEqualTo(first.refreshToken()).hasSize(43);
        assertSignedIn(second);
        assertThat(jdbcTemplate.queryForList(
                "SELECT token_hash FROM refresh_tokens WHERE user_id = ?", String.class, userId()))
                .hasSize(2).allMatch(hash -> hash.matches("[0-9a-f]{64}"));
    }

    @Test
    @DisplayName("G-05: eski yenileme anahtarı yeniden kullanılırsa bütün oturumlar kapanır")
    void reuseClosesAllSessions() {
        TokenResponse first = open();
        TokenResponse second = refreshed(first);
        TokenResponse otherDevice = loggedIn();

        expectError(refresh(first), 401, "INVALID_REFRESH_TOKEN");

        expectError(refresh(second), 401, "INVALID_REFRESH_TOKEN");
        expectError(refresh(otherDevice), 401, "INVALID_REFRESH_TOKEN");
        refreshed(loggedIn());
    }

    @Test
    @DisplayName("Yenileme anahtarı 30 gün geçerlidir, süresi dolması diğer oturumları kapatmaz")
    void refreshTokenExpires() {
        TokenResponse old = open();
        clock.advance(Duration.ofDays(30).minusMinutes(1));
        TokenResponse recent = loggedIn();
        clock.advance(Duration.ofMinutes(1));

        expectError(refresh(old), 401, "INVALID_REFRESH_TOKEN");
        refreshed(recent);
        expectError(post("/refresh", "{\"refreshToken\": \"yok\"}"), 401, "INVALID_REFRESH_TOKEN");
    }

    @Test
    @DisplayName("Aynı anahtarla aynı anda gelen iki yenilemeden yalnızca biri başarılı olur")
    void concurrentRefresh() throws Exception {
        TokenResponse token = open();
        Callable<Integer> refresh = () -> refresh(token).expectBody().returnResult().getStatus().value();

        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            List<Integer> statuses = pool.invokeAll(List.of(refresh, refresh)).stream().map(Future::resultNow).toList();
            assertThat(statuses).containsExactlyInAnyOrder(200, 401);
        }
    }

    @Test
    @DisplayName("G-05: çıkış anahtarı iptal eder, diğer cihazı etkilemez, tanınmayan anahtarda da 204 döner")
    void logout() {
        TokenResponse phone = open();
        TokenResponse web = loggedIn();

        for (int i = 0; i < 2; i++) {
            post("/logout", "{\"refreshToken\": \"%s\", \"deviceToken\": \"x\"}".formatted(phone.refreshToken()))
                    .expectStatus().isNoContent();
        }
        post("/logout", "{\"refreshToken\": \"yok\"}").expectStatus().isNoContent();

        refreshed(web);
        expectError(refresh(phone), 401, "INVALID_REFRESH_TOKEN");
    }

    private ResponseSpec post(String path, String json) {
        return client.post().uri("/api/v1/auth" + path).contentType(MediaType.APPLICATION_JSON).body(json).exchange();
    }

    private ResponseSpec register(String email, String password, String accountType) {
        return post("/register", """
                {"fullName": "Ayşe Yılmaz", "email": "%s", "password": "%s", "accountType": "%s"}"""
                .formatted(email, password, accountType));
    }

    private ResponseSpec login(String email, String password) {
        return post("/login", "{\"email\": \"%s\", \"password\": \"%s\"}".formatted(email, password));
    }

    private ResponseSpec refresh(TokenResponse token) {
        return post("/refresh", "{\"refreshToken\": \"%s\"}".formatted(token.refreshToken()));
    }

    private TokenResponse open() {
        return register(email, PASSWORD, "CUSTOMER").expectStatus().isCreated()
                .expectBody(TokenResponse.class).returnResult().getResponseBody();
    }

    private TokenResponse loggedIn() {
        return login(email, PASSWORD).expectStatus().isOk()
                .expectBody(TokenResponse.class).returnResult().getResponseBody();
    }

    private TokenResponse refreshed(TokenResponse token) {
        return refresh(token).expectStatus().isOk()
                .expectBody(TokenResponse.class).returnResult().getResponseBody();
    }

    /** Anahtar geçerliyse olmayan adres 404, geçersizse 401 döner. */
    private void assertSignedIn(TokenResponse token) {
        client.get().uri("/olmayan-adres").header("Authorization", "Bearer " + token.accessToken())
                .exchange().expectStatus().isNotFound();
    }

    private long userId() {
        return jdbcTemplate.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, email);
    }

    private List<String> rolesOf(String email) {
        return jdbcTemplate.queryForList("""
                SELECT r.name FROM roles r JOIN user_roles ur ON ur.role_id = r.id
                JOIN users u ON u.id = ur.user_id WHERE u.email = ? ORDER BY r.name""", String.class, email);
    }

    private static void expectError(ResponseSpec response, int status, String code) {
        response.expectStatus().isEqualTo(status).expectBody().jsonPath("$.code").isEqualTo(code);
    }
}
