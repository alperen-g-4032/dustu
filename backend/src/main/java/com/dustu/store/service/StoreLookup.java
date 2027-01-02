package com.dustu.store.service;

import com.dustu.store.entity.StoreStatus;
import com.dustu.store.repository.StoreRepository;
import org.springframework.stereotype.Service;

/** Diğer modüllerin mağazalar hakkında sorduğu sorular. */
@Service
public class StoreLookup {

    private final StoreRepository stores;

    StoreLookup(StoreRepository stores) {
        this.stores = stores;
    }

    public boolean hasApprovedStore(long ownerId) {
        return stores.existsByOwnerIdAndStatus(ownerId, StoreStatus.APPROVED);
    }
}
