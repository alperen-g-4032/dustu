package com.dustu.user;

import static org.assertj.core.api.Assertions.assertThat;

import com.dustu.IntegrationTest;
import com.dustu.TestAccounts;
import com.dustu.common.web.LocationDto;
import com.dustu.role.entity.Permission;
import com.dustu.role.entity.RoleName;
import com.dustu.role.repository.RoleRepository;
import com.dustu.user.entity.RefreshToken;
import com.dustu.user.entity.User;
import com.dustu.user.entity.UserLocation;
import com.dustu.user.repository.RefreshTokenRepository;
import com.dustu.user.repository.UserLocationRepository;
import com.dustu.user.repository.UserRepository;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Import(UserEntitiesIT.SaveUserController.class)
class UserEntitiesIT extends IntegrationTest {

    private static final Instant CREATED = Instant.parse("2027-01-15T09:00:00.123456Z");
    private static final Instant UPDATED = CREATED.plusSeconds(60);

    /** Kullanıcıyı denetim yapmadan kaydeder; yarışı kaybeden ikinci isteğin yerine geçer. */
    @TestComponent
    @RestController
    static class SaveUserController {

        private final UserRepository users;

        SaveUserController(UserRepository users) {
            this.users = users;
        }

        @PostMapping("/test/users")
        void save(@RequestParam String email) {
            users.save(new User("Ayşe", email, "x"));
        }
    }

    @Autowired
    private UserRepository users;

    @Autowired
    private UserLocationRepository locations;

    @Autowired
    private RefreshTokenRepository tokens;

    @Autowired
    private RoleRepository roles;

    @Autowired
    private TransactionTemplate transaction;

    private String email;

    @BeforeEach
    void setUp() {
        clock.setTo(CREATED);
        email = UUID.randomUUID() + "@test.com";
    }

    @Test
    @DisplayName("Kayıtta iki zaman da dolar, değişiklikte yalnızca updated_at ilerler")
    void auditsTimes() {
        users.save(new User("Ayşe", email, "x"));
        User saved = users.findByEmail(email).orElseThrow();
        assertThat(saved.getCreatedAt()).isEqualTo(CREATED);
        assertThat(saved.getUpdatedAt()).isEqualTo(CREATED);

        clock.setTo(UPDATED);
        saved.setFullName("Ayşe Nur");
        users.save(saved);

        User changed = users.findByEmail(email).orElseThrow();
        assertThat(changed.getFullName()).isEqualTo("Ayşe Nur");
        assertThat(changed.getCreatedAt()).isEqualTo(CREATED);
        assertThat(changed.getUpdatedAt()).isEqualTo(UPDATED);
    }

    @Test
    @DisplayName("Kullanıcının rolleri ve rollerin yetkileri okunur")
    void readsRolesAndPermissions() {
        User user = new User("Ayşe", email, "x");
        user.getRoles().add(roles.findByName(RoleName.CUSTOMER).orElseThrow());
        users.save(user);

        transaction.executeWithoutResult(status -> assertThat(users.findByEmail(email).orElseThrow().getRoles())
                .singleElement()
                .satisfies(role -> {
                    assertThat(role.getName()).isEqualTo(RoleName.CUSTOMER);
                    assertThat(role.getPermissions()).extracting(Permission::getCode)
                            .contains("FOLLOW_CREATE", "REVIEW_CREATE")
                            .doesNotContain("LISTING_CREATE");
                }));
    }

    @Test
    @DisplayName("G-07: kaydedilen konum aynen geri okunur")
    void readsLocationBack() {
        LocationDto istanbul = new LocationDto(41.0123456, 28.9765432);
        User user = users.save(new User("Ayşe", email, "x"));

        Long id = locations.save(new UserLocation(user, "Ev", istanbul.toPoint())).getId();

        UserLocation saved = locations.findById(id).orElseThrow();
        assertThat(LocationDto.from(saved.getLocation())).isEqualTo(istanbul);
        assertThat(saved.getRadiusM()).isEqualTo(5000);
        assertThat(saved.isDefaultLocation()).isFalse();
    }

    @Test
    @DisplayName("G-05: yenileme anahtarı özetiyle bulunur ve iptal edilir")
    void findsAndRevokesRefreshToken() {
        String hash = UUID.randomUUID().toString();
        User user = users.save(new User("Ayşe", email, "x"));
        tokens.save(new RefreshToken(user, hash, UPDATED));

        RefreshToken token = tokens.findByTokenHash(hash).orElseThrow();
        assertThat(token.getExpiresAt()).isEqualTo(UPDATED);
        assertThat(token.isRevoked()).isFalse();
        token.revoke();
        tokens.save(token);

        assertThat(tokens.findByTokenHash(hash).orElseThrow().isRevoked()).isTrue();
    }

    @Test
    @DisplayName("G-04: veritabanının reddettiği aynı e-posta 409 EMAIL_ALREADY_EXISTS döner")
    void duplicateEmailReturnsConflict() {
        TestAccounts.Account account = accounts.create();
        as(account).post().uri("/test/users?email=" + email).exchange().expectStatus().isOk();

        as(account).post().uri("/test/users?email=" + email).exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.code").isEqualTo("EMAIL_ALREADY_EXISTS")
                .jsonPath("$.detail").isEqualTo("Bu e-posta adresi zaten kayıtlı.");
    }
}
