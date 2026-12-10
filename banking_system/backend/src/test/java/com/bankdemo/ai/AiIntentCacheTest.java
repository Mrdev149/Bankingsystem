package com.bankdemo.ai;

import com.bankdemo.account.Account;
import com.bankdemo.ai.AiDtos.Choice;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiIntentCacheTest {
    @Test
    void normalizesQuestionsAndCachesOnlyTheIntent() {
        AiIntentCache cache = new AiIntentCache();
        Choice choice = new Choice(AiAction.SHOW_BALANCE, Account.Type.CHECKING);

        cache.put("How much money do I have?", choice);

        assertEquals(choice, cache.get("how much money do i have").orElseThrow());
        assertTrue(cache.get("show my loan status").isEmpty());
    }
}