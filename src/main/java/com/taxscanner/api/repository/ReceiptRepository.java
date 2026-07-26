package com.taxscanner.api.repository;

import com.taxscanner.api.entity.TsReceipt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ReceiptRepository extends JpaRepository<TsReceipt, Integer> {

    @Query("select r from TsReceipt r where r.accountId = :accountId and r.status = 'saved' " +
           "and (:cutoff is null or r.invoiceDate >= :cutoff) order by r.invoiceDate desc")
    List<TsReceipt> findByAccountIdAndOptionalCutoff(@Param("accountId") Integer accountId, @Param("cutoff") LocalDate cutoff);

    long countByStatus(String status);
}
