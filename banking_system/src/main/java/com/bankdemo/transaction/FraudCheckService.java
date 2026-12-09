package com.bankdemo.transaction;

import com.bankdemo.audit.AuditService;
import com.bankdemo.common.ApiException;
import com.bankdemo.common.AuthUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;

@Service
public class FraudCheckService {
    private final BankTransactionRepository transactions;
    private final AuditService audit;
    @Value("${app.fraud.max-single-amount}")
    private BigDecimal maxSingleAmount;
    @Value("${app.fraud.max-per-minute}")
    private int maxPerMinute;

    public FraudCheckService(BankTransactionRepository transactions, AuditService audit) {
        this.transactions = transactions;
        this.audit = audit;
    }

    public void check(AuthUser actor, BigDecimal amount) {
        if (amount.compareTo(maxSingleAmount) > 0) reject(actor, "Amount above limit: " + amount);
        long recent = transactions.countByInitiatedByAndCreatedAtAfter(actor.id(), Instant.now().minusSeconds(60));
        if (recent >= maxPerMinute) reject(actor, "Too many transactions per minute");
    }

    private void reject(AuthUser actor, String reason) {
        audit.log(actor.username(), "FRAUD_REJECTED", "Transaction", null, reason);
        throw ApiException.unprocessable("Transaction blocked by fraud check: " + reason);
    }
}