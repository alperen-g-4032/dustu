package com.dustu.user.dto;

import com.dustu.common.web.Untrimmed;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotNull @Size(max = 100) String fullName,
        @NotNull @Size(max = 254) @Email(regexp = "[\\x21-\\x7E]+", message = "EMAIL") String email,
        @NotEmpty @Password @Untrimmed String password,
        @NotNull AccountType accountType) {

    public enum AccountType { CUSTOMER, SELLER }
}
