package com.bankdemo.ai;

import com.bankdemo.account.Account;
import com.bankdemo.account.AccountDtos.AccountDto;
import com.bankdemo.account.AccountService;
import com.bankdemo.auth.AuthService;
import com.bankdemo.common.AuthUser;
import com.bankdemo.common.Role;
import com.bankdemo.fixeddeposit.FixedDepositService;
import com.bankdemo.loan.LoanService;
import com.bankdemo.notification.NotificationService;
import com.bankdemo.staff.StaffService;
import com.bankdemo.transaction.BankTransaction;
import com.bankdemo.transaction.HistoryItem;
import com.bankdemo.transaction.LedgerEntry;
import com.bankdemo.transaction.TransactionService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GeminiToolExecutorTest {
    private static final ObjectMapper MAPPER = new ObjectMapper().registerModule(new JavaTimeModule());
    private static final AuthUser CUSTOMER = new AuthUser(8L, "customer", Role.CUSTOMER);
    private static final AuthUser MANAGER = new AuthUser(9L, "manager", Role.MANAGER);

    @Test
    void deniesGuestAndDoesNotCallBankingService() {
        AccountService accounts = mock(AccountService.class);
        GeminiToolExecutor executor = executor(accounts);

        GeminiToolExecutor.Result result = executor.execute(null, call("getAccountBalance", Map.of()));

        assertEquals("UNAUTHORIZED", result.response().path("error").asText());
        verifyNoInteractions(accounts);
    }

    @Test
    void rejectsUnknownArgumentsInsteadOfTrustingModelSuppliedCustomerId() {
        AccountService accounts = mock(AccountService.class);
        GeminiToolExecutor executor = executor(accounts);

        GeminiToolExecutor.Result result = executor.execute(CUSTOMER,
                call("getAccountBalance", Map.of("userId", 999L)));

        assertEquals("INVALID_ARGUMENTS", result.response().path("error").asText());
        verifyNoInteractions(accounts);
    }

    @Test
    void usesJwtPrincipalAndReturnsOnlyMaskedAccountDetails() {
        AccountService accounts = mock(AccountService.class);
        when(accounts.mine(CUSTOMER)).thenReturn(List.of(new AccountDto(3L, 8L, "123456789012",
                Account.Type.SAVINGS, new BigDecimal("1250.00"), Account.Status.ACTIVE, Instant.now())));
        GeminiToolExecutor executor = executor(accounts);

        GeminiToolExecutor.Result result = executor.execute(CUSTOMER, call("getAccountBalance", Map.of()));
        String resultJson = result.response().toString();

        assertTrue(result.response().path("accounts").get(0).path("balance").decimalValue()
                .compareTo(new BigDecimal("1250.00")) == 0);
        assertFalse(resultJson.contains("123456789012"));
        assertFalse(resultJson.contains("ownerId"));
        verify(accounts).mine(CUSTOMER);
    }

    @Test
    void returnsSafeServiceErrorWhenBankingServiceFails() {
        AccountService accounts = mock(AccountService.class);
        when(accounts.mine(CUSTOMER)).thenThrow(new IllegalStateException("database credential detail"));
        GeminiToolExecutor executor = executor(accounts);

        GeminiToolExecutor.Result result = executor.execute(CUSTOMER, call("getAccountBalance", Map.of()));

        assertEquals("SERVICE_UNAVAILABLE", result.response().path("error").asText());
        assertFalse(result.response().toString().contains("database credential detail"));
    }

    @Test
    void retrievesOnlyRequestedMonthAndMasksTransactionDescription() {
        AccountService accounts = mock(AccountService.class);
        TransactionService transactions = mock(TransactionService.class);
        ZoneId bankTimeZone = ZoneId.of("Asia/Kolkata");
        Instant from = YearMonth.of(2026, 11).atDay(1).atStartOfDay(bankTimeZone).toInstant();
        Instant to = YearMonth.of(2026, 12).atDay(1).atStartOfDay(bankTimeZone).toInstant();
        when(accounts.mine(CUSTOMER)).thenReturn(List.of(new AccountDto(3L, 8L, "123456789012",
                Account.Type.SAVINGS, new BigDecimal("1250.00"), Account.Status.ACTIVE, Instant.now())));
        when(transactions.history(CUSTOMER, 3L, from, to, 20)).thenReturn(List.of(new HistoryItem("ref-1",
                BankTransaction.Type.TRANSFER, BankTransaction.Status.COMPLETED, LedgerEntry.Direction.DEBIT,
                new BigDecimal("100.00"), new BigDecimal("1150.00"),
                "payment to test@example.com account 123456789012", from.plusSeconds(60))));
        GeminiToolExecutor executor = executor(accounts, transactions);

        GeminiToolExecutor.Result result = executor.execute(CUSTOMER, call("getTransactionHistory",
                Map.of("month", "2026-11", "limit", 20)));

        assertEquals("2026-11", result.response().path("month").asText());
        assertEquals(1, result.response().path("transactions").size());
        assertFalse(result.response().toString().contains("test@example.com"));
        assertFalse(result.response().toString().contains("123456789012"));
        verify(transactions).history(CUSTOMER, 3L, from, to, 20);
    }

    @Test
    void rejectsMissingAndOutOfRangeArguments() {
        GeminiToolExecutor executor = executor(mock(AccountService.class));

        GeminiToolExecutor.Result missing = executor.execute(null, call("calculateEMI", Map.of("principal", 5000)));
        GeminiToolExecutor.Result range = executor.execute(null, call("calculateEMI",
                Map.of("principal", 5000, "termMonths", 361, "loanType", "CAR")));

        assertEquals("INVALID_ARGUMENTS", missing.response().path("error").asText());
        assertEquals("INVALID_ARGUMENTS", range.response().path("error").asText());
    }

    @Test
    void filtersDeclarationsByAuthenticatedRole() {
        GeminiToolRegistry registry = registry(mock(AccountService.class));
        List<String> customerTools = registry.declarationsFor(CUSTOMER).stream()
                .map(declaration -> (String) declaration.get("name")).toList();
        List<String> managerTools = registry.declarationsFor(MANAGER).stream()
                .map(declaration -> (String) declaration.get("name")).toList();

        assertTrue(customerTools.contains("getAccountBalance"));
        assertTrue(customerTools.contains("getMyFixedDeposits"));
        assertTrue(customerTools.contains("openFixedDepositsPage"));
        assertFalse(customerTools.contains("lookupAccount"));
        assertFalse(customerTools.contains("getPendingLoans"));
        assertFalse(managerTools.contains("lookupAccount"));
        assertTrue(managerTools.contains("getPendingLoans"));
    }

    @Test
    void keepsStaffAccountLookupLocalAndDoesNotExposeItAsAGeminiTool() {
        AccountService accounts = mock(AccountService.class);
        when(accounts.lookup("123456789012")).thenReturn(new AccountDto(3L, 8L, "123456789012",
                Account.Type.SAVINGS, new BigDecimal("1250.00"), Account.Status.ACTIVE, Instant.now()));
        GeminiToolExecutor executor = executor(accounts);

        GeminiToolExecutor.Result modelCall = executor.execute(MANAGER,
                call("lookupAccount", Map.of("accountNumber", "123456789012")));
        GeminiToolExecutor.Result localCall = executor.executeLocal(MANAGER, "lookupAccount",
                Map.of("accountNumber", "123456789012"));

        assertEquals("UNAVAILABLE", modelCall.response().path("error").asText());
        assertEquals("9012", localCall.response().path("accountEnding").asText());
        assertFalse(localCall.response().toString().contains("123456789012"));
        verify(accounts).lookup("123456789012");
    }

    private GeminiToolExecutor executor(AccountService accounts) {
        return executor(accounts, mock(TransactionService.class));
    }

    private GeminiToolExecutor executor(AccountService accounts, TransactionService transactions) {
        return new GeminiToolExecutor(registry(accounts, transactions));
    }

    private GeminiToolRegistry registry(AccountService accounts) {
        return registry(accounts, mock(TransactionService.class));
    }

    private GeminiToolRegistry registry(AccountService accounts, TransactionService transactions) {
        BankingTools tools = new BankingTools(accounts, transactions, mock(LoanService.class),
                mock(FixedDepositService.class), mock(AuthService.class), mock(NotificationService.class),
                mock(StaffService.class), new AiDataMasker());
        return new GeminiToolRegistry(tools, MAPPER);
    }

    private GeminiClient.FunctionCall call(String name, Map<String, Object> arguments) {
        JsonNode args = MAPPER.valueToTree(arguments);
        return new GeminiClient.FunctionCall(name, args, "test-call");
    }
}