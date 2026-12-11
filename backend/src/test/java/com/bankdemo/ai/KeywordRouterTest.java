package com.bankdemo.ai;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeywordRouterTest {
    private final KeywordRouter router = new KeywordRouter();

    @Test
    void onlyShortCircuitsStaticHelpAndLoanRates() {
        var help = router.route("help").orElseThrow();
        var rates = router.route("loan interest rate").orElseThrow();

        assertEquals(AiAction.HELP, help.action());
        assertEquals(AiAction.LOAN_RATES, rates.action());
        assertTrue(router.route("show my savings balance").isEmpty());
        assertTrue(router.route("what did I spend last month?").isEmpty());
        assertTrue(router.route("what is this about?").isEmpty());
    }
}