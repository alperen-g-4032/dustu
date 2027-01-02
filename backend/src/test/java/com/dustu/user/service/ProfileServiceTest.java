package com.dustu.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dustu.common.error.ApiException;
import com.dustu.common.error.ErrorCode;
import com.dustu.role.service.RoleService;
import com.dustu.user.dto.PasswordChangeRequest;
import com.dustu.user.dto.TokenResponse;
import com.dustu.user.entity.User;
import com.dustu.user.repository.RefreshTokenRepository;
import com.dustu.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.security.crypto.password.PasswordEncoder;

class ProfileServiceTest {

    private final UserLock userLock = mock(UserLock.class);
    private final SessionService sessions = mock(SessionService.class);
    private final RefreshTokenRepository refreshTokens = mock(RefreshTokenRepository.class);
    private final PasswordEncoder passwords = mock(PasswordEncoder.class);
    private final ProfileService profiles = new ProfileService(
            mock(UserRepository.class), userLock, mock(RoleService.class), sessions, refreshTokens, passwords);

    private final User user = new User("Ayşe", "a@test.com", "eski-ozet");
    private final PasswordChangeRequest request = new PasswordChangeRequest("eski1234", "yeni1234");

    @Test
    @DisplayName("G-06: şifre değişince önce eski oturumlar kapanır, sonra yenisi açılır")
    void closesOldSessionsBeforeOpeningNew() {
        TokenResponse token = new TokenResponse("a", "r", 900);
        when(userLock.lock(1)).thenReturn(user);
        when(passwords.matches("eski1234", "eski-ozet")).thenReturn(true);
        when(passwords.encode("yeni1234")).thenReturn("yeni-ozet");
        when(sessions.open(user)).thenReturn(token);

        assertThat(profiles.changePassword(1, request)).isEqualTo(token);

        assertThat(user.getPasswordHash()).isEqualTo("yeni-ozet");
        InOrder order = inOrder(refreshTokens, sessions);
        order.verify(refreshTokens).revokeAll(1);
        order.verify(sessions).open(user);
    }

    @Test
    @DisplayName("Mevcut şifre yanlışsa hiçbir şey değişmez")
    void wrongPasswordChangesNothing() {
        when(userLock.lock(1)).thenReturn(user);

        assertThatThrownBy(() -> profiles.changePassword(1, request))
                .isInstanceOfSatisfying(ApiException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.CURRENT_PASSWORD_WRONG));

        assertThat(user.getPasswordHash()).isEqualTo("eski-ozet");
        verify(refreshTokens, never()).revokeAll(anyLong());
        verify(sessions, never()).open(any());
    }
}
