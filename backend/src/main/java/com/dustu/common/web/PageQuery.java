package com.dustu.common.web;

import org.hibernate.validator.constraints.Range;

/** Filtresi olmayan sayfalı adreslerin parametreleri. */
public record PageQuery(
        @Range(min = 0, max = MAX_PAGE, message = "INVALID_VALUE") Integer page,
        @Range(min = 1, max = MAX_SIZE) Integer size) implements PageParameters {
}
