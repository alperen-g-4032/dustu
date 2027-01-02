package com.dustu.store.dto;

import com.dustu.common.web.LocationDto;
import com.dustu.common.web.Patch;
import com.dustu.store.entity.WorkingHours;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StorePatch(
        Patch<@NotNull @Size(max = 120) String> name,
        Patch<@Size(max = 2000) String> description,
        Patch<@NotNull @Phone String> phone,
        Patch<@NotNull @Size(max = 500) String> address,
        Patch<@NotNull @Valid LocationDto> location,
        Patch<@ClosesAfterOpening WorkingHours> workingHours) {
}
