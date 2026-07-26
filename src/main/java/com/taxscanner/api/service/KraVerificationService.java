package com.taxscanner.api.service;

/**
 * Verifies a KRA PIN or National ID against KRA's lookup service — the
 * SAME external service the existing WhatsApp bot calls via
 * `Curl::taxscannerRequests->verify_pin_by_pin()` /
 * `verify_pin_by_id()`. This interface exists so that integration can be
 * swapped in here (implement this interface, point it at the real KRA
 * endpoint + credentials, and remove MockKraVerificationService) without
 * touching any controller or the rest of the service layer.
 */
public interface KraVerificationService {

    /** Detects PIN vs National ID the same way the PHP bot does: all-digits = National ID, otherwise a KRA PIN. */
    KraLookupResult lookup(String pinOrId);

    default boolean isNationalId(String pinOrId) {
        return pinOrId != null && pinOrId.chars().allMatch(Character::isDigit);
    }
}
