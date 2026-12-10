package com.bankdemo.fixeddeposit;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FixedDepositRepository extends JpaRepository<FixedDeposit, Long> {
    List<FixedDeposit> findByCreatedByOrderByIdDesc(Long createdBy);
    Optional<FixedDeposit> findByCreatedByAndIdempotencyKey(Long createdBy, String idempotencyKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from FixedDeposit d where d.id = :id")
    Optional<FixedDeposit> findForUpdate(@Param("id") Long id);
}