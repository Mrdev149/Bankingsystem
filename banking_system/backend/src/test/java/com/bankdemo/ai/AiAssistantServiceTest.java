package com.bankdemo.ai;

import com.bankdemo.account.Account;
import com.bankdemo.account.AccountDtos.AccountDto;
import com.bankdemo.account.AccountService;
import com.bankdemo.ai.AiDtos.Choice;
import com.bankdemo.common.AuthUser;
import com.bankdemo.common.Role;
import com.bankdemo.loan.LoanService;
import com.bankdemo.notification.NotificationService;
import com.bankdemo.staff.StaffService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AiAssistantServiceTest {
    @Test
    void guestCannotReadBalanceOrReachAccountService() {
        AccountService accounts = mock(AccountService.class);
        GeminiClient gemini = mock(GeminiClient.class);
        AiAssistantService assistant = assistant(accounts, gemini, mock(LoanService.class),
                mock(NotificationService.class), mock(StaffService.class));

        var response = assistant.handle(null, "what is my balance?");

        assertEquals("GUEST", response.role());
        assertEquals("Please log in first. I can't show private information to guests.", response.reply());
        verifyNoInteractions(accounts, gemini);
    }

    @Test
    void customerGetsFreshBalanceFromAccountService() {
        AccountService accounts = mock(AccountService.class);
        GeminiClient gemini = mock(GeminiClient.class);
        AuthUser customer = new AuthUser(8L, "customer", Role.CUSTOMER);
        when(accounts.mine(customer)).thenReturn(List.of(new AccountDto(3L, 8L, "123456789012",
                Account.Type.SAVINGS, new BigDecimal("1250"), Account.Status.ACTIVE, Instant.now())));
        AiAssistantService assistant = assistant(accounts, gemini, mock(LoanService.class),
                mock(NotificationService.class), mock(StaffService.class));

        var response = assistant.handle(customer, "show my savings balance");

        assertEquals("SAVINGS ending 9012: INR 1250.00", response.reply());
        assertNull(response.navigateTo());
        verify(accounts).mine(customer);
        verifyNoInteractions(gemini);
    }

    @Test
    void masksPersonalDetailsBeforeGeminiAndReusesCachedIntent() {
        GeminiClient gemini = mock(GeminiClient.class);
        when(gemini.choose("please inspect [email] number [number]"))
                .thenReturn(Optional.of(new Choice(AiAction.UNKNOWN, null)));
        AiAssistantService assistant = assistant(mock(AccountService.class), gemini, mock(LoanService.class),
                mock(NotificationService.class), mock(StaffService.class));
        AuthUser customer = new AuthUser(8L, "customer", Role.CUSTOMER);

        assistant.handle(customer, "please inspect test@example.com number 123456789012");
        assistant.handle(customer, "PLEASE INSPECT TEST@example.com NUMBER 123456789012");

        verify(gemini, times(1)).choose("please inspect [email] number [number]");
    }

    @Test
    void sendsMoreThanTenDistinctUncachedRequestsToGeminiForOneUser() {
        GeminiClient gemini = mock(GeminiClient.class);
        when(gemini.choose(anyString())).thenReturn(Optional.empty());
        AiAssistantService assistant = assistant(mock(AccountService.class), gemini, mock(LoanService.class),
                mock(NotificationService.class), mock(StaffService.class));
        AuthUser customer = new AuthUser(8L, "customer", Role.CUSTOMER);

        for (String request : List.of("unclear alpha", "unclear bravo", "unclear charlie", "unclear delta",
                "unclear echo", "unclear foxtrot", "unclear golf", "unclear hotel", "unclear india",
                "unclear juliet", "unclear kilo")) {
            assistant.handle(customer, request);
        }

        verify(gemini, times(11)).choose(anyString());
    }

    @Test
    void unexpectedGeminiFailureReturnsSafeFallback() {
        GeminiClient gemini = mock(GeminiClient.class);
        when(gemini.choose("unclear request")).thenThrow(new IllegalStateException("provider internal detail"));
        AiAssistantService assistant = assistant(mock(AccountService.class), gemini, mock(LoanService.class),
                mock(NotificationService.class), mock(StaffService.class));

        var response = assistant.handle(new AuthUser(8L, "customer", Role.CUSTOMER), "unclear request");

        assertEquals("The AI assistant is temporarily unavailable. Please try again later or use the menu.",
                response.reply());
        assertFalse(response.reply().contains("provider internal detail"));
    }

    @Test
    void quotaFailureReturnsSafeFallbackWithoutCallingBankingServices() {
        GeminiClient gemini = mock(GeminiClient.class);
        when(gemini.choose("unclear request"))
                .thenThrow(new GeminiException(GeminiException.Failure.QUOTA_EXHAUSTED));
        AccountService accounts = mock(AccountService.class);
        AiAssistantService assistant = assistant(accounts, gemini, mock(LoanService.class),
                mock(NotificationService.class), mock(StaffService.class));

        var response = assistant.handle(new AuthUser(8L, "customer", Role.CUSTOMER), "unclear request");

        assertEquals("The AI assistant is temporarily unavailable. Please try again later or use the menu.",
                response.reply());
        verifyNoInteractions(accounts);
    }

    private AiAssistantService assistant(AccountService accounts, GeminiClient gemini, LoanService loans,
                                         NotificationService notifications, StaffService staff) {
        return new AiAssistantService(new KeywordRouter(), gemini, new AiIntentCache(),
                accounts, loans, notifications, staff);
    }
}