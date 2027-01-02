package com.dustu.user;

import static org.assertj.core.api.Assertions.assertThat;

import com.dustu.IntegrationTest;
import com.dustu.TestAccounts.Account;
import com.dustu.user.dto.TokenResponse;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

class ProfileIT extends IntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final String email = UUID.randomUUID() + "@test.com";

    @Test
    @DisplayName("G-06: profil yalnızca dokümandaki alanları döner, roller ve yetkiler alfabetiktir")
    void returnsProfile() {
        Account account = accounts.create("SELLER", "CUSTOMER");
        List<String> permissions = jdbcTemplate.queryForList("""
                SELECT DISTINCT p.code COLLATE "C" FROM permissions p
                JOIN role_permissions rp ON rp.permission_id = p.id
                JOIN roles r ON r.id = rp.role_id WHERE r.name IN ('CUSTOMER', 'SELLER') ORDER BY 1""", String.class);

        as(account).get().uri("/api/v1/users/me").exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.length()").isEqualTo(5)
                .jsonPath("$.id").isEqualTo(account.id())
                .jsonPath("$.fullName").isEqualTo("Ayşe Yılmaz")
                .jsonPath("$.email").isEqualTo(account.email())
                .jsonPath("$.roles").isEqualTo(List.of("CUSTOMER", "SELLER"))
                .jsonPath("$.permissions").isEqualTo(permissions);
    }

    @Test
    @DisplayName("G-06: ad değişir, gönderilmezse değişmez, boş olamaz")
    void updatesName() {
        RestTestClient me = as(accounts.create("CUSTOMER"));

        expectName(patch(me, "{\"fullName\": \" Ali Kaya \"}"), "Ali Kaya");
        expectName(patch(me, "{}"), "Ali Kaya");
        for (String invalid : List.of("null", "\"  \"", "\"" + "a".repeat(101) + "\"")) {
            patch(me, "{\"fullName\": " + invalid + "}").expectStatus().isBadRequest().expectBody()
                    .jsonPath("$.code").isEqualTo("VALIDATION_ERROR")
                    .jsonPath("$.errors[0].field").isEqualTo("fullName");
        }
        expectName(me.get().uri("/api/v1/users/me").exchange(), "Ali Kaya");
    }

    @Test
    @DisplayName("G-06: şifre değişince diğer oturumlar kapanır, yalnızca yeni anahtar çalışır")
    void changesPassword() {
        TokenResponse phone = token(auth("register", """
                {"fullName": "Ayşe", "email": "%s", "password": "eski1234", "accountType": "CUSTOMER"}"""
                .formatted(email)).expectStatus().isCreated());
        TokenResponse web = token(login("eski1234").expectStatus().isOk());

        TokenResponse changed = token(changePassword(phone, "eski1234", " yeni1234").expectStatus().isOk());

        login("eski1234").expectStatus().isUnauthorized();
        login("yeni1234").expectStatus().isUnauthorized();
        login(" yeni1234").expectStatus().isOk();
        refresh(changed).expectStatus().isOk();
        // Eski anahtar "çalınmış" sayıldığı için bütün oturumları kapatır, bu yüzden en son denenir.
        refresh(phone).expectStatus().isUnauthorized();
        refresh(web).expectStatus().isUnauthorized();
    }

    @Test
    @DisplayName("G-06: şifre değişmezse hiçbir oturum kapanmaz")
    void rejectsPasswordChange() {
        TokenResponse token = token(auth("register", """
                {"fullName": "Ayşe", "email": "%s", "password": "eski1234", "accountType": "CUSTOMER"}"""
                .formatted(email)).expectStatus().isCreated());

        changePassword(token, "yanlis1234", "yeni1234").expectStatus().isBadRequest().expectBody()
                .jsonPath("$.code").isEqualTo("CURRENT_PASSWORD_WRONG");
        changePassword(token, "", "kisa").expectStatus().isBadRequest().expectBody().json("""
                {"code": "VALIDATION_ERROR", "errors": [
                  {"field": "currentPassword", "message": "Bu alan zorunlu."},
                  {"field": "newPassword", "message": "Şifre 8-72 karakter olmalı."}]}""");

        login("eski1234").expectStatus().isOk();
        refresh(token).expectStatus().isOk();
    }

    @Test
    @DisplayName("G-13: müşteri satıcı olur, elindeki anahtar yeni yetkileri kullanır, ikinci istek reddedilir")
    void becomesSeller() {
        RestTestClient me = as(accounts.create("CUSTOMER"));

        me.post().uri("/api/v1/users/me/seller-role").exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.roles").isEqualTo(List.of("CUSTOMER", "SELLER"))
                .jsonPath("$.permissions[?(@ == 'STORE_CREATE')]").isNotEmpty();

        me.get().uri("/api/v1/users/me").exchange().expectBody()
                .jsonPath("$.permissions[?(@ == 'STORE_CREATE')]").isNotEmpty();
        me.post().uri("/api/v1/users/me/seller-role").exchange().expectStatus().isEqualTo(409)
                .expectBody().jsonPath("$.code").isEqualTo("ALREADY_SELLER");
    }

    @Test
    @DisplayName("Yalnızca yönetici olan kullanıcı satıcı olunca müşteri rolünü de alır")
    void sellerIsAlsoCustomer() {
        as(accounts.create("ADMIN")).post().uri("/api/v1/users/me/seller-role").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.roles").isEqualTo(List.of("ADMIN", "CUSTOMER", "SELLER"));
    }

    private static ResponseSpec patch(RestTestClient client, String json) {
        return client.patch().uri("/api/v1/users/me").contentType(MediaType.APPLICATION_JSON).body(json).exchange();
    }

    private static void expectName(ResponseSpec response, String name) {
        response.expectStatus().isOk().expectBody().jsonPath("$.fullName").isEqualTo(name);
    }

    private ResponseSpec auth(String path, String json) {
        return client.method(HttpMethod.POST).uri("/api/v1/auth/" + path)
                .contentType(MediaType.APPLICATION_JSON).body(json).exchange();
    }

    private ResponseSpec login(String password) {
        return auth("login", "{\"email\": \"%s\", \"password\": \"%s\"}".formatted(email, password));
    }

    private ResponseSpec refresh(TokenResponse token) {
        return auth("refresh", "{\"refreshToken\": \"%s\"}".formatted(token.refreshToken()));
    }

    private ResponseSpec changePassword(TokenResponse token, String current, String next) {
        return client.put().uri("/api/v1/users/me/password")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token.accessToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"currentPassword\": \"%s\", \"newPassword\": \"%s\"}".formatted(current, next)).exchange();
    }

    private static TokenResponse token(ResponseSpec response) {
        return response.expectBody(TokenResponse.class).returnResult().getResponseBody();
    }
}
