package com.dustu.user.controller;

import com.dustu.common.security.CurrentUser;
import com.dustu.user.dto.UserLocationPatch;
import com.dustu.user.dto.UserLocationRequest;
import com.dustu.user.dto.UserLocationResponse;
import com.dustu.user.service.UserLocationService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me/locations")
class UserLocationController {

    private final UserLocationService locations;

    UserLocationController(UserLocationService locations) {
        this.locations = locations;
    }

    @GetMapping
    List<UserLocationResponse> list(@AuthenticationPrincipal CurrentUser user) {
        return locations.list(user.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    UserLocationResponse create(@AuthenticationPrincipal CurrentUser user,
            @Valid @RequestBody UserLocationRequest request) {
        return locations.create(user.id(), request);
    }

    @PatchMapping("/{id}")
    UserLocationResponse update(@AuthenticationPrincipal CurrentUser user, @PathVariable long id,
            @Valid @RequestBody UserLocationPatch patch) {
        return locations.update(user.id(), id, patch);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal CurrentUser user, @PathVariable long id) {
        locations.delete(user.id(), id);
    }
}
