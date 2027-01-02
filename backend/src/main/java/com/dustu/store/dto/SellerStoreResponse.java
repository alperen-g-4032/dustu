package com.dustu.store.dto;

import com.dustu.common.web.LocationDto;
import com.dustu.store.entity.Store;
import com.dustu.store.entity.StoreApplication;
import com.dustu.store.entity.StoreStatus;
import com.dustu.store.entity.WorkingHours;
import java.math.BigDecimal;

public record SellerStoreResponse(
        long id, String name, String description, String phone, String address, LocationDto location, String logoUrl,
        WorkingHours workingHours, BigDecimal averageRating, long reviewCount, StoreStatus status,
        ApplicationResponse lastApplication) {

    /** Puan ve yorum sayısı yorum modülüyle (18. prompt) gelir, o zamana kadar yorum yoktur. */
    public static SellerStoreResponse from(Store store, StoreApplication lastApplication) {
        return new SellerStoreResponse(store.getId(), store.getName(), store.getDescription(), store.getPhone(),
                store.getAddress(), LocationDto.from(store.getLocation()), store.getLogoUrl(),
                store.getWorkingHours(), null, 0, store.getStatus(), ApplicationResponse.from(lastApplication));
    }
}
