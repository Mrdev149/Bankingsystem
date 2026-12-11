package com.bankdemo.fixeddeposit;

import com.bankdemo.account.Account;
import com.bankdemo.account.AccountRepository;
import com.bankdemo.audit.AuditService;
import com.bankdemo.common.ApiException;
import com.bankdemo.common.AuthUser;
import com.bankdemo.common.Role;
import com.bankdemo.fixeddeposit.FixedDepositDtos.OpenRequest;
import com.bankdemo.notification.NotificationService;
import com.bankdemo.transaction.TransactionService;
import com.bankdemo.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FixedDepositServiceTest {
    private static final AuthUser CUSTOMER = new AuthUser(8L, "customer", Role.CUSTOMER);
    private final FixedDepositRepository deposits = mock(FixedDepositRepository.class);
    private final AccountRepository accounts = mock(AccountRepository.class);
    private final TransactionService transactions = mock(TransactionService.class);
    private final AuditService audit = mock(AuditService.class);
    private final NotificationService notifications = mock(NotificationService.class);
    private final FixedDepositService service = new FixedDepositService(deposits, accounts, transactions, audit,
            notifications);
    private Account account;

    @BeforeEach
    void setUp() {
        User owner = new User();
        owner.setId(CUSTOMER.id());
        account = new Account();
        account.setId(3L);
        account.setOwner(owner);
        account.setStatus(Account.Status.ACTIVE);
        account.setBalance(new BigDecimal("200000.00"));
    }

    @Test
    void opensDepositDebitingOwnedAccountAndCalculatesSimpleInterest() {
        when(deposits.findByCreatedByAndIdempotencyKey(CUSTOMER.id(), "request-key"))
                .thenReturn(Optional.empty());
        when(accounts.findById(3L)).thenReturn(Optional.of(account));
        when(deposits.save(any())).thenAnswer(invocation -> {
            FixedDeposit deposit = invocation.getArgument(0);
            deposit.setId(42L);
            return deposit;
        });

        var result = service.open(CUSTOMER, new OpenRequest(3L, new BigDecimal("100000.00"), 12, "request-key"));

        assertEquals(new BigDecimal("6500.00"), result.interestAmount());
        assertEquals(new BigDecimal("106500.00"), result.maturityAmount());
        assertEquals("ACTIVE", result.status());
        assertEquals(LocalDate.now(ZoneId.of("Asia/Kolkata")).plusMonths(12), result.maturityDate());
        verify(transactions).fixedDepositPlacement(eq(CUSTOMER), eq(3L), eq(new BigDecimal("100000.00")),
                argThat(key -> key.startsWith("fd-open-") && key.length() == 64));
        verify(audit).log("customer", "FIXED_DEPOSIT_OPENED", "FixedDeposit", "42", "100000.00 INR for 12 months");
    }

    @Test
    void rejectsAnotherCustomersSourceAccount() {
        User other = new User();
        other.setId(99L);
        account.setOwner(other);
        when(accounts.findById(3L)).thenReturn(Optional.of(account));

        assertThrows(ApiException.class, () -> service.open(CUSTOMER,
                new OpenRequest(3L, new BigDecimal("1000.00"), 6, "request-key")));

        verify(deposits, never()).save(any());
        verify(transactions, never()).fixedDepositPlacement(any(), any(), any(), any());
    }

    @Test
    void returnsSameDepositForRetryButRejectsReusedKeyWithDifferentTerms() {
        FixedDeposit existing = new FixedDeposit();
        existing.setId(41L);
        existing.setCreatedBy(CUSTOMER.id());
        existing.setSourceAccountId(3L);
        existing.setPrincipal(new BigDecimal("1000.00"));
        existing.setAnnualInterestRate(FixedDepositService.ANNUAL_INTEREST_RATE);
        existing.setTermMonths(6);
        existing.setOpenedOn(LocalDate.now(ZoneId.of("Asia/Kolkata")));
        existing.setMaturityDate(existing.getOpenedOn().plusMonths(6));
        existing.setIdempotencyKey("retry-key");
        when(deposits.findByCreatedByAndIdempotencyKey(CUSTOMER.id(), "retry-key"))
                .thenReturn(Optional.of(existing));

        var result = service.open(CUSTOMER, new OpenRequest(3L, new BigDecimal("1000.00"), 6, "retry-key"));

        assertEquals(41L, result.id());
        verify(transactions, never()).fixedDepositPlacement(any(), any(), any(), any());
        assertThrows(ApiException.class, () -> service.open(CUSTOMER,
                new OpenRequest(3L, new BigDecimal("2000.00"), 6, "retry-key")));
    }

    @Test
    void redemptionIsBlockedBeforeMaturityAndCreditsPayoutAfterMaturity() {
        FixedDeposit deposit = new FixedDeposit();
        deposit.setId(22L);
        deposit.setCreatedBy(CUSTOMER.id());
        deposit.setSourceAccountId(3L);
        deposit.setPrincipal(new BigDecimal("100000.00"));
        deposit.setAnnualInterestRate(FixedDepositService.ANNUAL_INTEREST_RATE);
        deposit.setTermMonths(6);
        deposit.setOpenedOn(LocalDate.now(ZoneId.of("Asia/Kolkata")).minusMonths(6));
        deposit.setMaturityDate(LocalDate.now(ZoneId.of("Asia/Kolkata")).plusDays(1));
        when(deposits.findForUpdate(22L)).thenReturn(Optional.of(deposit));

        assertThrows(ApiException.class, () -> service.redeem(CUSTOMER, 22L));
        verify(transactions, never()).fixedDepositPayout(any(), any(), any(), any());

        deposit.setMaturityDate(LocalDate.now(ZoneId.of("Asia/Kolkata")).minusDays(1));
        var redeemed = service.redeem(CUSTOMER, 22L);

        assertEquals("REDEEMED", redeemed.status());
        assertEquals(new BigDecimal("103250.00"), redeemed.maturityAmount());
        verify(transactions).fixedDepositPayout(CUSTOMER, 3L, new BigDecimal("103250.00"), 22L);
    }

    @Test
    void calculatesSimpleInterestAndRoundsToCents() {
        assertEquals(new BigDecimal("1037.92"), FixedDepositService.maturityAmount(
                new BigDecimal("1000.00"), new BigDecimal("6.50"), 7));
    }
}