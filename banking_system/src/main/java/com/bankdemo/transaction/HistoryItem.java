package com.bankdemo.transaction;

import java.math.BigDecimal;
import java.time.Instant;

public record HistoryItem(String reference, BankTransaction.Type type, BankTransaction.Status status,
                          LedgerEntry.Direction direction, BigDecimal amount, BigDecimal balanceAfter,
                          String description, Instant createdAt) { }