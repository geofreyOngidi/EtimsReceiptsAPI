package com.taxscanner.api.service;

import com.taxscanner.api.dto.receipt.ReceiptDto;
import com.taxscanner.api.entity.TsReceipt;
import com.taxscanner.api.entity.TsReceiptDownload;
import com.taxscanner.api.exception.NotFoundException;
import com.taxscanner.api.repository.ReceiptDownloadRepository;
import com.taxscanner.api.repository.ReceiptRepository;
import com.taxscanner.api.util.DateUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Date-filter semantics match the WhatsApp bot's Taxscanner_m::
 * get_receipts_by_account() exactly: a numeric filter means "last N
 * days" (cutoff = today - N days, inclusive), "all" means no cutoff.
 * These are the SAME six windows the bot's view_receipts_menu offers, so
 * a receipt filed via WhatsApp and one filed via the web dashboard land
 * in identical buckets.
 */
@Service
public class ReceiptService {

    private static final Map<String, Integer> FILTER_DAYS = Map.of(
        "7", 7, "30", 30, "60", 60, "90", 90, "365", 365
    );

    public static final Map<String, String> FILTER_LABELS = Map.of(
        "7", "Last 7 Days", "30", "Last 30 Days", "60", "Last 60 Days",
        "90", "Last 90 Days", "365", "Last 1 Year", "all", "All Time"
    );

    private final ReceiptRepository receiptRepository;
    private final ReceiptDownloadRepository downloadRepository;

    public ReceiptService(ReceiptRepository receiptRepository, ReceiptDownloadRepository downloadRepository) {
        this.receiptRepository = receiptRepository;
        this.downloadRepository = downloadRepository;
    }

    @Transactional(readOnly = true)
    public List<TsReceipt> findByAccountAndFilter(Integer accountId, String filter) {
        LocalDate cutoff = null;
        Integer days = FILTER_DAYS.get(filter);
        if (days != null) {
            cutoff = LocalDate.now().minusDays(days);
        }
        return receiptRepository.findByAccountIdAndOptionalCutoff(accountId, cutoff);
    }

    public ReceiptDto toDto(TsReceipt r) {
        return new ReceiptDto(
            r.getId(),
            r.getSupplierName(),
            r.getSupplierPin(),
            r.getInvoiceNumber(),
            r.getTotalExclTax(),
            r.getTaxAmount(),
            r.getInvoiceAmount(),
            DateUtils.iso(r.getInvoiceDate()),
            r.getExtractionMethod(),
            // Always "not_verified" until eTIMS ships — see the API contract's eTIMS note.
            TsReceipt.VERIFICATION_NOT_VERIFIED
        );
    }

    @Transactional(readOnly = true)
    public TsReceipt getReceiptOrThrow(Integer receiptId) {
        return receiptRepository.findById(receiptId)
            .orElseThrow(() -> new NotFoundException("RECEIPT_NOT_FOUND", "That receipt could not be found."));
    }

    @Transactional
    public void logDownload(Integer receiptId, String phoneNumber, String downloadType, String filterApplied, String filePath) {
        TsReceiptDownload download = new TsReceiptDownload();
        download.setReceiptId(receiptId);
        download.setPhoneNumber(phoneNumber);
        download.setDownloadType(downloadType);
        download.setFilterApplied(filterApplied);
        download.setFilePath(filePath);
        downloadRepository.save(download);

        if (receiptId != null) {
            receiptRepository.findById(receiptId).ifPresent(r -> {
                r.setLastDownloadedOn(java.time.LocalDateTime.now());
                receiptRepository.save(r);
            });
        }
    }

    public long countSaved() {
        return receiptRepository.countByStatus(TsReceipt.STATUS_SAVED);
    }

    public String filterLabel(String filter) {
        return FILTER_LABELS.getOrDefault(filter, filter);
    }
}
