package com.bankdemo.transaction;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public final class TransactionDtos {
    private TransactionDtos() { }

    public record TransferRequest(
            @NotNull Long fromAccountId,
            @NotBlank String toAccountNumber,
            @NotNull @DecimalMin("0.01") @Digits(integer = 15, fraction = 2) BigDecimal amount,
            @Size(max = 200) String description,
            @NotBlank @Size(max = 64) String idempotencyKey) { }

    public record CashRequest(
            @NotNull Long accountId,
            @NotNull @DecimalMin("0.01") @Digits(integer = 15, fraction = 2) BigDecimal amount,
            @Size(max = 200) String description,
            @NotBlank @Size(max = 64) String idempotencyKey) { }

    public record TransactionDto(String reference, BankTransaction.Type type, BankTransaction.Status status,
                                 BigDecimal amount, String currency, Long fromAccountId, Long toAccountId,
                                 String description, Instant createdAt) {
        public static TransactionDto from(BankTransaction transaction) {
            return new TransactionDto(transaction.getReference(), transaction.getType(), transaction.getStatus(),
                    transaction.getAmount(), transaction.getCurrency(), transaction.getFromAccountId(),
                    transaction.getToAccountId(), transaction.getDescription(), transaction.getCreatedAt());
        }
    }
}