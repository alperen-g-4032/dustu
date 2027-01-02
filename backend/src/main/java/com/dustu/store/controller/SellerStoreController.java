package com.dustu.store.controller;

import com.dustu.common.security.CurrentUser;
import com.dustu.common.web.PageQuery;
import com.dustu.common.web.PageResponse;
import com.dustu.store.dto.ApplicationRequest;
import com.dustu.store.dto.SellerStoreResponse;
import com.dustu.store.dto.StorePatch;
import com.dustu.store.dto.StoreRequest;
import com.dustu.store.service.SellerStoreService;
import jakarta.validation.Valid;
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
@RequestMapping("/api/v1/seller/stores")
class SellerStoreController {

    private final SellerStoreService stores;

    SellerStoreController(SellerStoreService stores) {
        this.stores = stores;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    SellerStoreResponse create(@AuthenticationPrincipal CurrentUser user, @Valid @RequestBody StoreRequest request) {
        return stores.create(user.id(), request);
    }

    @GetMapping
    PageResponse<SellerStoreResponse> list(@AuthenticationPrincipal CurrentUser user, @Valid PageQuery query) {
        return stores.list(user.id(), query);
    }

    @GetMapping("/{id}")
    SellerStoreResponse get(@AuthenticationPrincipal CurrentUser user, @PathVariable long id) {
        return stores.get(user.id(), id);
    }

    @PatchMapping("/{id}")
    SellerStoreResponse update(@AuthenticationPrincipal CurrentUser user, @PathVariable long id,
            @Valid @RequestBody StorePatch patch) {
        return stores.update(user.id(), id, patch);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal CurrentUser user, @PathVariable long id) {
        stores.delete(user.id(), id);
    }

    @PostMapping("/{id}/applications")
    @ResponseStatus(HttpStatus.CREATED)
    SellerStoreResponse reapply(@AuthenticationPrincipal CurrentUser user, @PathVariable long id,
            @Valid @RequestBody ApplicationRequest request) {
        return stores.reapply(user.id(), id, request.taxNumber());
    }
}
