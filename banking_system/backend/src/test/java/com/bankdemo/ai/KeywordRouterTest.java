package com.bankdemo.ai;

import com.bankdemo.account.Account;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeywordRouterTest {
    private final KeywordRouter router = new KeywordRouter();

    @Test
    void routesSpecificActionsAndAccountTypesWithoutGemini() {
        var emi = router.route("What is my installment?").orElseThrow();
        var rates = router.route("loan interest rate").orElseThrow();
        var account = router.route("show my savings balance").orElseThrow();

        assertEquals(AiAction.SHOW_EMI, emi.action());
        assertEquals(AiAction.LOAN_RATES, rates.action());
        assertEquals(AiAction.SHOW_BALANCE, account.action());
        assertEquals(Account.Type.SAVINGS, account.accountType());
        assertTrue(router.route("what is this about?").isEmpty());
    }
}