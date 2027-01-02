package com.dustu.user.service;

import com.dustu.common.error.ApiException;
import com.dustu.common.error.ErrorCode;
import com.dustu.common.security.AccessTokens;
import com.dustu.user.dto.TokenResponse;
import com.dustu.user.entity.RefreshToken;
import com.dustu.user.entity.User;
import com.dustu.user.entity.UserStatus;
import com.dustu.user.repository.RefreshTokenRepository;
import com.dustu.user.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Oturum anahtarlarını verir, yeniler ve iptal eder (docs/04-auth.md, bölüm 2). */
@Service
public class SessionService {

    static final Duration REFRESH_LIFETIME = Duration.ofDays(30);

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final AccessTokens accessTokens;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public SessionService(UserRepository users, RefreshTokenRepository refreshTokens, AccessTokens accessTokens,
            Clock clock) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.accessTokens = accessTokens;
        this.clock = clock;
    }

    @Transactional
    public TokenResponse open(User user) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String refreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        refreshTokens.save(new RefreshToken(user, hash(refreshToken), clock.instant().plus(REFRESH_LIFETIME)));
        return new TokenResponse(
                accessTokens.issue(user.getId()), refreshToken, AccessTokens.LIFETIME.toSeconds());
    }

    /** Hata dönse de, çalınmış sayılan anahtarların iptali kaydedilir; bu yüzden işlem geri alınmaz. */
    @Transactional(noRollbackFor = ApiException.class)
    public TokenResponse refresh(String refreshToken) {
        RefreshToken token = findAndLockOwner(refreshToken)
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_REFRESH_TOKEN));
        User user = token.getUser();
        if (token.isRevoked()) {
            refreshTokens.revokeAll(user.getId());
            throw new ApiException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        if (!clock.instant().isBefore(token.getExpiresAt())) {
            throw new ApiException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        if (user.getStatus() == UserStatus.BLOCKED) {
            throw new ApiException(ErrorCode.ACCOUNT_BLOCKED);
        }
        token.revoke();
        return open(user);
    }

    @Transactional
    public void close(String refreshToken) {
        findAndLockOwner(refreshToken).ifPresent(RefreshToken::revoke);
    }

    /** Aynı anda gelen isteklerden ikincisi, ilkinin sonucunu görsün diye önce kullanıcı kilitlenir. */
    private Optional<RefreshToken> findAndLockOwner(String refreshToken) {
        String hash = hash(refreshToken);
        return refreshTokens.findUserId(hash)
                .flatMap(users::findByIdForUpdate)
                .flatMap(user -> refreshTokens.findByTokenHash(hash));
    }

    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
