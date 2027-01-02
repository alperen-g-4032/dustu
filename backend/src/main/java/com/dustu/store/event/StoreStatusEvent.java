package com.dustu.store.event;

/** Yöneticinin mağazayla ilgili kararı. {@code reason} yalnızca rette doludur. */
public record StoreStatusEvent(long storeId, long ownerId, String storeName, Change change, String reason) {

    public enum Change {
        APPROVED, REJECTED, SUSPENDED, REACTIVATED
    }
}
