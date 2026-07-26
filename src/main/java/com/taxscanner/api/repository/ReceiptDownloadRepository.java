package com.taxscanner.api.repository;

import com.taxscanner.api.entity.TsReceiptDownload;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReceiptDownloadRepository extends JpaRepository<TsReceiptDownload, Integer> {
}
