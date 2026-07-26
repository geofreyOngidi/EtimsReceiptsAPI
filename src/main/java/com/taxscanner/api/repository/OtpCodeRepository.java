package com.taxscanner.api.repository;

import com.taxscanner.api.entity.TsOtpCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface OtpCodeRepository extends JpaRepository<TsOtpCode, Integer> {

    @Query("select o from TsOtpCode o where o.phoneNumber = :phone and o.consumed = false and o.expiresOn >= :now order by o.createdOn desc")
    List<TsOtpCode> findActiveCodes(@Param("phone") String phone, @Param("now") LocalDateTime now);

    @Modifying
    @Query("update TsOtpCode o set o.consumed = true where o.phoneNumber = :phone and o.consumed = false")
    void invalidateAllForPhone(@Param("phone") String phone);

    @Modifying
    @Query("delete from TsOtpCode o where o.expiresOn < :cutoff")
    int deleteExpiredBefore(@Param("cutoff") LocalDateTime cutoff);
}
