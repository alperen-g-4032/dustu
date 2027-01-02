package com.dustu.store.controller;

import com.dustu.common.security.CurrentUser;
import com.dustu.common.web.PageResponse;
import com.dustu.store.dto.AdminApplicationResponse;
import com.dustu.store.dto.AdminStoreResponse;
import com.dustu.store.dto.ApplicationFilter;
import com.dustu.store.dto.RejectionRequest;
import com.dustu.store.dto.StoreFilter;
import com.dustu.store.dto.StoreStatusRequest;
import com.dustu.store.service.AdminStoreService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
class AdminStoreController {

    private final AdminStoreService stores;

    AdminStoreController(AdminStoreService stores) {
        this.stores = stores;
    }

    @GetMapping("/store-applications")
    PageResponse<AdminApplicationResponse> listApplications(@Valid ApplicationFilter filter) {
        return stores.listApplications(filter);
    }

    @GetMapping("/store-applications/{id}")
    AdminApplicationResponse getApplication(@PathVariable long id) {
        return stores.getApplication(id);
    }

    @PostMapping("/store-applications/{id}/approve")
    AdminApplicationResponse approve(@AuthenticationPrincipal CurrentUser user, @PathVariable long id) {
        return stores.approve(user.id(), id);
    }

    @PostMapping("/store-applications/{id}/reject")
    AdminApplicationResponse reject(@AuthenticationPrincipal CurrentUser user, @PathVariable long id,
            @Valid @RequestBody RejectionRequest request) {
        return stores.reject(user.id(), id, request.reason());
    }

    @GetMapping("/stores")
    PageResponse<AdminStoreResponse> listStores(@Valid StoreFilter filter) {
        return stores.listStores(filter);
    }

    @PatchMapping("/stores/{id}/status")
    AdminStoreResponse changeStatus(@PathVariable long id, @Valid @RequestBody StoreStatusRequest request) {
        return stores.changeStatus(id, request.status());
    }
}
