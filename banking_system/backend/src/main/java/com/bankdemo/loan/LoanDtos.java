package com.bankdemo.loan;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public final class LoanDtos {
    private LoanDtos() { }

    public record LoanRequest(
            @NotNull Loan.Type loanType,
            @NotNull @DecimalMin("1000") @Digits(integer = 12, fraction = 2) BigDecimal principal,
            @Min(6) @Max(360) int termMonths,
            @Size(max = 200) String purpose,
            @NotNull Long disbursementAccountId) { }

    public record DecisionRequest(@NotNull Boolean approve, @Size(max = 200) String note) { }

    public record LoanDto(Long id, Long applicantId, String applicantName, Loan.Type loanType,
                          BigDecimal principal, int termMonths, BigDecimal interestRate,
                          BigDecimal monthlyPayment, String purpose, Long disbursementAccountId,
                          Loan.Status status, Instant createdAt, Instant decidedAt, String decisionNote) {
        public static LoanDto from(Loan loan, String applicantName) {
            return new LoanDto(loan.getId(), loan.getApplicantId(), applicantName, loan.getLoanType(),
                    loan.getPrincipal(), loan.getTermMonths(), loan.getInterestRate(), loan.getMonthlyPayment(),
                    loan.getPurpose(), loan.getDisbursementAccountId(), loan.getStatus(), loan.getCreatedAt(),
                    loan.getDecidedAt(), loan.getDecisionNote());
        }
    }
}