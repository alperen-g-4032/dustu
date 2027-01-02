package com.dustu.common.security;

/** İsteği yapan kullanıcı. Controller'da {@code @AuthenticationPrincipal CurrentUser} ile alınır. */
public record CurrentUser(long id) {
}
