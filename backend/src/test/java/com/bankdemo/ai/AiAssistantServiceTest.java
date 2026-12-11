package com.bankdemo.ai;

import com.bankdemo.ai.AiDtos.ChatResponse;
import com.bankdemo.common.AuthUser;
import com.bankdemo.common.Role;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AiAssistantServiceTest {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final AuthUser CUSTOMER = new AuthUser(8L, "customer", Role.CUSTOMER);
    private static final AuthUser CASHIER = new AuthUser(9L, "cashier", Role.CASHIER);

    @Test
    void executesOneToolAndSendsItsResultBackBeforeFinalAnswer() {
        GeminiClient gemini = mock(GeminiClient.class);
        GeminiToolRegistry registry = mock(GeminiToolRegistry.class);
        GeminiToolExecutor executor = mock(GeminiToolExecutor.class);
        var call = new GeminiClient.FunctionCall("getAccountBalance", json(Map.of()), "call-1");
        when(gemini.generate(anyList(), anyList())).thenReturn(
                calls(call), finalAnswer("You have INR 10,00,000."));
        when(executor.execute(CUSTOMER, call)).thenReturn(new GeminiToolExecutor.Result(
                json(Map.of("totalBalance", 1_000_000, "currency", "INR")), null));
        AiAssistantService assistant = assistant(gemini, registry, executor, new ConversationContextService());

        ChatResponse response = assistant.handle(CUSTOMER, "Can I afford a car?", "11111111-1111-4111-8111-111111111111");

        assertEquals("You have INR 10,00,000.", response.reply());
        assertEquals("CUSTOMER", response.role());
        verify(executor).execute(CUSTOMER, call);
        ArgumentCaptor<List<Map<String, Object>>> contents = listCaptor();
        verify(gemini, times(2)).generate(contents.capture(), anyList());
        assertTrue(contents.getAllValues().get(1).toString().contains("functionResponse"));
        verify(registry).declarationsFor(CUSTOMER);
    }

    @Test
    void supportsMultipleToolCallsInOneTurn() {
        GeminiClient gemini = mock(GeminiClient.class);
        GeminiToolExecutor executor = mock(GeminiToolExecutor.class);
        var balance = new GeminiClient.FunctionCall("getAccountBalance", json(Map.of()), "balance-1");
        var loans = new GeminiClient.FunctionCall("getLoanDetails", json(Map.of()), "loans-1");
        when(gemini.generate(anyList(), anyList())).thenReturn(
                calls(balance, loans), finalAnswer("Here is the affordability estimate."));
        when(executor.execute(CUSTOMER, balance)).thenReturn(new GeminiToolExecutor.Result(json(Map.of("balance", 900_000)), null));
        when(executor.execute(CUSTOMER, loans)).thenReturn(new GeminiToolExecutor.Result(json(List.of()), null));
        AiAssistantService assistant = assistant(gemini, mock(GeminiToolRegistry.class), executor,
                new ConversationContextService());

        ChatResponse response = assistant.handle(CUSTOMER, "Can I afford a car considering my loans?", "22222222-2222-4222-8222-222222222222");

        assertEquals("Here is the affordability estimate.", response.reply());
        verify(executor).execute(CUSTOMER, balance);
        verify(executor).execute(CUSTOMER, loans);
    }

    @Test
    void followsUpWithStoredConversationButKeepsContextUserScoped() {
        GeminiClient gemini = mock(GeminiClient.class);
        ConversationContextService context = new ConversationContextService();
        when(gemini.generate(anyList(), anyList())).thenReturn(finalAnswer("Your balance is INR 10,00,000."),
                finalAnswer("The car leaves INR 2,00,000."));
        AiAssistantService assistant = assistant(gemini, mock(GeminiToolRegistry.class),
                mock(GeminiToolExecutor.class), context);
        String id = "33333333-3333-4333-8333-333333333333";

        assistant.handle(CUSTOMER, "What is my balance?", id);
        ChatResponse response = assistant.handle(CUSTOMER, "Can I buy a car for INR 8 lakh?", id);

        assertEquals("The car leaves INR 2,00,000.", response.reply());
        ArgumentCaptor<List<Map<String, Object>>> contents = listCaptor();
        verify(gemini, times(2)).generate(contents.capture(), anyList());
        assertEquals(3, contents.getAllValues().get(1).size());
        assertEquals(0, context.history(new AuthUser(9L, "other", Role.CUSTOMER), id).size());
    }

    @Test
    void returnsGeneratedNaturalLanguageWhenNoToolIsNeeded() {
        GeminiClient gemini = mock(GeminiClient.class);
        when(gemini.generate(anyList(), anyList())).thenReturn(finalAnswer("Good morning!"));
        AiAssistantService assistant = assistant(gemini, mock(GeminiToolRegistry.class),
                mock(GeminiToolExecutor.class), new ConversationContextService());

        assertEquals("Good morning!", assistant.handle(CUSTOMER, "Good morning", "44444444-4444-4444-8444-444444444444").reply());
    }

    @Test
    void masksSensitiveDetailsBeforeSendingCurrentMessageToGemini() {
        GeminiClient gemini = mock(GeminiClient.class);
        when(gemini.generate(anyList(), anyList())).thenReturn(finalAnswer("I can help with that."));
        AiAssistantService assistant = assistant(gemini, mock(GeminiToolRegistry.class),
                mock(GeminiToolExecutor.class), new ConversationContextService());

        assistant.handle(CUSTOMER, "Use test@example.com and account 123456789012", "55555555-5555-4555-8555-555555555555");

        ArgumentCaptor<List<Map<String, Object>>> contents = listCaptor();
        verify(gemini).generate(contents.capture(), anyList());
        String sent = contents.getValue().toString();
        assertTrue(sent.contains("[email]"));
        assertTrue(sent.contains("[private number]"));
        assertTrue(!sent.contains("test@example.com"));
    }

    @Test
    void masksVeryLongIdentifiersWithoutMaskingLargeCurrencyAmounts() {
        AiDataMasker masker = new AiDataMasker();

        String masked = masker.mask("Price INR 1234567890; account 12345678901234567890");

        assertEquals("Price INR 1234567890; account [private number]", masked);
    }

    @Test
    void staffAccountLookupIsHandledLocallyWithoutSendingAccountNumberToGemini() {
        GeminiClient gemini = mock(GeminiClient.class);
        GeminiToolExecutor executor = mock(GeminiToolExecutor.class);
        when(executor.executeLocal(CASHIER, "lookupAccount", Map.of("accountNumber", "123456789012")))
                .thenReturn(new GeminiToolExecutor.Result(json(Map.of(
                        "accountEnding", "9012", "type", "SAVINGS", "status", "ACTIVE")), null));
        AiAssistantService assistant = assistant(gemini, mock(GeminiToolRegistry.class), executor,
                new ConversationContextService());

        ChatResponse response = assistant.handle(CASHIER, "Look up account 123456789012", "88888888-8888-4888-8888-888888888888");

        assertTrue(response.reply().contains("Account ending 9012"));
        verify(executor).executeLocal(CASHIER, "lookupAccount", Map.of("accountNumber", "123456789012"));
        verifyNoInteractions(gemini);
    }

    @Test
    void quotaFailureReturnsSafeFallback() {
        GeminiClient gemini = mock(GeminiClient.class);
        when(gemini.generate(anyList(), anyList()))
                .thenThrow(new GeminiException(GeminiException.Failure.QUOTA_EXHAUSTED));
        AiAssistantService assistant = assistant(gemini, mock(GeminiToolRegistry.class),
                mock(GeminiToolExecutor.class), new ConversationContextService());

        assertEquals("The AI assistant is temporarily unavailable. Please try again later or use the menu.",
                assistant.handle(CUSTOMER, "Please help with a complex query", "66666666-6666-4666-8666-666666666666").reply());
    }

    @Test
    void bankingServiceFailureReturnsSafeFallbackWithoutAskingGeminiToSummarizeIt() {
        GeminiClient gemini = mock(GeminiClient.class);
        GeminiToolExecutor executor = mock(GeminiToolExecutor.class);
        var call = new GeminiClient.FunctionCall("getAccountBalance", json(Map.of()), "call-2");
        when(gemini.generate(anyList(), anyList())).thenReturn(calls(call));
        when(executor.execute(CUSTOMER, call)).thenReturn(new GeminiToolExecutor.Result(
                json(Map.of("error", "SERVICE_UNAVAILABLE", "message", "internal database failure")), null));
        AiAssistantService assistant = assistant(gemini, mock(GeminiToolRegistry.class), executor,
                new ConversationContextService());

        ChatResponse response = assistant.handle(CUSTOMER, "What is my balance?", "99999999-9999-4999-8999-999999999999");

        assertEquals("Banking information is temporarily unavailable. Please try again later.", response.reply());
        verify(gemini).generate(anyList(), anyList());
    }

    @Test
    void capsToolIterationsAndReusesRepeatedResultWithinTheTurn() {
        GeminiClient gemini = mock(GeminiClient.class);
        GeminiToolExecutor executor = mock(GeminiToolExecutor.class);
        var call = new GeminiClient.FunctionCall("getAccountBalance", json(Map.of()), "repeat");
        when(gemini.generate(anyList(), anyList())).thenReturn(calls(call));
        when(executor.execute(CUSTOMER, call)).thenReturn(new GeminiToolExecutor.Result(json(Map.of("balance", 500)), null));
        AiAssistantService assistant = assistant(gemini, mock(GeminiToolRegistry.class), executor,
                new ConversationContextService());

        ChatResponse response = assistant.handle(CUSTOMER, "Repeatedly check my balance", "77777777-7777-4777-8777-777777777777");

        assertEquals("I couldn't complete that request safely. Please try again or use the menu.", response.reply());
        verify(gemini, times(5)).generate(anyList(), anyList());
        verify(executor, times(1)).execute(CUSTOMER, call);
    }

    @Test
    void preservesLocalHelpAndRatesWithoutCallingGemini() {
        GeminiClient gemini = mock(GeminiClient.class);
        AiAssistantService assistant = assistant(gemini, mock(GeminiToolRegistry.class),
                mock(GeminiToolExecutor.class), new ConversationContextService());

        assertTrue(assistant.handle(null, "help").reply().contains("log in"));
        assertTrue(assistant.handle(null, "loan interest rate").reply().contains("HOME"));
        verifyNoInteractions(gemini);
    }

    private AiAssistantService assistant(GeminiClient gemini, GeminiToolRegistry registry,
                                         GeminiToolExecutor executor, ConversationContextService context) {
        return new AiAssistantService(new KeywordRouter(), gemini, registry, executor, context, new AiDataMasker());
    }

    private static GeminiClient.Generation calls(GeminiClient.FunctionCall... calls) {
        List<Map<String, Object>> parts = java.util.Arrays.stream(calls)
                .map(call -> Map.<String, Object>of("functionCall", Map.of("name", call.name(),
                        "args", call.arguments(), "id", call.id())))
                .toList();
        return new GeminiClient.Generation("", json(Map.of("parts", parts)), List.of(calls));
    }

    private static GeminiClient.Generation finalAnswer(String text) {
        return new GeminiClient.Generation(text, json(Map.of("parts", List.of(Map.of("text", text)))), List.of());
    }

    private static JsonNode json(Object value) {
        return MAPPER.valueToTree(value);
    }

    @SuppressWarnings("unchecked")
    private static ArgumentCaptor<List<Map<String, Object>>> listCaptor() {
        return (ArgumentCaptor<List<Map<String, Object>>>) (ArgumentCaptor<?>) ArgumentCaptor.forClass(List.class);
    }
}