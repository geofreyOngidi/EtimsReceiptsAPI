package com.taxscanner.api.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record OtpVerifyRequest(
    @NotBlank
    @Pattern(regexp = "^254\\d{9}$")
    String phone,

    @NotBlank
    @Pattern(regexp = "^\\d{6}$", message = "code must be 6 digits")
    String code
) {}
