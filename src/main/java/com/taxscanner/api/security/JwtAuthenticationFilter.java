package com.taxscanner.api.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Reads `Authorization: Bearer <token>`, validates it, and — if valid —
 * puts a {@link UserPrincipal} into the SecurityContext. Invalid/missing
 * tokens simply leave the request unauthenticated; SecurityConfig decides
 * whether that's OK for the requested path (e.g. /api/auth/** is public).
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(
        @NonNull HttpServletRequest request,
        @NonNull HttpServletResponse response,
        @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            try {
                Claims claims = jwtService.parse(token);
                Integer userId = Integer.parseInt(claims.getSubject());
                String phone = claims.get("phone", String.class);
                boolean admin = Boolean.TRUE.equals(claims.get("admin", Boolean.class));

                UserPrincipal principal = new UserPrincipal(userId, phone, admin);
                List<GrantedAuthority> authorities = admin
                    ? List.of(new SimpleGrantedAuthority("ROLE_USER"), new SimpleGrantedAuthority("ROLE_ADMIN"))
                    : List.of(new SimpleGrantedAuthority("ROLE_USER"));

                var authToken = new UsernamePasswordAuthenticationToken(principal, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(authToken);
            } catch (JwtException | NumberFormatException ex) {
                // Bad/expired token — leave unauthenticated. A 401 will
                // naturally follow for any endpoint that requires auth,
                // which also triggers the frontend's automatic logout
                // (see the axios response interceptor in api/client.js).
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }
}
