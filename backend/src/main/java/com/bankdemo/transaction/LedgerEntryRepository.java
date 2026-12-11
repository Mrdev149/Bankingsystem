package com.bankdemo.transaction;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {
    @Query("""
            select new com.bankdemo.transaction.HistoryItem(
                t.reference, t.type, t.status, e.direction, e.amount, e.balanceAfter, t.description, e.createdAt)
            from LedgerEntry e join BankTransaction t on t.id = e.transactionId
            where e.accountId = :accountId
            order by e.id desc
            """)
    List<HistoryItem> history(@Param("accountId") Long accountId, Pageable pageable);

    @Query("""
            select new com.bankdemo.transaction.HistoryItem(
                t.reference, t.type, t.status, e.direction, e.amount, e.balanceAfter, t.description, e.createdAt)
            from LedgerEntry e join BankTransaction t on t.id = e.transactionId
            where e.accountId = :accountId and e.createdAt >= :fromInclusive and e.createdAt < :toExclusive
            order by e.id desc
            """)
    List<HistoryItem> historyBetween(@Param("accountId") Long accountId,
                                     @Param("fromInclusive") Instant fromInclusive,
                                     @Param("toExclusive") Instant toExclusive, Pageable pageable);
}