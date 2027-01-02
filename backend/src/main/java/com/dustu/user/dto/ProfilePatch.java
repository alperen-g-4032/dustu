package com.dustu.user.dto;

import com.dustu.common.web.Patch;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProfilePatch(Patch<@NotNull @Size(max = 100) String> fullName) {
}
