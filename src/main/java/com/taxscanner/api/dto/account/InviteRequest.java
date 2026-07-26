package com.taxscanner.api.dto.account;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;

import java.util.List;

/**
 * POST /api/accounts/invites body. NOTE: despite the name, `accountIds`
 * actually carries KRA PIN STRINGS, not numeric account ids — that's what
 * AddManager.jsx's checkboxes are keyed on. See API contract §3.4 for the
 * full explanation and the alternative (change the frontend to send ids).
 */
public record InviteRequest(
    @NotBlank
    @Pattern(regexp = "^254\\d{9}$")
    String phone,

    @NotBlank
    String firstName,

    String lastName,

    String email,

    @NotEmpty(message = "Choose at least one account to delegate")
    List<String> accountIds
) {}
