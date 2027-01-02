package com.dustu.user.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.dustu.TestClock;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LoginAttemptsTest {

    private final TestClock clock = new TestClock();
    private final LoginAttempts attempts = new LoginAttempts(clock);

    @BeforeEach
    void fixClock() {
        clock.setTo(Instant.parse("2027-01-15T09:00:00Z"));
    }

    private void fail(int times) {
        for (int i = 0; i < times; i++) {
            assertThat(attempts.tryStart("a@test.com")).isTrue();
        }
    }

    @Test
    @DisplayName("Altıncı deneme engellenir, diğer e-postalar etkilenmez")
    void blocksSixthAttempt() {
        fail(5);

        assertThat(attempts.tryStart("a@test.com")).isFalse();
        assertThat(attempts.tryStart("b@test.com")).isTrue();
    }

    @Test
    @DisplayName("Süre ilk denemeden başlar, engelliyken denemek süreyi uzatmaz")
    void windowStartsAtFirstAttempt() {
        fail(1);
        clock.advance(Duration.ofMinutes(10));
        fail(4);

        clock.advance(Duration.ofMinutes(5).minusSeconds(1));
        assertThat(attempts.tryStart("a@test.com")).isFalse();

        clock.advance(Duration.ofSeconds(1));
        fail(5);
        assertThat(attempts.tryStart("a@test.com")).isFalse();
    }

    @Test
    @DisplayName("Başarılı giriş sayacı sıfırlar")
    void successResets() {
        fail(4);
        attempts.reset("a@test.com");

        fail(5);
        assertThat(attempts.tryStart("a@test.com")).isFalse();
    }
}
