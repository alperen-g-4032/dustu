package com.dustu.user.dto;

import com.dustu.common.web.LocationDto;
import com.dustu.user.entity.UserLocation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.Range;

public record UserLocationRequest(
        @NotNull @Size(max = 50) String title,
        @NotNull @Valid LocationDto location,
        @Range(min = UserLocation.MIN_RADIUS_M, max = UserLocation.MAX_RADIUS_M) Integer radiusM,
        Boolean isDefault) {
}
