package com.taxscanner.api.dto.auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Shape reused verbatim across three endpoints — GET /api/accounts,
 * POST /api/accounts, and inside the User object returned by login. See
 * API contract §3.1. "kra_pin" MUST be snake_case in JSON — the frontend
 * reads it as r.kra_pin off a plain JS object, not through a mapper.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AccountDto {

    private Integer id;

    @JsonProperty("kra_pin")
    private String kraPin;

    private String name;

    /** "owner" or "manager" — this caller's relationship to THIS account. */
    private String role;
}
