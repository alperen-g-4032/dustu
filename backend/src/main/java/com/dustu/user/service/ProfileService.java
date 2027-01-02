package com.dustu.user.service;

import com.dustu.common.error.ApiException;
import com.dustu.common.error.ErrorCode;
import com.dustu.role.entity.Role;
import com.dustu.role.entity.RoleName;
import com.dustu.role.service.RoleService;
import com.dustu.user.dto.PasswordChangeRequest;
import com.dustu.user.dto.ProfilePatch;
import com.dustu.user.dto.ProfileResponse;
import com.dustu.user.dto.TokenResponse;
import com.dustu.user.entity.User;
import com.dustu.user.repository.RefreshTokenRepository;
import com.dustu.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Kullanıcının kendi adı, şifresi ve satıcı rolü (G-06, G-13). */
@Service
public class ProfileService {

    private final UserRepository users;
    private final UserLock userLock;
    private final RoleService roles;
    private final SessionService sessions;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwords;

    ProfileService(UserRepository users, UserLock userLock, RoleService roles, SessionService sessions,
            RefreshTokenRepository refreshTokens, PasswordEncoder passwords) {
        this.users = users;
        this.userLock = userLock;
        this.roles = roles;
        this.sessions = sessions;
        this.refreshTokens = refreshTokens;
        this.passwords = passwords;
    }

    @Transactional(readOnly = true)
    public ProfileResponse get(long userId) {
        return profile(users.findById(userId).orElseThrow(() -> new ApiException(ErrorCode.UNAUTHORIZED)));
    }

    @Transactional
    public ProfileResponse update(long userId, ProfilePatch patch) {
        User user = userLock.lock(userId);
        patch.fullName().ifPresent(user::setFullName);
        return profile(user);
    }

    /** Bütün oturumları kapatır, isteği gönderen cihaz dönen yeni anahtarlarla devam eder. */
    @Transactional
    public TokenResponse changePassword(long userId, PasswordChangeRequest request) {
        User user = userLock.lock(userId);
        if (!passwords.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(ErrorCode.CURRENT_PASSWORD_WRONG);
        }
        user.setPasswordHash(passwords.encode(request.newPassword()));
        refreshTokens.revokeAll(userId);
        return sessions.open(user);
    }

    @Transactional
    public ProfileResponse becomeSeller(long userId) {
        User user = userLock.lock(userId);
        if (!user.getRoles().add(roles.get(RoleName.SELLER))) {
            throw new ApiException(ErrorCode.ALREADY_SELLER);
        }
        user.getRoles().add(roles.get(RoleName.CUSTOMER));
        return profile(user);
    }

    private ProfileResponse profile(User user) {
        return new ProfileResponse(user.getId(), user.getFullName(), user.getEmail(),
                user.getRoles().stream().map(Role::getName).map(RoleName::name).sorted().toList(),
                users.findPermissionCodes(user.getId()).stream().sorted().toList());
    }
}
