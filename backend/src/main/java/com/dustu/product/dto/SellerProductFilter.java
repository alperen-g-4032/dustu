package com.dustu.product.dto;

import com.dustu.common.web.PageParameters;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.Range;

/** {@code categoryId} alt kategorileri de kapsar. */
public record SellerProductFilter(
        @Range(min = 0, max = MAX_PAGE, message = "INVALID_VALUE") Integer page,
        @Range(min = 1, max = MAX_SIZE) Integer size,
        @Size(max = 100) String q,
        Long categoryId,
        Boolean isActive) implements PageParameters {
}
