package com.bankdemo.fixeddeposit;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class FixedDepositDtos {
    private FixedDepositDtos() { }

    public record OpenRequest(
            @NotNull Long sourceAccountId,
            @NotNull @DecimalMin("1000.00") @Digits(integer = 12, fraction = 2) BigDecimal principal,
            @Min(6) @Max(60) int termMonths,
            @NotBlank @Size(max = 64) String idempotencyKey) { }

    public record FixedDepositDto(Long id, Long sourceAccountId, BigDecimal principal, BigDecimal annualInterestRate,
                                  int termMonths, LocalDate openedOn, LocalDate maturityDate, BigDecimal interestAmount,
                                  BigDecimal maturityAmount, String status, Instant createdAt, Instant redeemedAt) { }
}