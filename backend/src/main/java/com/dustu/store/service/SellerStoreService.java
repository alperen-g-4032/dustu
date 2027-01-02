package com.dustu.store.service;

import com.dustu.common.error.ApiException;
import com.dustu.common.error.ErrorCode;
import com.dustu.common.web.PageParameters;
import com.dustu.common.web.PageResponse;
import com.dustu.store.dto.SellerStoreResponse;
import com.dustu.store.dto.StorePatch;
import com.dustu.store.dto.StoreRequest;
import com.dustu.store.entity.ApplicationStatus;
import com.dustu.store.entity.Store;
import com.dustu.store.entity.StoreApplication;
import com.dustu.store.entity.StoreStatus;
import com.dustu.store.repository.StoreApplicationRepository;
import com.dustu.store.repository.StoreRepository;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Satıcının kendi mağazaları ve başvuruları (G-15, G-16). Başkasının mağazası yokmuş gibi davranır. */
@Service
public class SellerStoreService {

    private final StoreRepository stores;
    private final StoreApplicationRepository applications;

    SellerStoreService(StoreRepository stores, StoreApplicationRepository applications) {
        this.stores = stores;
        this.applications = applications;
    }

    @Transactional
    public SellerStoreResponse create(long ownerId, StoreRequest request) {
        Store store = new Store(
                ownerId, request.name(), request.phone(), request.address(), request.location().toPoint());
        store.setDescription(request.description());
        store.setWorkingHours(request.workingHours());
        stores.save(store);
        return SellerStoreResponse.from(store, applications.save(new StoreApplication(store, request.taxNumber())));
    }

    @Transactional(readOnly = true)
    public PageResponse<SellerStoreResponse> list(long ownerId, PageParameters parameters) {
        Page<Store> page = stores.findByOwnerId(ownerId, parameters.toPageable(Sort.by("id")));
        Map<Long, StoreApplication> last = applications.findLast(page.map(Store::getId).getContent()).stream()
                .collect(Collectors.toMap(application -> application.getStore().getId(), Function.identity()));
        return PageResponse.of(page.map(store -> SellerStoreResponse.from(store, last.get(store.getId()))));
    }

    @Transactional(readOnly = true)
    public SellerStoreResponse get(long ownerId, long id) {
        return response(stores.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND)));
    }

    @Transactional
    public SellerStoreResponse update(long ownerId, long id, StorePatch patch) {
        Store store = lock(ownerId, id);
        patch.name().ifPresent(store::setName);
        patch.description().ifPresent(store::setDescription);
        patch.phone().ifPresent(store::setPhone);
        patch.address().ifPresent(store::setAddress);
        patch.location().ifPresent(location -> store.setLocation(location.toPoint()));
        patch.workingHours().ifPresent(store::setWorkingHours);
        return response(store);
    }

    /** Başvurularını veritabanı birlikte siler. */
    @Transactional
    public void delete(long ownerId, long id) {
        stores.delete(lock(ownerId, id));
    }

    @Transactional
    public SellerStoreResponse reapply(long ownerId, long id, String taxNumber) {
        Store store = lock(ownerId, id);
        if (store.getStatus() != StoreStatus.PENDING) {
            throw new ApiException(ErrorCode.INVALID_STORE_STATUS);
        }
        if (applications.existsByStoreIdAndStatus(id, ApplicationStatus.PENDING)) {
            throw new ApiException(ErrorCode.APPLICATION_ALREADY_PENDING);
        }
        return SellerStoreResponse.from(store, applications.save(new StoreApplication(store, taxNumber)));
    }

    private Store lock(long ownerId, long id) {
        return stores.findOwnForUpdate(id, ownerId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }

    private SellerStoreResponse response(Store store) {
        return SellerStoreResponse.from(store, applications.findLast(List.of(store.getId())).getFirst());
    }
}
