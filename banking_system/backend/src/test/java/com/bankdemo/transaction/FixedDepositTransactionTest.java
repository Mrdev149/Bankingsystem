package com.bankdemo.transaction;

import com.bankdemo.account.Account;
import com.bankdemo.account.AccountRepository;
import com.bankdemo.audit.AuditService;
import com.bankdemo.common.ApiException;
import com.bankdemo.common.AuthUser;
import com.bankdemo.common.Role;
import com.bankdemo.notification.NotificationService;
import com.bankdemo.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FixedDepositTransactionTest {
    private static final AuthUser CUSTOMER = new AuthUser(8L, "customer", Role.CUSTOMER);
    private final AccountRepository accounts = mock(AccountRepository.class);
    private final BankTransactionRepository transactions = mock(BankTransactionRepository.class);
    private final LedgerEntryRepository ledger = mock(LedgerEntryRepository.class);
    private final FraudCheckService fraud = mock(FraudCheckService.class);
    private final NotificationService notifications = mock(NotificationService.class);
    private final AuditService audit = mock(AuditService.class);
    private final TransactionService service = new TransactionService(accounts, transactions, ledger, fraud,
            notifications, audit);
    private Account account;

    @BeforeEach
    void setUp() {
        User owner = new User();
        owner.setId(CUSTOMER.id());
        account = new Account();
        account.setId(3L);
        account.setOwner(owner);
        account.setType(Account.Type.SAVINGS);
        account.setStatus(Account.Status.ACTIVE);
        when(accounts.lockAllByIdIn(any())).thenReturn(List.of(account));
        when(transactions.findByInitiatedByAndIdempotencyKey(CUSTOMER.id(), "fd-open-42"))
                .thenReturn(Optional.empty());
        when(transactions.findByInitiatedByAndIdempotencyKey(CUSTOMER.id(), "fd-maturity-42"))
                .thenReturn(Optional.empty());
    }

    @Test
    void placementDebitsTheAccountAndRecordsTheFixedDepositTransaction() {
        account.setBalance(new BigDecimal("5000.00"));

        service.fixedDepositPlacement(CUSTOMER, 3L, new BigDecimal("1000.00"), "fd-open-42");

        assertEquals(new BigDecimal("4000.00"), account.getBalance());
        verify(fraud).check(CUSTOMER, new BigDecimal("1000.00"));
        verify(transactions).save(org.mockito.ArgumentMatchers.argThat(transaction ->
                transaction.getType() == BankTransaction.Type.FIXED_DEPOSIT_PLACEMENT
                        && transaction.getFromAccountId().equals(3L)));
        verify(ledger).save(org.mockito.ArgumentMatchers.argThat(entry ->
                entry.getDirection() == LedgerEntry.Direction.DEBIT
                        && entry.getBalanceAfter().compareTo(new BigDecimal("4000.00")) == 0));
    }

    @Test
    void maturityPayoutCreditsAccountAndIsIdempotent() {
        account.setBalance(new BigDecimal("5000.00"));
        BankTransaction existing = new BankTransaction();
        existing.setType(BankTransaction.Type.FIXED_DEPOSIT_MATURITY);
        existing.setToAccountId(3L);
        existing.setAmount(new BigDecimal("1065.00"));
        when(transactions.findByInitiatedByAndIdempotencyKey(CUSTOMER.id(), "fd-maturity-42"))
                .thenReturn(Optional.empty(), Optional.of(existing));

        service.fixedDepositPayout(CUSTOMER, 3L, new BigDecimal("1065.00"), 42L);
        service.fixedDepositPayout(CUSTOMER, 3L, new BigDecimal("1065.00"), 42L);

        assertEquals(new BigDecimal("6065.00"), account.getBalance());
        verify(transactions, org.mockito.Mockito.times(1)).save(org.mockito.ArgumentMatchers.argThat(transaction ->
                transaction.getType() == BankTransaction.Type.FIXED_DEPOSIT_MATURITY
                        && transaction.getToAccountId().equals(3L)));
        verify(ledger, org.mockito.Mockito.times(1)).save(org.mockito.ArgumentMatchers.argThat(entry ->
                entry.getDirection() == LedgerEntry.Direction.CREDIT
                        && entry.getBalanceAfter().compareTo(new BigDecimal("6065.00")) == 0));
    }

    @Test
    void placementRejectsIdempotencyKeyCollisionInsteadOfSkippingTheDebit() {
        BankTransaction existing = new BankTransaction();
        existing.setType(BankTransaction.Type.WITHDRAWAL);
        existing.setFromAccountId(3L);
        existing.setAmount(new BigDecimal("1000.00"));
        when(transactions.findByInitiatedByAndIdempotencyKey(CUSTOMER.id(), "fd-open-42"))
                .thenReturn(Optional.of(existing));

        assertThrows(ApiException.class, () -> service.fixedDepositPlacement(CUSTOMER, 3L,
                new BigDecimal("1000.00"), "fd-open-42"));

        verify(accounts, never()).lockAllByIdIn(any());
        verify(transactions, never()).save(any());
    }
}