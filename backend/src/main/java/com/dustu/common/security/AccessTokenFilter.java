package com.dustu.common.security;

import com.dustu.common.error.ErrorCode;
import com.dustu.common.error.ProblemWriter;
import com.dustu.common.security.AccountLookup.Account;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Denetim sırasının ilk iki adımı: anahtar geçerli mi, hesap engelli mi (docs/04-auth.md, bölüm 4). */
class AccessTokenFilter extends OncePerRequestFilter {

    private static final String PREFIX = "Bearer ";

    private final AccessTokens tokens;
    private final AccountLookup accounts;
    private final ProblemWriter problems;

    AccessTokenFilter(AccessTokens tokens, AccountLookup accounts, ProblemWriter problems) {
        this.tokens = tokens;
        this.accounts = accounts;
        this.problems = problems;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null) {
            chain.doFilter(request, response);
            return;
        }
        Optional<Long> userId = header.startsWith(PREFIX)
                ? tokens.verify(header.substring(PREFIX.length()))
                : Optional.empty();
        Optional<Account> account = userId.flatMap(accounts::find);
        if (account.isEmpty()) {
            problems.write(response, ErrorCode.UNAUTHORIZED);
            return;
        }
        if (account.get().blocked()) {
            problems.write(response, ErrorCode.ACCOUNT_BLOCKED);
            return;
        }
        signIn(new CurrentUser(userId.get()), account.get());
        chain.doFilter(request, response);
    }

    private static void signIn(CurrentUser user, Account account) {
        List<SimpleGrantedAuthority> authorities =
                account.permissions().stream().map(SimpleGrantedAuthority::new).toList();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(user, null, authorities));
        SecurityContextHolder.setContext(context);
    }
}
