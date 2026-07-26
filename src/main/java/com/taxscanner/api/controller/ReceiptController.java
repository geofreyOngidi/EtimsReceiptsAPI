package com.taxscanner.api.controller;

import com.taxscanner.api.dto.receipt.ReceiptDto;
import com.taxscanner.api.entity.TsAccount;
import com.taxscanner.api.entity.TsReceipt;
import com.taxscanner.api.security.UserPrincipal;
import com.taxscanner.api.service.AccountService;
import com.taxscanner.api.service.CsvExportService;
import com.taxscanner.api.service.PdfExportService;
import com.taxscanner.api.service.ReceiptService;
import com.taxscanner.api.service.StorageService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** See API contract section 4 for the full request/response shapes. */
@RestController
@RequestMapping("/api/receipts")
public class ReceiptController {

    private final ReceiptService receiptService;
    private final AccountService accountService;
    private final CsvExportService csvExportService;
    private final PdfExportService pdfExportService;
    private final StorageService storageService;

    public ReceiptController(
        ReceiptService receiptService,
        AccountService accountService,
        CsvExportService csvExportService,
        PdfExportService pdfExportService,
        StorageService storageService
    ) {
        this.receiptService = receiptService;
        this.accountService = accountService;
        this.csvExportService = csvExportService;
        this.pdfExportService = pdfExportService;
        this.storageService = storageService;
    }

    @GetMapping
    public ResponseEntity<List<ReceiptDto>> getReceipts(@RequestParam String pin, @RequestParam String filter) {
        Integer userId = UserPrincipal.current().userId();
        TsAccount account = accountService.requireAccountAccess(userId, pin);

        List<ReceiptDto> receipts = receiptService.findByAccountAndFilter(account.getId(), filter).stream()
            .map(receiptService::toDto)
            .toList();
        return ResponseEntity.ok(receipts);
    }

    @GetMapping("/export/csv")
    public ResponseEntity<byte[]> exportCsv(@RequestParam String pin, @RequestParam String filter) {
        UserPrincipal me = UserPrincipal.current();
        TsAccount account = accountService.requireAccountAccess(me.userId(), pin);
        List<TsReceipt> receipts = receiptService.findByAccountAndFilter(account.getId(), filter);

        byte[] body = csvExportService.buildCsv(receipts).getBytes();
        String filename = "receipts_" + pin + "_" + filter + ".csv";
        receiptService.logDownload(null, me.phone(), "bulk_csv", filter, filename);

        return fileResponse(body, filename, MediaType.parseMediaType("text/csv"));
    }

    @GetMapping("/export/pdf")
    public ResponseEntity<byte[]> exportPdf(@RequestParam String pin, @RequestParam String filter) {
        UserPrincipal me = UserPrincipal.current();
        TsAccount account = accountService.requireAccountAccess(me.userId(), pin);
        List<TsReceipt> receipts = receiptService.findByAccountAndFilter(account.getId(), filter);

        byte[] body = pdfExportService.buildLedgerPdf(pin, receiptService.filterLabel(filter), receipts);
        String filename = "receipts_" + pin + "_" + filter + ".pdf";
        receiptService.logDownload(null, me.phone(), "bulk_pdf", filter, filename);

        return fileResponse(body, filename, MediaType.APPLICATION_PDF);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> downloadSingle(@PathVariable Integer id, @RequestParam(defaultValue = "pdf") String format) {
        UserPrincipal me = UserPrincipal.current();
        TsReceipt receipt = receiptService.getReceiptOrThrow(id);
        accountService.requireAccountAccessById(me.userId(), receipt.getAccountId());

        if ("image".equalsIgnoreCase(format)) {
            byte[] body = readImageBytes(receipt);
            receiptService.logDownload(id, me.phone(), "single_receipt", null, receipt.getImagePath());
            MediaType mediaType = receipt.getImagePath() != null && receipt.getImagePath().endsWith(".png")
                ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
            String ext = mediaType == MediaType.IMAGE_PNG ? "png" : "jpg";
            return fileResponse(body, "receipt_" + id + "." + ext, mediaType);
        }

        byte[] body = pdfExportService.buildSingleReceiptPdf(receipt);
        receiptService.logDownload(id, me.phone(), "single_receipt_pdf", null, "receipt_" + id + ".pdf");
        return fileResponse(body, "receipt_" + id + ".pdf", MediaType.APPLICATION_PDF);
    }

    private byte[] readImageBytes(TsReceipt receipt) {
        if (receipt.getImagePath() == null) {
            throw new com.taxscanner.api.exception.NotFoundException("IMAGE_NOT_FOUND", "No image is stored for this receipt.");
        }
        try {
            Path path = storageService.resolve(receipt.getImagePath());
            return Files.readAllBytes(path);
        } catch (IOException e) {
            throw new com.taxscanner.api.exception.NotFoundException("IMAGE_NOT_FOUND", "The receipt image could not be read from storage.");
        }
    }

    private ResponseEntity<byte[]> fileResponse(byte[] body, String filename, MediaType mediaType) {
        return ResponseEntity.ok()
            .contentType(mediaType)
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
            .body(body);
    }
}
