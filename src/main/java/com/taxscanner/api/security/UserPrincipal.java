package com.taxscanner.api.security;

import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Lightweight stand-in for a full UserDetails — the JWT filter builds one
 * of these straight from the token's claims (no DB hit needed per
 * request). Controllers/services pull it via {@link #current()}.
 */
public record UserPrincipal(Integer userId, String phone, boolean admin) {

    public static UserPrincipal current() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof UserPrincipal up) return up;
        throw new IllegalStateException("No authenticated UserPrincipal in SecurityContext");
    }
}
