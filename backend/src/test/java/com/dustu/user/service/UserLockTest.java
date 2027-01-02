package com.dustu.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.dustu.common.error.ApiException;
import com.dustu.common.error.ErrorCode;
import com.dustu.user.entity.User;
import com.dustu.user.entity.UserStatus;
import com.dustu.user.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.util.ReflectionTestUtils;

class UserLockTest {

    @ParameterizedTest
    @DisplayName("Kilit beklenirken engellenen ya da silinen hesapta işlem yapılmaz")
    @CsvSource({"ACTIVE,", "BLOCKED, ACCOUNT_BLOCKED", "DELETED, UNAUTHORIZED"})
    void checksStatusAfterLocking(UserStatus status, ErrorCode error) {
        User user = new User("Ayşe", "a@test.com", "ozet");
        ReflectionTestUtils.setField(user, "status", status);
        UserRepository users = mock(UserRepository.class);
        when(users.findByIdForUpdate(1)).thenReturn(Optional.of(user));
        UserLock lock = new UserLock(users);

        if (error == null) {
            assertThat(lock.lock(1)).isSameAs(user);
        } else {
            assertThatThrownBy(() -> lock.lock(1)).isInstanceOfSatisfying(ApiException.class,
                    ex -> assertThat(ex.code()).isEqualTo(error));
        }
    }
}
