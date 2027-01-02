package com.dustu.common.error;

import com.fasterxml.jackson.annotation.JsonIgnore;

/** Hatalı bir alan ve metni. {@link FieldMessage#on} ile oluşturulur. */
public record FieldError(String field, @JsonIgnore FieldMessage type, String message) {
}
