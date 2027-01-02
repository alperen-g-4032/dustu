package com.dustu.store.service;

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
import com.dustu.common.web.LocationDto;
import com.dustu.store.entity.Store;
import com.dustu.store.entity.StoreStatus;
import com.dustu.store.event.StoreStatusEvent;
import com.dustu.store.repository.StoreApplicationRepository;
import com.dustu.store.repository.StoreRepository;
import com.dustu.user.service.UserNames;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

class AdminStoreServiceTest {

    private final StoreRepository stores = mock(StoreRepository.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final AdminStoreService service = new AdminStoreService(
            stores, mock(StoreApplicationRepository.class), mock(UserNames.class), events, new TestClock());

    @ParameterizedTest
    @DisplayName("G-21: mağaza yalnızca onaylı ile askıda arasında değişir")
    @EnumSource(StoreStatus.class)
    void allowsOnlySuspendAndReactivate(StoreStatus from) {
        for (StoreStatus to : StoreStatus.values()) {
            Store store = new Store(1, "Market", "02160000000", "Kadıköy", new LocationDto(41.0, 29.0).toPoint());
            ReflectionTestUtils.setField(store, "id", 10L);
            store.setStatus(from);
            when(stores.findByIdForUpdate(10)).thenReturn(Optional.of(store));

            if (from == StoreStatus.APPROVED && to == StoreStatus.SUSPENDED) {
                assertThat(service.changeStatus(10, to).status()).isEqualTo(to);
                verify(events).publishEvent(
                        new StoreStatusEvent(10, 1, "Market", StoreStatusEvent.Change.SUSPENDED, null));
            } else if (from == StoreStatus.SUSPENDED && to == StoreStatus.APPROVED) {
                assertThat(service.changeStatus(10, to).status()).isEqualTo(to);
                verify(events).publishEvent(
                        new StoreStatusEvent(10, 1, "Market", StoreStatusEvent.Change.REACTIVATED, null));
            } else {
                assertThatThrownBy(() -> service.changeStatus(10, to)).as(from + " - " + to)
                        .isInstanceOfSatisfying(ApiException.class,
                                ex -> assertThat(ex.code()).isEqualTo(ErrorCode.INVALID_STORE_STATUS));
                assertThat(store.getStatus()).isEqualTo(from);
            }
        }
        if (from == StoreStatus.PENDING || from == StoreStatus.CLOSED) {
            verify(events, never()).publishEvent(any(Object.class));
        }
    }
}
