package com.dustu.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.dustu.IntegrationTest;
import com.dustu.TestAccounts.Account;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@Import(SecurityIT.SecuredController.class)
class SecurityIT extends IntegrationTest {

    /** Yetki isteyen ve herkese açık birer örnek adres. */
    @TestComponent
    @RestController
    static class SecuredController {

        record Body(@NotNull String name) {
        }

        @Bean
        @Order(0)
        SecurityFilterChain testAddresses(HttpSecurity http, ApiSecurity api) {
            return api.apply(http)
                    .securityMatcher("/test/follow", "/test/public", "/test/store")
                    .authorizeHttpRequests(requests -> requests
                            .requestMatchers("/test/public").permitAll()
                            .requestMatchers("/test/store").hasAuthority("STORE_CREATE")
                            .anyRequest().hasAuthority("FOLLOW_CREATE"))
                    .build();
        }

        @PostMapping("/test/follow")
        long follow(@AuthenticationPrincipal CurrentUser user, @Valid @RequestBody Body body) {
            return user.id();
        }

        @PostMapping("/test/store")
        void store() {
        }

        @GetMapping("/test/public")
        String open(@AuthenticationPrincipal CurrentUser user) {
            return user == null ? "ziyaretçi" : "kullanıcı";
        }
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping mappings;

    @Test
    @DisplayName("K-25: yetkisi olan girer, olmayan 403, anahtarsız 401 alır")
    void checksPermission() {
        Account customer = accounts.create("CUSTOMER");
        follow(as(customer), "{\"name\": \"a\"}").expectStatus().isOk()
                .expectBody(Long.class).isEqualTo(customer.id());

        expectError(follow(as(accounts.create("ADMIN")), "{\"name\": \"a\"}"), 403, "FORBIDDEN");
        expectError(follow(client, "{\"name\": \"a\"}"), 401, "UNAUTHORIZED");
    }

    @Test
    @DisplayName("Yetki, gönderilen alanlardan önce denetlenir")
    void checksPermissionBeforeFields() {
        expectError(follow(as(accounts.create("ADMIN")), "{}"), 403, "FORBIDDEN");
        expectError(follow(as(accounts.create("CUSTOMER")), "{}"), 400, "VALIDATION_ERROR");
    }

    @Test
    @DisplayName("K-25: yetkisi alınan kullanıcının elindeki anahtar sonraki istekte 403 alır")
    void revokedPermissionAppliesImmediately() {
        Account customer = accounts.create("CUSTOMER");
        follow(as(customer), "{\"name\": \"a\"}").expectStatus().isOk();

        jdbcTemplate.update("DELETE FROM user_roles WHERE user_id = ?", customer.id());

        expectError(follow(as(customer), "{\"name\": \"a\"}"), 403, "FORBIDDEN");
    }

    @Test
    @DisplayName("G-13: satıcı olan müşteri elindeki anahtarla satıcı yetkisi isteyen adrese girer")
    void newRoleAppliesImmediately() {
        RestTestClient customer = as(accounts.create("CUSTOMER"));
        expectError(customer.post().uri("/test/store").exchange(), 403, "FORBIDDEN");

        customer.post().uri("/api/v1/users/me/seller-role").exchange().expectStatus().isOk();

        customer.post().uri("/test/store").exchange().expectStatus().isOk();
    }

    @Test
    @DisplayName("K-27: engelli hesabın anahtarı herkese açık adreste de 403 alır")
    void blockedAccountIsRejected() {
        Account customer = accounts.create("CUSTOMER");
        accounts.block(customer.id());

        expectError(follow(as(customer), "{\"name\": \"a\"}"), 403, "ACCOUNT_BLOCKED");
        expectError(open(customer.bearer()), 403, "ACCOUNT_BLOCKED");
    }

    @Test
    @DisplayName("Geçersiz anahtar herkese açık adreste de 401 alır")
    void invalidTokenIsRejected() {
        client.get().uri("/test/public").exchange().expectStatus().isOk()
                .expectBody(String.class).isEqualTo("ziyaretçi");
        Account customer = accounts.create("CUSTOMER");
        open(customer.bearer()).expectStatus().isOk().expectBody(String.class).isEqualTo("kullanıcı");

        expectError(open("Bearer bozuk"), 401, "UNAUTHORIZED");
        expectError(open("Basic YTpi"), 401, "UNAUTHORIZED");
        clock.advance(Duration.ofMinutes(16));
        expectError(open(customer.bearer()), 401, "UNAUTHORIZED");
    }

    @Test
    @DisplayName("Silinmiş hesabın anahtarı geçersizdir")
    void deletedAccountIsRejected() {
        Account customer = accounts.create("CUSTOMER");
        accounts.delete(customer.id());

        expectError(open(customer.bearer()), 401, "UNAUTHORIZED");
    }

    @Test
    @DisplayName("K-25: bütün adresler dokümandadır, yalnızca 'Herkes' yazanlar anahtarsız açılır")
    void onlyDocumentedAddressesArePublic() throws IOException {
        Map<String, String> documented = documentedAddresses();
        Set<String> addresses = applicationAddresses();

        assertThat(addresses).isNotEmpty();
        assertThat(documented.keySet()).as("dokümanda olmayan adres").containsAll(addresses);
        for (String address : addresses) {
            String[] parts = address.split(" ");
            int status = client.method(HttpMethod.valueOf(parts[0])).uri(parts[1].replaceAll("\\{\\w+}", "1"))
                    .exchange().expectBody().returnResult().getStatus().value();
            if (documented.get(address).equals("Herkes")) {
                assertThat(status).as(address).isNotIn(401, 403);
            } else {
                assertThat(status).as(address).isEqualTo(401);
            }
        }
    }

    @Test
    @DisplayName("CORS yalnızca web arayüzünün adresine izin verir")
    void corsAllowsOnlyWeb() {
        preflight("http://web.test").expectStatus().isOk()
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://web.test");
        preflight("http://baska.test").expectStatus().isForbidden()
                .expectHeader().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN);
    }

    /** docs/05-api.md tablolarındaki adresler ve "Kim" sütunu. */
    private static Map<String, String> documentedAddresses() throws IOException {
        Map<String, String> addresses = new HashMap<>();
        for (String line : Files.readAllLines(Path.of("../docs/05-api.md"))) {
            String[] cells = line.split("\\|", -1);
            if (cells.length > 4 && cells[1].strip().matches("GET|POST|PUT|PATCH|DELETE")) {
                addresses.put(cells[1].strip() + " /api/v1" + cells[2].strip().replace("`", ""),
                        cells[3].strip().replace("`", ""));
            }
        }
        return addresses;
    }

    private Set<String> applicationAddresses() {
        return mappings.getHandlerMethods().keySet().stream()
                .flatMap(info -> info.getPatternValues().stream()
                        .filter(path -> !path.startsWith("/test/") && !path.equals("/error"))
                        .flatMap(path -> info.getMethodsCondition().getMethods().stream()
                                .map(method -> method + " " + path)))
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private ResponseSpec preflight(String origin) {
        return client.options().uri("/api/v1/auth/login")
                .header(HttpHeaders.ORIGIN, origin)
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization,content-type")
                .exchange();
    }

    private static ResponseSpec follow(RestTestClient client, String json) {
        return client.post().uri("/test/follow").contentType(MediaType.APPLICATION_JSON).body(json).exchange();
    }

    private ResponseSpec open(String authorization) {
        return client.get().uri("/test/public").header(HttpHeaders.AUTHORIZATION, authorization).exchange();
    }

    private static void expectError(ResponseSpec response, int status, String code) {
        response.expectStatus().isEqualTo(status)
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody().jsonPath("$.code").isEqualTo(code);
    }
}
