package com.taxscanner.api.service;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/**
 * Deterministic stand-in for the real KRA lookup so the API is runnable
 * and demo-able without KRA credentials. Swap this out for a real
 * implementation of {@link KraVerificationService} (calling the same
 * endpoint the PHP bot's Curl library hits) before going to production —
 * see the class-level note on the interface.
 *
 * Deliberately active whenever no other KraVerificationService bean is
 * defined; give a real implementation the "prod" profile (or just remove
 * this class) once KRA credentials are available.
 */
@Service
@Profile("!kra-live")
public class MockKraVerificationService implements KraVerificationService {

    @Override
    public KraLookupResult lookup(String pinOrId) {
        if (pinOrId == null || pinOrId.isBlank()) {
            return KraLookupResult.failure("Please enter a KRA PIN or National ID.");
        }

        if (isNationalId(pinOrId)) {
            // Individuals looked up by National ID.
            return new KraLookupResult(true, null, "P" + pad(pinOrId) + "X", "Individual", "Active", null, "New", "Taxpayer");
        }

        String upper = pinOrId.trim().toUpperCase();
        if (!upper.matches("^[A-Z]\\d{9}[A-Z]$")) {
            return KraLookupResult.failure("That doesn't look like a valid KRA PIN. A KRA PIN is one letter, nine digits, one letter.");
        }

        boolean isCompany = upper.startsWith("A") || upper.startsWith("C");
        if (isCompany) {
            return new KraLookupResult(true, null, upper, "Non Individual", "Active", "New Verified Taxpayer Ltd", null, null);
        }
        return new KraLookupResult(true, null, upper, "Individual", "Active", null, "New", "Taxpayer");
    }

    private String pad(String id) {
        String digits = id.length() > 9 ? id.substring(0, 9) : String.format("%09d", Long.parseLong(id));
        return digits;
    }
}
