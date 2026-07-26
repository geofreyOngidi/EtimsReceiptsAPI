package com.taxscanner.api.service;

import com.taxscanner.api.entity.TsReceipt;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Column order/labels here MUST match the frontend's own client-side CSV
 * fallback exactly (see API contract §4.2) — both this and the mock
 * `exportReceiptsCsv()` in the React app's api/client.js produce the same
 * file shape, so switching VITE_USE_MOCK=false is invisible to the user.
 */
@Service
public class CsvExportService {

    private static final String[] HEADERS = {
        "Invoice Number", "Supplier PIN", "Supplier Name", "Amount Excl. Tax",
        "Tax on Invoice", "Invoice Amount", "Date", "eTIMS Compliance"
    };

    public String buildCsv(List<TsReceipt> receipts) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.join(",", HEADERS)).append("\n");

        for (TsReceipt r : receipts) {
            sb.append(String.join(",",
                escape(r.getInvoiceNumber()),
                escape(r.getSupplierPin()),
                escape(r.getSupplierName()),
                escape(r.getTotalExclTax()),
                escape(r.getTaxAmount()),
                escape(r.getInvoiceAmount()),
                escape(r.getInvoiceDate() == null ? null : r.getInvoiceDate().toString()),
                escape("Pending Verification") // eTIMS is not live yet — see the contract's eTIMS note
            )).append("\n");
        }
        return sb.toString();
    }

    private String escape(Object value) {
        String v = value == null ? "" : String.valueOf(value);
        if (v.contains(",") || v.contains("\"") || v.contains("\n")) {
            v = "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }
}
