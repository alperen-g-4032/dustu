package com.dustu.product.dto;

import com.dustu.product.entity.Product;
import com.dustu.product.entity.ProductUnit;
import java.time.Instant;
import java.util.List;

public record SellerProductResponse(
        long id, String name, String description, String brand, ProductUnit unit, long categoryId, String categoryName,
        List<ProductImageResponse> images, boolean isActive, Instant createdAt) {

    /** Fotoğraflar 10. prompt'ta gelir. */
    public static SellerProductResponse from(Product product) {
        return new SellerProductResponse(product.getId(), product.getName(), product.getDescription(),
                product.getBrand(), product.getUnit(), product.getCategory().getId(),
                product.getCategory().getName(), List.of(), product.isActive(), product.getCreatedAt());
    }
}
