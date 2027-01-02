package com.dustu.store.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RejectionRequest(@NotNull @Size(max = 500) String reason) {
}
