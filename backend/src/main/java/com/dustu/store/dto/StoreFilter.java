package com.dustu.store.dto;

import com.dustu.common.web.PageParameters;
import com.dustu.store.entity.StoreStatus;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.Range;

public record StoreFilter(
        @Range(min = 0, max = MAX_PAGE, message = "INVALID_VALUE") Integer page,
        @Range(min = 1, max = MAX_SIZE) Integer size,
        @Size(max = 100) String q,
        StoreStatus status) implements PageParameters {
}
