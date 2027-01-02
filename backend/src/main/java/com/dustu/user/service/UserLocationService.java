package com.dustu.user.service;

import com.dustu.common.error.ApiException;
import com.dustu.common.error.ErrorCode;
import com.dustu.common.error.FieldMessage;
import com.dustu.common.web.LocationDto;
import com.dustu.user.dto.UserLocationPatch;
import com.dustu.user.dto.UserLocationRequest;
import com.dustu.user.dto.UserLocationResponse;
import com.dustu.user.entity.User;
import com.dustu.user.entity.UserLocation;
import com.dustu.user.repository.UserLocationRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Kayıtlı konumlar (G-07). Konumu olan kullanıcının her zaman tek bir varsayılan konumu vardır. */
@Service
public class UserLocationService {

    private final UserLocationRepository locations;
    private final UserLock userLock;

    UserLocationService(UserLocationRepository locations, UserLock userLock) {
        this.locations = locations;
        this.userLock = userLock;
    }

    @Transactional(readOnly = true)
    public List<UserLocationResponse> list(long userId) {
        return locations.findByUserIdOrderById(userId).stream().map(UserLocationResponse::from).toList();
    }

    @Transactional
    public UserLocationResponse create(long userId, UserLocationRequest request) {
        User user = userLock.lock(userId);
        UserLocation location = new UserLocation(user, request.title(), request.location().toPoint());
        if (request.radiusM() != null) {
            location.setRadiusM(request.radiusM());
        }
        Optional<UserLocation> current = locations.findByUserIdAndDefaultLocationTrue(userId);
        if (current.isEmpty()) {
            location.setDefaultLocation(true);
        } else if (Boolean.TRUE.equals(request.isDefault())) {
            replaceDefault(current.get(), location);
        }
        return UserLocationResponse.from(locations.save(location));
    }

    @Transactional
    public UserLocationResponse update(long userId, long id, UserLocationPatch patch) {
        userLock.lock(userId);
        UserLocation location = find(userId, id);
        if (patch.isDefault().isPresent()) {
            if (patch.isDefault().value() && !location.isDefaultLocation()) {
                replaceDefault(locations.findByUserIdAndDefaultLocationTrue(userId).orElseThrow(), location);
            } else if (!patch.isDefault().value() && location.isDefaultLocation()) {
                throw ApiException.invalid(FieldMessage.DEFAULT_LOCATION_REQUIRED.on("isDefault"));
            }
        }
        patch.title().ifPresent(location::setTitle);
        patch.location().ifPresent((LocationDto point) -> location.setLocation(point.toPoint()));
        patch.radiusM().ifPresent(location::setRadiusM);
        return UserLocationResponse.from(location);
    }

    @Transactional
    public void delete(long userId, long id) {
        userLock.lock(userId);
        UserLocation location = find(userId, id);
        locations.delete(location);
        if (location.isDefaultLocation()) {
            locations.flush();
            locations.findFirstByUserIdOrderById(userId).ifPresent(oldest -> oldest.setDefaultLocation(true));
        }
    }

    private UserLocation find(long userId, long id) {
        return locations.findByIdAndUserId(id, userId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }

    /** Veritabanı iki varsayılanı reddeder, bu yüzden önce eskisi kaldırılıp yazılır. */
    private void replaceDefault(UserLocation current, UserLocation next) {
        current.setDefaultLocation(false);
        locations.flush();
        next.setDefaultLocation(true);
    }
}
