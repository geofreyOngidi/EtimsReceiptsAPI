package com.taxscanner.api.dto.receipt;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * See API contract §4.1. Every multi-word field is snake_case in JSON —
 * the frontend reads these off a plain object (r.supplier_name,
 * r.invoice_amount, etc.), not through a mapper, so the JSON keys below
 * must match exactly.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ReceiptDto {

    private Integer id;

    @JsonProperty("supplier_name")
    private String supplierName;

    @JsonProperty("supplier_pin")
    private String supplierPin;

    @JsonProperty("invoice_number")
    private String invoiceNumber;

    @JsonProperty("total_excl_tax")
    private BigDecimal totalExclTax;

    @JsonProperty("tax_amount")
    private BigDecimal taxAmount;

    @JsonProperty("invoice_amount")
    private BigDecimal invoiceAmount;

    /** ISO yyyy-MM-dd — see DateUtils.iso(). The frontend does `new Date(iso)`. */
    @JsonProperty("invoice_date")
    private String invoiceDate;

    @JsonProperty("extraction_method")
    private String extractionMethod; // "ai_vision" | "manual"

    @JsonProperty("verification_status")
    private String verificationStatus; // always "not_verified" until eTIMS ships — see contract §1
}
