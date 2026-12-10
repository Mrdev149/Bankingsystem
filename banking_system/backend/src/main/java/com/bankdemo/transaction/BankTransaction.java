package com.bankdemo.transaction;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transactions")
@Getter
@Setter
@NoArgsConstructor
public class BankTransaction {
    public enum Type { TRANSFER, DEPOSIT, WITHDRAWAL, LOAN_DISBURSEMENT, FIXED_DEPOSIT_PLACEMENT, FIXED_DEPOSIT_MATURITY }
    public enum Status { COMPLETED, REVERSED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String reference = UUID.randomUUID().toString();
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Type type;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.COMPLETED;
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;
    @Column(nullable = false)
    private String currency = "INR";
    private Long fromAccountId;
    private Long toAccountId;
    @Column(nullable = false)
    private Long initiatedBy;
    @Column(nullable = false)
    private String idempotencyKey;
    private String description;
    private Instant createdAt = Instant.now();
}