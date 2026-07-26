package com.taxscanner.api.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "ts_receipt_downloads")
@Getter
@Setter
@NoArgsConstructor
public class TsReceiptDownload {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "receipt_id")
    private Integer receiptId;

    @Column(name = "phone_number", nullable = false, length = 20)
    private String phoneNumber;

    @Column(name = "download_type", nullable = false, length = 20)
    private String downloadType = "single_receipt";

    @Column(name = "filter_applied", length = 20)
    private String filterApplied;

    @Column(name = "file_path")
    private String filePath;

    @Column(name = "created_on", nullable = false)
    private LocalDateTime createdOn;

    @PrePersist
    void onCreate() {
        this.createdOn = LocalDateTime.now();
    }
}
