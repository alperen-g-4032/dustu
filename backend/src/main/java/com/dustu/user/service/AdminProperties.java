package com.dustu.user.service;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** İlk yöneticinin hesabı: {@code ADMIN_EMAIL} ve {@code ADMIN_PASSWORD}. */
@ConfigurationProperties("dustu.admin")
record AdminProperties(String email, String password) {

    /** Şifre loga yazılmasın. */
    @Override
    public String toString() {
        return "AdminProperties[email=" + email + "]";
    }
}
