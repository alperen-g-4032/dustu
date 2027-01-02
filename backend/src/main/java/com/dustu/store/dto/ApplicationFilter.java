package com.dustu.store.dto;

import com.dustu.common.web.PageParameters;
import com.dustu.store.entity.ApplicationStatus;
import org.hibernate.validator.constraints.Range;

public record ApplicationFilter(
        @Range(min = 0, max = MAX_PAGE, message = "INVALID_VALUE") Integer page,
        @Range(min = 1, max = MAX_SIZE) Integer size,
        ApplicationStatus status) implements PageParameters {
}
