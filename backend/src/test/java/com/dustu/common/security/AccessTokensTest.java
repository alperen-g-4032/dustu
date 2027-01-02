package com.dustu.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.dustu.TestClock;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AccessTokensTest {

    private final TestClock clock = new TestClock();
    private final AccessTokens tokens = tokensWith("birinci-imza-anahtari-32-karakterden-uzun");

    private AccessTokens tokensWith(String secret) {
        return new AccessTokens(new SecurityProperties(secret, List.of()), clock);
    }

    @Test
    @DisplayName("Anahtarın içinde yalnızca sub, iat ve exp vardır")
    void containsOnlyUserAndTimes() {
        String payload = new String(
                Base64.getUrlDecoder().decode(tokens.issue(42).split("\\.")[1]), StandardCharsets.UTF_8);

        assertThat(payload).matches("\\{\"(sub|exp|iat)\":[^,]+,\"(sub|exp|iat)\":[^,]+,\"(sub|exp|iat)\":[^,]+}")
                .contains("\"sub\":\"42\"");
    }

    @Test
    @DisplayName("Anahtar 15 dakika geçerlidir")
    void expiresAfterFifteenMinutes() {
        String token = tokens.issue(42);
        assertThat(tokens.verify(token)).contains(42L);

        clock.advance(Duration.ofMinutes(14));
        assertThat(tokens.verify(token)).contains(42L);

        clock.advance(Duration.ofSeconds(61));
        assertThat(tokens.verify(token)).isEmpty();
    }

    @Test
    @DisplayName("Bozuk, imzasız ya da başka anahtarla imzalanmış JWT reddedilir")
    void rejectsForgedTokens() {
        String token = tokens.issue(42);
        String[] parts = token.split("\\.");
        String unsigned = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"alg\":\"none\"}".getBytes(StandardCharsets.UTF_8)) + "." + parts[1] + ".";
        String otherUser = tokens.issue(43).split("\\.")[1];

        assertThat(tokens.verify(tokensWith("ikinci-imza-anahtari-32-karakterden-uzun").issue(42))).isEmpty();
        assertThat(tokens.verify(parts[0] + "." + otherUser + "." + parts[2])).isEmpty();
        assertThat(tokens.verify(unsigned)).isEmpty();
        assertThat(tokens.verify("bozuk")).isEmpty();
        assertThat(tokens.verify("")).isEmpty();
    }
}
