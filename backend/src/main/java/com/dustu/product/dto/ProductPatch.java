package com.dustu.product.dto;

import com.dustu.common.web.Patch;
import com.dustu.product.entity.ProductUnit;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProductPatch(
        Patch<@NotNull @Size(max = 150) String> name,
        Patch<@NotNull Long> categoryId,
        Patch<@Size(max = 5000) String> description,
        Patch<@Size(max = 80) String> brand,
        Patch<@NotNull ProductUnit> unit,
        Patch<@NotNull Boolean> isActive) {
}
