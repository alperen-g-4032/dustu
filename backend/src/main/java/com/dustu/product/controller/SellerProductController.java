package com.dustu.product.controller;

import com.dustu.common.security.CurrentUser;
import com.dustu.common.web.PageResponse;
import com.dustu.product.dto.ProductPatch;
import com.dustu.product.dto.ProductRequest;
import com.dustu.product.dto.SellerProductFilter;
import com.dustu.product.dto.SellerProductResponse;
import com.dustu.product.service.SellerProductService;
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
@RequestMapping("/api/v1/seller/products")
class SellerProductController {

    private final SellerProductService products;

    SellerProductController(SellerProductService products) {
        this.products = products;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    SellerProductResponse create(
            @AuthenticationPrincipal CurrentUser user, @Valid @RequestBody ProductRequest request) {
        return products.create(user.id(), request);
    }

    @GetMapping
    PageResponse<SellerProductResponse> list(
            @AuthenticationPrincipal CurrentUser user, @Valid SellerProductFilter filter) {
        return products.list(user.id(), filter);
    }

    @GetMapping("/{id}")
    SellerProductResponse get(@AuthenticationPrincipal CurrentUser user, @PathVariable long id) {
        return products.get(user.id(), id);
    }

    @PatchMapping("/{id}")
    SellerProductResponse update(@AuthenticationPrincipal CurrentUser user, @PathVariable long id,
            @Valid @RequestBody ProductPatch patch) {
        return products.update(user.id(), id, patch);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal CurrentUser user, @PathVariable long id) {
        products.delete(user.id(), id);
    }
}
