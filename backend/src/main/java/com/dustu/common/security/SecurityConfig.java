package com.dustu.common.security;

import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;

import jakarta.servlet.DispatcherType;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Adres ve yetki eşlemesinin tek yeri. docs/05-api.md tablolarındaki "Kim" sütunu buraya yazılır,
 * listede olmayan her adres giriş ister (K-25).
 */
@Configuration(proxyBeanMethods = false)
class SecurityConfig {

    private static final String API = "/api/v1";

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, ApiSecurity api) {
        return api.apply(http)
                .authorizeHttpRequests(requests -> requests
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(GET, "/actuator/health").permitAll()
                        // Yalnızca dev profilinde vardır, diğerlerinde 404 döner.
                        .requestMatchers(GET, "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**",
                                "/v3/api-docs.yaml").permitAll()
                        .requestMatchers(POST, API + "/auth/register", API + "/auth/login", API + "/auth/refresh",
                                API + "/auth/logout").permitAll()
                        .requestMatchers(GET, API + "/categories").permitAll()
                        .requestMatchers(POST, API + "/seller/stores", API + "/seller/stores/{id}/applications")
                                .hasAuthority("STORE_CREATE")
                        .requestMatchers(GET, API + "/seller/stores", API + "/seller/stores/{id}")
                                .hasAuthority("STORE_READ_OWN")
                        .requestMatchers(PATCH, API + "/seller/stores/{id}").hasAuthority("STORE_UPDATE")
                        .requestMatchers(DELETE, API + "/seller/stores/{id}").hasAuthority("STORE_DELETE")
                        .requestMatchers(POST, API + "/seller/products").hasAuthority("PRODUCT_CREATE")
                        .requestMatchers(GET, API + "/seller/products", API + "/seller/products/{id}")
                                .hasAuthority("PRODUCT_READ_OWN")
                        .requestMatchers(PATCH, API + "/seller/products/{id}").hasAuthority("PRODUCT_UPDATE")
                        .requestMatchers(DELETE, API + "/seller/products/{id}").hasAuthority("PRODUCT_DELETE")
                        .requestMatchers(GET, API + "/admin/store-applications",
                                API + "/admin/store-applications/{id}").hasAuthority("STORE_APPLICATION_READ")
                        .requestMatchers(POST, API + "/admin/store-applications/{id}/approve",
                                API + "/admin/store-applications/{id}/reject")
                                .hasAuthority("STORE_APPLICATION_REVIEW")
                        .requestMatchers(GET, API + "/admin/stores").hasAuthority("STORE_READ_ANY")
                        .requestMatchers(PATCH, API + "/admin/stores/{id}/status").hasAuthority("STORE_STATUS_UPDATE")
                        .requestMatchers(GET, API + "/admin/categories").hasAuthority("CATEGORY_UPDATE")
                        .requestMatchers(POST, API + "/admin/categories").hasAuthority("CATEGORY_CREATE")
                        .requestMatchers(PATCH, API + "/admin/categories/{id}").hasAuthority("CATEGORY_UPDATE")
                        .requestMatchers(DELETE, API + "/admin/categories/{id}").hasAuthority("CATEGORY_DELETE")
                        .anyRequest().authenticated())
                .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(SecurityProperties properties) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(properties.corsAllowedOrigins());
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
        cors.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
