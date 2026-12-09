package com.bankdemo.loan;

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

@Entity
@Table(name = "loans")
@Getter
@Setter
@NoArgsConstructor
public class Loan {
    public enum Type {
        HOME("8.50"), CAR("9.50"), PERSONAL("12.00"), EDUCATION("9.00");

        private final BigDecimal annualRate;

        Type(String rate) {
            this.annualRate = new BigDecimal(rate);
        }

        public BigDecimal getAnnualRate() {
            return annualRate;
        }
    }

    public enum Status { PENDING, APPROVED, REJECTED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long applicantId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Type loanType;
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal principal;
    @Column(nullable = false)
    private int termMonths;
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal interestRate;
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal monthlyPayment;
    private String purpose;
    @Column(nullable = false)
    private Long disbursementAccountId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.PENDING;
    private Long decidedBy;
    private Instant decidedAt;
    private String decisionNote;
    private Instant createdAt = Instant.now();
}