package com.dustu.user.service;

import com.dustu.common.error.ApiException;
import com.dustu.common.error.ErrorCode;
import com.dustu.role.entity.RoleName;
import com.dustu.role.service.RoleService;
import com.dustu.user.dto.LoginRequest;
import com.dustu.user.dto.RegisterRequest;
import com.dustu.user.dto.TokenResponse;
import com.dustu.user.entity.User;
import com.dustu.user.entity.UserStatus;
import com.dustu.user.repository.UserRepository;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Kayıt ve giriş (docs/04-auth.md, bölüm 3). */
@Service
public class AuthService {

    private final UserRepository users;
    private final RoleService roles;
    private final SessionService sessions;
    private final LoginAttempts attempts;
    private final PasswordEncoder passwords;
    /** Kayıtlı olmayan e-postada denenir, böylece yanıt süresi e-postanın kayıtlı olmadığını belli etmez. */
    private final String unknownUserHash;

    AuthService(UserRepository users, RoleService roles, SessionService sessions, LoginAttempts attempts,
            PasswordEncoder passwords) {
        this.users = users;
        this.roles = roles;
        this.sessions = sessions;
        this.attempts = attempts;
        this.passwords = passwords;
        this.unknownUserHash = passwords.encode("kayitli-olmayan-kullanici");
    }

    @Transactional
    public TokenResponse register(RegisterRequest request) {
        String email = Emails.normalize(request.email());
        if (users.existsByEmail(email)) {
            throw new ApiException(ErrorCode.EMAIL_ALREADY_EXISTS);
        }
        User user = new User(request.fullName(), email, passwords.encode(request.password()));
        user.getRoles().add(roles.get(RoleName.CUSTOMER));
        if (request.accountType() == RegisterRequest.AccountType.SELLER) {
            user.getRoles().add(roles.get(RoleName.SELLER));
        }
        return sessions.open(users.save(user));
    }

    public TokenResponse login(LoginRequest request) {
        String email = Emails.normalize(request.email());
        if (!attempts.tryStart(email)) {
            throw new ApiException(ErrorCode.TOO_MANY_ATTEMPTS);
        }
        Optional<User> user = users.findByEmail(email);
        String hash = user.map(User::getPasswordHash).orElse(unknownUserHash);
        if (!passwords.matches(request.password(), hash) || user.isEmpty()) {
            throw new ApiException(ErrorCode.INVALID_CREDENTIALS);
        }
        attempts.reset(email);
        if (user.get().getStatus() == UserStatus.BLOCKED) {
            throw new ApiException(ErrorCode.ACCOUNT_BLOCKED);
        }
        return sessions.open(user.get());
    }
}
