package com.dustu.user.dto;

import com.dustu.common.web.LocationDto;
import com.dustu.common.web.Patch;
import com.dustu.user.entity.UserLocation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.Range;

public record UserLocationPatch(
        Patch<@NotNull @Size(max = 50) String> title,
        Patch<@NotNull @Valid LocationDto> location,
        Patch<@NotNull @Range(min = UserLocation.MIN_RADIUS_M, max = UserLocation.MAX_RADIUS_M) Integer> radiusM,
        Patch<@NotNull Boolean> isDefault) {
}
