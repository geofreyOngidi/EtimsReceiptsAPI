package com.taxscanner.api.repository;

import com.taxscanner.api.entity.TsUserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<TsUserAccount, Integer> {

    @Query("select ua from TsUserAccount ua " +
           "join fetch ua.account a " +
           "where ua.user.id = :userId " +
           "order by (case ua.role when 'owner' then 0 else 1 end), a.companyName asc")
    List<TsUserAccount> findAllByUserIdOrderByRoleAndAccountName(@Param("userId") Integer userId);

    Optional<TsUserAccount> findByUserIdAndAccountId(Integer userId, Integer accountId);

    boolean existsByUserIdAndAccountIdAndRole(Integer userId, Integer accountId, String role);

    boolean existsByUserIdAndAccountId(Integer userId, Integer accountId);

    @Query("select ua from TsUserAccount ua join fetch ua.user where ua.account.id = :accountId and ua.role = 'owner' order by ua.createdOn asc")
    List<TsUserAccount> findOwnersByAccountId(@Param("accountId") Integer accountId);

    @Query("select ua from TsUserAccount ua join fetch ua.user where ua.account.id = :accountId and ua.role = 'delegate' order by ua.createdOn asc")
    List<TsUserAccount> findDelegatesByAccountId(@Param("accountId") Integer accountId);

    long countByRole(String role);

    /** Distinct users who hold this role on at least one account — used for the admin "active owners"/"account managers" counts. */
    @Query("select count(distinct ua.user.id) from TsUserAccount ua where ua.role = :role")
    long countDistinctUsersByRole(@Param("role") String role);
}
