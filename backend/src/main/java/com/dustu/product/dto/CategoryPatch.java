package com.dustu.product.dto;

import com.dustu.common.web.Patch;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** {@code parentId: null} kategoriyi üst seviyeye çıkarır. */
public record CategoryPatch(
        Patch<@NotNull @Size(max = 80) String> name,
        Patch<@Size(max = 100) String> icon,
        Patch<Long> parentId,
        Patch<@NotNull Boolean> isActive) {
}
