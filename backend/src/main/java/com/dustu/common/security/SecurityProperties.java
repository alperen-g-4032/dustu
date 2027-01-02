package com.dustu.common.security;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/** {@code JWT_SECRET} eksik ya da 32 karakterden kısaysa uygulama açılmaz. */
@Validated
@ConfigurationProperties("dustu.security")
public record SecurityProperties(
        @NotNull @Size(min = 32, message = "JWT_SECRET en az 32 karakter olmalı") String jwtSecret,
        @DefaultValue List<String> corsAllowedOrigins) {

    /** Gizli değer loga yazılmasın. */
    @Override
    public String toString() {
        return "SecurityProperties[corsAllowedOrigins=" + corsAllowedOrigins + "]";
    }
}
