package com.dustu.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dustu.common.error.ApiException;
import com.dustu.common.error.ErrorCode;
import com.dustu.common.web.LocationDto;
import com.dustu.common.web.Patch;
import com.dustu.user.dto.UserLocationPatch;
import com.dustu.user.entity.User;
import com.dustu.user.entity.UserLocation;
import com.dustu.user.repository.UserLocationRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class UserLocationServiceTest {

    private final UserLocationRepository locations = mock(UserLocationRepository.class);
    private final UserLocationService service = new UserLocationService(locations, mock(UserLock.class));
    private final UserLocation home = location(10, true);
    private final UserLocation work = location(11, false);

    private static UserLocation location(long id, boolean isDefault) {
        UserLocation location = new UserLocation(
                new User("Ayşe", "a@test.com", "ozet"), "Ev", new LocationDto(41.0, 29.0).toPoint());
        ReflectionTestUtils.setField(location, "id", id);
        location.setDefaultLocation(isDefault);
        return location;
    }

    private static UserLocationPatch onlyDefault(boolean isDefault) {
        return new UserLocationPatch(Patch.absent(), Patch.absent(), Patch.absent(), Patch.of(isDefault));
    }

    @BeforeEach
    void setUp() {
        when(locations.findByIdAndUserId(10, 1)).thenReturn(Optional.of(home));
        when(locations.findByIdAndUserId(11, 1)).thenReturn(Optional.of(work));
        when(locations.findByUserIdAndDefaultLocationTrue(1)).thenReturn(Optional.of(home));
    }

    @Test
    @DisplayName("G-07: yeni varsayılan seçilirken önce eskisi kaldırılıp yazılır")
    void removesOldDefaultFirst() {
        doAnswer(call -> {
            assertThat(home.isDefaultLocation()).isFalse();
            assertThat(work.isDefaultLocation()).isFalse();
            return null;
        }).when(locations).flush();

        assertThat(service.update(1, 11, onlyDefault(true)).isDefault()).isTrue();

        verify(locations).flush();
        assertThat(home.isDefaultLocation()).isFalse();
    }

    @Test
    @DisplayName("G-07: varsayılan işareti kaldırılamaz")
    void defaultCannotBeUnset() {
        assertThatThrownBy(() -> service.update(1, 10, onlyDefault(false)))
                .isInstanceOfSatisfying(ApiException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.VALIDATION_ERROR));

        assertThat(home.isDefaultLocation()).isTrue();
        assertThat(service.update(1, 11, onlyDefault(false)).isDefault()).isFalse();
    }

    @Test
    @DisplayName("G-07: varsayılan silinince kalanların en eskisi varsayılan olur")
    void oldestBecomesDefault() {
        when(locations.findFirstByUserIdOrderById(1)).thenReturn(Optional.of(work));

        service.delete(1, 10);

        verify(locations).delete(home);
        assertThat(work.isDefaultLocation()).isTrue();
    }
}
