package com.dustu.product.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotNull @Size(max = 80) String name,
        @Size(max = 100) String icon,
        Long parentId) {
}
