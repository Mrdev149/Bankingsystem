package com.bankdemo.account;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;

public final class AccountDtos {
    private AccountDtos() { }

    public record OpenAccountRequest(@NotNull Account.Type type) { }

    public record AccountDto(Long id, Long ownerId, String accountNumber, Account.Type type,
                             BigDecimal balance, Account.Status status, Instant createdAt) {
        public static AccountDto from(Account account) {
            return new AccountDto(account.getId(), account.getOwner().getId(), account.getAccountNumber(),
                    account.getType(), account.getBalance(), account.getStatus(), account.getCreatedAt());
        }
    }
}