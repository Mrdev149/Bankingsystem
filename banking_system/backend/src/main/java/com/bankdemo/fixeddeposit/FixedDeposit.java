package com.bankdemo.fixeddeposit;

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
import java.time.LocalDate;

@Entity
@Table(name = "fixed_deposits")
@Getter
@Setter
@NoArgsConstructor
public class FixedDeposit {
    public enum Status { ACTIVE, REDEEMED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "source_account_id", nullable = false)
    private Long sourceAccountId;
    @Column(name = "created_by", nullable = false)
    private Long createdBy;
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal principal;
    @Column(name = "annual_interest_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal annualInterestRate;
    @Column(name = "term_months", nullable = false)
    private int termMonths;
    @Column(name = "opened_on", nullable = false)
    private LocalDate openedOn;
    @Column(name = "maturity_date", nullable = false)
    private LocalDate maturityDate;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.ACTIVE;
    @Column(name = "idempotency_key", nullable = false, length = 64)
    private String idempotencyKey;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "redeemed_at")
    private Instant redeemedAt;
}