package com.taxscanner.api.repository;

import com.taxscanner.api.entity.TsReceiptItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReceiptItemRepository extends JpaRepository<TsReceiptItem, Integer> {

    List<TsReceiptItem> findByReceiptId(Integer receiptId);

    void deleteByReceiptId(Integer receiptId);
}
