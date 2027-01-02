package com.dustu.user.dto;

/** @param expiresIn erişim anahtarının ömrü, saniye */
public record TokenResponse(String accessToken, String refreshToken, long expiresIn) {
}
