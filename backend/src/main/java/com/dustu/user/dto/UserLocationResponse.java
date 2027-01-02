package com.dustu.user.dto;

import com.dustu.common.web.LocationDto;
import com.dustu.user.entity.UserLocation;

public record UserLocationResponse(long id, String title, LocationDto location, int radiusM, boolean isDefault) {

    public static UserLocationResponse from(UserLocation location) {
        return new UserLocationResponse(location.getId(), location.getTitle(),
                LocationDto.from(location.getLocation()), location.getRadiusM(), location.isDefaultLocation());
    }
}
