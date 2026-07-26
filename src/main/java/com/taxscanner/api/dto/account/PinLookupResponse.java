package com.taxscanner.api.dto.account;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * See API contract §3.2. `owner` and `managers` are PRE-FORMATTED display
 * strings (e.g. "Alena Kimutai (254712\u25CF\u25CF\u25CF341)", "Brian Otieno \u2014
 * delegated 12 May 2026") — the frontend renders them verbatim, it does
 * not reformat structured data. Do the masking/formatting server-side.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PinLookupResponse {
    private String name;
    private String type;   // "Individual" | "Company"
    private String status;
    private String owner;
    private List<String> managers;
}
