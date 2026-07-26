package com.taxscanner.api.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "ts_receipts")
@Getter
@Setter
@NoArgsConstructor
public class TsReceipt {

    public static final String STATUS_DRAFT = "draft";
    public static final String STATUS_SAVED = "saved";
    public static final String STATUS_CANCELLED = "cancelled";

    public static final String EXTRACTION_MANUAL = "manual";
    public static final String EXTRACTION_AI_VISION = "ai_vision";

    /** eTIMS is not live yet — every receipt must stay in this state until that integration ships. See the API contract's eTIMS note. */
    public static final String VERIFICATION_NOT_VERIFIED = "not_verified";
    public static final String VERIFICATION_VERIFIED = "verified";
    public static final String VERIFICATION_NON_COMPLIANT = "non_compliant";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "user_id")
    private Integer userId;

    @Column(name = "account_id")
    private Integer accountId;

    @Column(name = "phone_number", nullable = false, length = 20)
    private String phoneNumber;

    @Column(name = "image_path")
    private String imagePath;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "pdf_path")
    private String pdfPath;

    @Column(name = "supplier_pin", length = 20)
    private String supplierPin;

    @Column(name = "supplier_name", length = 150)
    private String supplierName;

    @Column(name = "buyer_pin", length = 20)
    private String buyerPin;

    @Column(name = "customer_name", length = 150)
    private String customerName;

    @Column(name = "invoice_number", length = 100)
    private String invoiceNumber;

    @Column(name = "cu_invoice_number", length = 100)
    private String cuInvoiceNumber;

    @Column(name = "cu_serial_number", length = 100)
    private String cuSerialNumber;

    @Column(name = "invoice_amount", precision = 14, scale = 2)
    private BigDecimal invoiceAmount;

    @Column(name = "total_excl_tax", precision = 14, scale = 2)
    private BigDecimal totalExclTax;

    @Column(name = "tax_amount", precision = 14, scale = 2)
    private BigDecimal taxAmount;

    @Column(name = "invoice_date")
    private LocalDate invoiceDate;

    @Column(name = "source_channel", nullable = false, length = 30)
    private String sourceChannel = "whatsapp_upload";

    @Column(name = "extraction_method", nullable = false, length = 20)
    private String extractionMethod = EXTRACTION_MANUAL;

    @Column(name = "raw_extraction_json", columnDefinition = "TEXT")
    private String rawExtractionJson;

    @Column(name = "status", nullable = false, length = 20)
    private String status = STATUS_DRAFT;

    @Column(name = "verification_status", nullable = false, length = 20)
    private String verificationStatus = VERIFICATION_NOT_VERIFIED;

    @Column(name = "last_downloaded_on")
    private LocalDateTime lastDownloadedOn;

    @Column(name = "created_on", nullable = false)
    private LocalDateTime createdOn;

    @Column(name = "modified_on", nullable = false)
    private LocalDateTime modifiedOn;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdOn = now;
        this.modifiedOn = now;
    }

    @PreUpdate
    void onUpdate() {
        this.modifiedOn = LocalDateTime.now();
    }
}
