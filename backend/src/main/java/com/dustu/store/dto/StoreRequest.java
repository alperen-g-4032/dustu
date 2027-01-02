package com.dustu.store.dto;

import com.dustu.common.web.LocationDto;
import com.dustu.store.entity.WorkingHours;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StoreRequest(
        @NotNull @Size(max = 120) String name,
        @Size(max = 2000) String description,
        @NotNull @Phone String phone,
        @NotNull @Size(max = 500) String address,
        @NotNull @Valid LocationDto location,
        @ClosesAfterOpening WorkingHours workingHours,
        @NotNull @TaxNumber String taxNumber) {
}
