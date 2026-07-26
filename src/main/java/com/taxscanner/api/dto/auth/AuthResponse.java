package com.taxscanner.api.dto.auth;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {
    /** Bearer token — the frontend stores this in localStorage and attaches it as Authorization: Bearer <token>. */
    private String token;
    private UserDto user;
}
