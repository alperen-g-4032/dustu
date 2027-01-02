package com.dustu.user.dto;

import com.dustu.common.web.Untrimmed;
import jakarta.validation.constraints.NotEmpty;

public record PasswordChangeRequest(
        @NotEmpty @Untrimmed String currentPassword,
        @NotEmpty @Password @Untrimmed String newPassword) {
}
