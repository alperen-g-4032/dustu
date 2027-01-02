package com.dustu.common.security;

import com.dustu.common.error.ErrorCode;
import com.dustu.common.error.ProblemWriter;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.stereotype.Component;

/** Adreslerden bağımsız güvenlik ayarları. Adres ve yetki eşlemesi {@link SecurityConfig} içindedir. */
@Component
public class ApiSecurity {

    private final AccessTokenFilter accessTokenFilter;
    private final ProblemWriter problems;

    public ApiSecurity(AccessTokens tokens, AccountLookup accounts, ProblemWriter problems) {
        this.accessTokenFilter = new AccessTokenFilter(tokens, accounts, problems);
        this.problems = problems;
    }

    public HttpSecurity apply(HttpSecurity http) {
        return http
                .cors(Customizer.withDefaults())
                // Anahtar çerezde değil başlıkta taşınır, bu yüzden CSRF mümkün değildir.
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(accessTokenFilter, UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, ex) ->
                                problems.write(response, ErrorCode.UNAUTHORIZED))
                        .accessDeniedHandler((request, response, ex) ->
                                problems.write(response, ErrorCode.FORBIDDEN)));
    }
}
