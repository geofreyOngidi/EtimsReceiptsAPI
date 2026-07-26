package com.taxscanner.api.dto.admin;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * See API contract §5.1. Unlike ReceiptDto/AccountDto, these fields ARE
 * plain camelCase in JSON (the frontend reads stats.pinsRegistered etc.
 * directly) — do NOT add snake_case @JsonProperty annotations here, that
 * would break the contract for this endpoint specifically. The contract
 * is genuinely mixed per-endpoint; see the API contract doc for the full
 * explanation of why.
 *
 * `recentPins` is an array of 4-element string arrays
 * [kra_pin, type, maskedOwnerPhone, registeredDateDisplay] rather than a
 * proper object — a quirk of the current frontend (Admin.jsx indexes
 * r[0], r[1]...). Flagged as worth cleaning up in the contract doc; kept
 * as-is here so this works against the frontend as it exists today.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AdminStatsResponse {
    private long pinsRegistered;
    private long pinsRegisteredDelta;
    private long activeOwners;
    private long accountManagers;
    private long receiptsPlatformWide;
    private List<String[]> recentPins;
    private MonthlyRegistrations monthlyRegistrations;
}
