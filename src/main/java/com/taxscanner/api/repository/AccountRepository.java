package com.taxscanner.api.repository;

import com.taxscanner.api.entity.TsAccount;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<TsAccount, Integer> {

    Optional<TsAccount> findByKraPin(String kraPin);

    long countByCreatedOnGreaterThanEqual(LocalDateTime since);

    List<TsAccount> findAllByOrderByCreatedOnDesc(Pageable pageable);

    @org.springframework.data.jpa.repository.Query(
        "select function('date_format', a.createdOn, '%Y-%m'), count(a) " +
        "from TsAccount a where a.createdOn >= :since " +
        "group by function('date_format', a.createdOn, '%Y-%m') " +
        "order by function('date_format', a.createdOn, '%Y-%m') asc"
    )
    List<Object[]> countMonthlyRegistrationsSince(@Param("since") LocalDateTime since);
}
