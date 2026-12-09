package com.bankdemo.transaction;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

public interface BankTransactionRepository extends JpaRepository<BankTransaction, Long> {
    Optional<BankTransaction> findByInitiatedByAndIdempotencyKey(Long initiatedBy, String idempotencyKey);
    long countByInitiatedByAndCreatedAtAfter(Long initiatedBy, Instant after);
}