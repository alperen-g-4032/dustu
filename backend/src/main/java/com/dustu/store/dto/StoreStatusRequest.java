package com.dustu.store.dto;

import com.dustu.store.entity.StoreStatus;
import jakarta.validation.constraints.NotNull;

public record StoreStatusRequest(@NotNull StoreStatus status) {
}
