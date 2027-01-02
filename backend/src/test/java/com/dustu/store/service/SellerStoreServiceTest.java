package com.dustu.store.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dustu.common.error.ApiException;
import com.dustu.common.error.ErrorCode;
import com.dustu.common.web.LocationDto;
import com.dustu.store.entity.ApplicationStatus;
import com.dustu.store.entity.Store;
import com.dustu.store.entity.StoreStatus;
import com.dustu.store.repository.StoreApplicationRepository;
import com.dustu.store.repository.StoreRepository;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.util.ReflectionTestUtils;

class SellerStoreServiceTest {

    private final StoreRepository stores = mock(StoreRepository.class);
    private final StoreApplicationRepository applications = mock(StoreApplicationRepository.class);
    private final SellerStoreService service = new SellerStoreService(stores, applications);

    @ParameterizedTest(name = "{0}, bekleyen {1}: {2}")
    @DisplayName("G-15: yeniden başvuruda önce mağaza durumuna, sonra bekleyen başvuruya bakılır")
    @CsvSource({
            "APPROVED, false, INVALID_STORE_STATUS", "SUSPENDED, true, INVALID_STORE_STATUS",
            "CLOSED, false, INVALID_STORE_STATUS", "PENDING, true, APPLICATION_ALREADY_PENDING"})
    void checksBeforeReapplying(StoreStatus status, boolean pending, ErrorCode error) {
        Store store = new Store(1, "Market", "02160000000", "Kadıköy", new LocationDto(41.0, 29.0).toPoint());
        ReflectionTestUtils.setField(store, "status", status);
        when(stores.findOwnForUpdate(10, 1)).thenReturn(Optional.of(store));
        when(applications.existsByStoreIdAndStatus(10, ApplicationStatus.PENDING)).thenReturn(pending);

        assertThatThrownBy(() -> service.reapply(1, 10, "1234567890"))
                .isInstanceOfSatisfying(ApiException.class, ex -> assertThat(ex.code()).isEqualTo(error));

        verify(applications, never()).save(any());
    }
}
