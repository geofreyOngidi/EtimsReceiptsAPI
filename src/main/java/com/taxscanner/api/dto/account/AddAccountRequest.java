package com.taxscanner.api.dto.account;

import jakarta.validation.constraints.NotBlank;

public record AddAccountRequest(
    @NotBlank(message = "Enter a KRA PIN or National ID")
    String pinOrId
) {}
