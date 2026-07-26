package com.taxscanner.api.service;

/**
 * Normalised result of a KRA PIN or National ID lookup — same shape the
 * PHP controller's _lookup_kra_pin() builds. `success=false` covers both
 * "the lookup service itself failed" and "KRA said this PIN/ID is invalid."
 */
public record KraLookupResult(
    boolean success,
    String errorMessage,
    String kraPin,
    String taxpayerType,   // "Individual" or a company type string, as returned by KRA
    String pinStatus,      // e.g. "Active"
    String companyName,    // set only when taxpayerType != Individual
    String firstName,      // set only when taxpayerType == Individual
    String lastName
) {
    public static KraLookupResult failure(String message) {
        return new KraLookupResult(false, message, null, null, null, null, null, null);
    }
}
