package com.taxscanner.api.repository;

import com.taxscanner.api.entity.TsUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

public interface UserRepository extends JpaRepository<TsUser, Integer> {

    Optional<TsUser> findByPhoneNumber(String phoneNumber);

    boolean existsByPhoneNumber(String phoneNumber);

    long countByCreatedOnGreaterThanEqual(LocalDateTime since);
}
