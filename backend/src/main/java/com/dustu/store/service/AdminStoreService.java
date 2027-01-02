package com.dustu.store.service;

import com.dustu.common.error.ApiException;
import com.dustu.common.error.ErrorCode;
import com.dustu.common.search.TextSearch;
import com.dustu.common.web.PageResponse;
import com.dustu.store.dto.AdminApplicationResponse;
import com.dustu.store.dto.AdminStoreResponse;
import com.dustu.store.dto.ApplicationFilter;
import com.dustu.store.dto.StoreFilter;
import com.dustu.store.entity.ApplicationStatus;
import com.dustu.store.entity.Store;
import com.dustu.store.entity.StoreApplication;
import com.dustu.store.entity.StoreStatus;
import com.dustu.store.event.StoreStatusEvent;
import com.dustu.store.event.StoreStatusEvent.Change;
import com.dustu.store.repository.StoreApplicationRepository;
import com.dustu.store.repository.StoreRepository;
import com.dustu.user.service.UserNames;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Yöneticinin başvuru kararları (G-20) ve mağaza askısı (G-21). */
@Service
public class AdminStoreService {

    private final StoreRepository stores;
    private final StoreApplicationRepository applications;
    private final UserNames userNames;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    AdminStoreService(StoreRepository stores, StoreApplicationRepository applications, UserNames userNames,
            ApplicationEventPublisher events, Clock clock) {
        this.stores = stores;
        this.applications = applications;
        this.userNames = userNames;
        this.events = events;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminApplicationResponse> listApplications(ApplicationFilter filter) {
        Page<StoreApplication> page = applications.search(filter.status(), filter.toPageable(Sort.by("id")));
        Map<Long, String> names = userNames.find(
                page.map(application -> application.getStore().getOwnerId()).toSet());
        return PageResponse.of(page.map(application ->
                AdminApplicationResponse.from(application, names.get(application.getStore().getOwnerId()))));
    }

    @Transactional(readOnly = true)
    public AdminApplicationResponse getApplication(long id) {
        return response(applications.findById(id).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND)));
    }

    @Transactional
    public AdminApplicationResponse approve(long adminId, long id) {
        StoreApplication application = lockPending(id);
        application.approve(adminId, clock.instant());
        application.getStore().setStatus(StoreStatus.APPROVED);
        publish(application.getStore(), Change.APPROVED, null);
        return response(application);
    }

    /** Mağaza onay bekler durumda kalır, satıcı yeniden başvurabilir (K-08). */
    @Transactional
    public AdminApplicationResponse reject(long adminId, long id, String reason) {
        StoreApplication application = lockPending(id);
        application.reject(adminId, clock.instant(), reason);
        publish(application.getStore(), Change.REJECTED, reason);
        return response(application);
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminStoreResponse> listStores(StoreFilter filter) {
        Page<Store> page = stores.search(TextSearch.pattern(filter.q()), filter.status(),
                filter.toPageable(Sort.by("id").descending()));
        Map<Long, String> names = userNames.find(page.map(Store::getOwnerId).toSet());
        return PageResponse.of(page.map(store -> AdminStoreResponse.from(store, names.get(store.getOwnerId()))));
    }

    /** Yalnızca onaylı mağaza askıya alınır, yalnızca askıdaki mağaza açılır. */
    @Transactional
    public AdminStoreResponse changeStatus(long id, StoreStatus status) {
        Store store = stores.findByIdForUpdate(id).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (store.getStatus() == StoreStatus.APPROVED && status == StoreStatus.SUSPENDED) {
            publish(store, Change.SUSPENDED, null);
        } else if (store.getStatus() == StoreStatus.SUSPENDED && status == StoreStatus.APPROVED) {
            publish(store, Change.REACTIVATED, null);
        } else {
            throw new ApiException(ErrorCode.INVALID_STORE_STATUS);
        }
        store.setStatus(status);
        return AdminStoreResponse.from(store, ownerName(store));
    }

    /**
     * Önce mağaza, sonra başvuru kilitlenir. Satıcı işlemleri de mağazadan başlar; sıra aynı olunca
     * iki işlem birbirini sonsuza kadar beklemez.
     */
    private StoreApplication lockPending(long id) {
        StoreApplication application = applications.findStoreId(id)
                .flatMap(stores::findByIdForUpdate)
                .flatMap(store -> applications.findByIdForUpdate(id))
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (application.getStatus() != ApplicationStatus.PENDING) {
            throw new ApiException(ErrorCode.APPLICATION_ALREADY_REVIEWED);
        }
        return application;
    }

    private void publish(Store store, Change change, String reason) {
        events.publishEvent(
                new StoreStatusEvent(store.getId(), store.getOwnerId(), store.getName(), change, reason));
    }

    private AdminApplicationResponse response(StoreApplication application) {
        return AdminApplicationResponse.from(application, ownerName(application.getStore()));
    }

    private String ownerName(Store store) {
        return userNames.find(List.of(store.getOwnerId())).get(store.getOwnerId());
    }
}
