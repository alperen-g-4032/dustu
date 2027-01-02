package com.dustu.user.dto;

import com.dustu.common.web.Untrimmed;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record LoginRequest(@NotNull String email, @NotEmpty @Untrimmed String password) {
}
