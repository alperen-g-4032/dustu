package com.dustu.user.dto;

import jakarta.validation.constraints.NotNull;

public record LogoutRequest(@NotNull String refreshToken, String deviceToken) {
}
