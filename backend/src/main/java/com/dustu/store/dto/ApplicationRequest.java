package com.dustu.store.dto;

import jakarta.validation.constraints.NotNull;

public record ApplicationRequest(@NotNull @TaxNumber String taxNumber) {
}
