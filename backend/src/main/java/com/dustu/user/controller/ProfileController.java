package com.dustu.user.controller;

import com.dustu.common.security.CurrentUser;
import com.dustu.user.dto.PasswordChangeRequest;
import com.dustu.user.dto.ProfilePatch;
import com.dustu.user.dto.ProfileResponse;
import com.dustu.user.dto.TokenResponse;
import com.dustu.user.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me")
class ProfileController {

    private final ProfileService profiles;

    ProfileController(ProfileService profiles) {
        this.profiles = profiles;
    }

    @GetMapping
    ProfileResponse get(@AuthenticationPrincipal CurrentUser user) {
        return profiles.get(user.id());
    }

    @PatchMapping
    ProfileResponse update(@AuthenticationPrincipal CurrentUser user, @Valid @RequestBody ProfilePatch patch) {
        return profiles.update(user.id(), patch);
    }

    @PutMapping("/password")
    TokenResponse changePassword(@AuthenticationPrincipal CurrentUser user,
            @Valid @RequestBody PasswordChangeRequest request) {
        return profiles.changePassword(user.id(), request);
    }

    @PostMapping("/seller-role")
    ProfileResponse becomeSeller(@AuthenticationPrincipal CurrentUser user) {
        return profiles.becomeSeller(user.id());
    }
}
