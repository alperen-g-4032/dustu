package com.dustu.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dustu.TestClock;
import com.dustu.common.error.ApiException;
import com.dustu.common.error.ErrorCode;
import com.dustu.role.service.RoleService;
import com.dustu.user.dto.LoginRequest;
import com.dustu.user.dto.TokenResponse;
import com.dustu.user.entity.User;
import com.dustu.user.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final SessionService sessions = mock(SessionService.class);
    private final PasswordEncoder passwords = mock(PasswordEncoder.class);
    private final User user = new User("Ayşe", "a@test.com", "ozet");
    private AuthService auth;

    @BeforeEach
    void setUp() {
        when(passwords.encode(any())).thenReturn("bilinmeyen-ozet");
        auth = new AuthService(users, mock(RoleService.class), sessions, new LoginAttempts(new TestClock()), passwords);
    }

    private void expectLoginError(ErrorCode code) {
        assertThatThrownBy(() -> auth.login(new LoginRequest("a@test.com", "sifre1234")))
                .isInstanceOfSatisfying(ApiException.class, ex -> assertThat(ex.code()).isEqualTo(code));
    }

    @Test
    @DisplayName("G-05: kayıtlı olmayan e-postada da şifre özeti denenir")
    void hashesForUnknownEmail() {
        when(users.findByEmail("a@test.com")).thenReturn(Optional.empty());

        expectLoginError(ErrorCode.INVALID_CREDENTIALS);

        verify(passwords).matches("sifre1234", "bilinmeyen-ozet");
    }

    @Test
    @DisplayName("Kayıtlı olmayan e-postanın özeti tutsa bile giriş yapılmaz")
    void unknownEmailNeverSignsIn() {
        when(users.findByEmail("a@test.com")).thenReturn(Optional.empty());
        when(passwords.matches("sifre1234", "bilinmeyen-ozet")).thenReturn(true);

        expectLoginError(ErrorCode.INVALID_CREDENTIALS);
    }

    @Test
    @DisplayName("Sınır dolunca şifre hiç denenmez")
    void limitStopsBeforeHashing() {
        when(users.findByEmail("a@test.com")).thenReturn(Optional.of(user));
        for (int i = 0; i < 5; i++) {
            expectLoginError(ErrorCode.INVALID_CREDENTIALS);
        }
        when(passwords.matches("sifre1234", "ozet")).thenReturn(true);

        expectLoginError(ErrorCode.TOO_MANY_ATTEMPTS);
        verify(sessions, never()).open(any());
    }

    @Test
    @DisplayName("Doğru şifreyle oturum açılır")
    void opensSession() {
        TokenResponse token = new TokenResponse("a", "r", 900);
        when(users.findByEmail("a@test.com")).thenReturn(Optional.of(user));
        when(passwords.matches("sifre1234", "ozet")).thenReturn(true);
        when(sessions.open(user)).thenReturn(token);

        assertThat(auth.login(new LoginRequest("A@Test.com", "sifre1234"))).isEqualTo(token);
    }
}
