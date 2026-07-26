package com.taxscanner.api.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record OtpSendRequest(
    @NotBlank
    @Pattern(regexp = "^254\\d{9}$", message = "phone must be digits only, 254-prefixed, e.g. 254712345678")
    String phone
) {}
