package com.dustu.user.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.stereotype.Component;

/**
 * Bir e-posta için 15 dakikada en fazla 5 hatalı giriş denemesine izin verir. Deneme, şifre
 * denetlenmeden önce sayılır; böylece aynı anda gönderilen istekler sınırı aşamaz.
 */
@Component
class LoginAttempts {

    static final int LIMIT = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);
    private static final int CLEANUP_SIZE = 10_000;

    private record Attempts(int count, Instant first) {
    }

    private final Clock clock;
    private final ConcurrentMap<String, Attempts> attempts = new ConcurrentHashMap<>();

    LoginAttempts(Clock clock) {
        this.clock = clock;
    }

    /** Denemeyi sayar. Sınır dolmuşsa {@code false} döner. */
    boolean tryStart(String email) {
        Instant now = clock.instant();
        if (attempts.size() > CLEANUP_SIZE) {
            attempts.values().removeIf(old -> expired(old, now));
        }
        Attempts updated = attempts.compute(email, (key, old) ->
                old == null || expired(old, now)
                        ? new Attempts(1, now)
                        : new Attempts(Math.min(old.count() + 1, LIMIT + 1), old.first()));
        return updated.count() <= LIMIT;
    }

    void reset(String email) {
        attempts.remove(email);
    }

    private static boolean expired(Attempts attempts, Instant now) {
        return !now.isBefore(attempts.first().plus(WINDOW));
    }
}
