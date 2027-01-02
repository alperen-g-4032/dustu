package com.dustu.store.dto;

import com.dustu.common.web.LocationDto;
import com.dustu.store.entity.Store;
import com.dustu.store.entity.StoreStatus;
import com.dustu.store.entity.WorkingHours;
import java.math.BigDecimal;
import java.time.Instant;

public record AdminStoreResponse(
        long id, String name, String description, String phone, String address, LocationDto location, String logoUrl,
        WorkingHours workingHours, BigDecimal averageRating, long reviewCount, StoreStatus status, long ownerId,
        String ownerName, Instant createdAt) {

    /** Puan ve yorum sayısı yorum modülüyle (18. prompt) gelir, o zamana kadar yorum yoktur. */
    public static AdminStoreResponse from(Store store, String ownerName) {
        return new AdminStoreResponse(store.getId(), store.getName(), store.getDescription(), store.getPhone(),
                store.getAddress(), LocationDto.from(store.getLocation()), store.getLogoUrl(),
                store.getWorkingHours(), null, 0, store.getStatus(), store.getOwnerId(), ownerName,
                store.getCreatedAt());
    }
}
