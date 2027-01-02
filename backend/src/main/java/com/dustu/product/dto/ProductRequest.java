package com.dustu.product.dto;

import com.dustu.product.entity.ProductUnit;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProductRequest(
        @NotNull @Size(max = 150) String name,
        @NotNull Long categoryId,
        @Size(max = 5000) String description,
        @Size(max = 80) String brand,
        @NotNull ProductUnit unit) {
}
