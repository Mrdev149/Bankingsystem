package com.bankdemo.ai;

import com.bankdemo.ai.AiDtos.ChatResponse;
import com.bankdemo.ai.AiDtos.Choice;
import com.bankdemo.common.AuthUser;
import com.bankdemo.common.Role;
import com.bankdemo.loan.Loan;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class AiAssistantService {
    private static final Logger log = LoggerFactory.getLogger(AiAssistantService.class);
    private static final String GEMINI_FALLBACK =
            "The AI assistant is temporarily unavailable. Please try again later or use the menu.";
    private static final String LOOP_FALLBACK =
            "I couldn't complete that request safely. Please try again or use the menu.";
    private static final Pattern STAFF_ACCOUNT_NUMBER = Pattern.compile("(?<!\\d)\\d{12}(?!\\d)");
    private static final int MAX_TOOL_CALL_ITERATIONS = 5;
    private static final int MAX_PARALLEL_TOOL_CALLS = 5;

    private final KeywordRouter keywords;
    private final GeminiClient gemini;
    private final GeminiToolRegistry toolRegistry;
    private final GeminiToolExecutor toolExecutor;
    private final ConversationContextService conversations;
    private final AiDataMasker masker;

    public AiAssistantService(KeywordRouter keywords, GeminiClient gemini, GeminiToolRegistry toolRegistry,
                              GeminiToolExecutor toolExecutor, ConversationContextService conversations,
                              AiDataMasker masker) {
        this.keywords = keywords;
        this.gemini = gemini;
        this.toolRegistry = toolRegistry;
        this.toolExecutor = toolExecutor;
        this.conversations = conversations;
        this.masker = masker;
    }

    public ChatResponse handle(AuthUser user, String message) {
        return handle(user, message, UUID.randomUUID().toString());
    }

    public ChatResponse handle(AuthUser user, String message, String conversationId) {
        if (isStaff(user)) {
            Matcher accountNumber = STAFF_ACCOUNT_NUMBER.matcher(message);
            if (accountNumber.find()) return lookupAccountLocally(user, accountNumber.group());
        }
        Optional<Choice> routed = keywords.route(message);
        if (routed.isPresent()) return quickReply(user, routed.get());

        String safeConversationId = conversationId == null ? UUID.randomUUID().toString() : conversationId;
        String maskedMessage = masker.mask(message);
        List<Map<String, Object>> contents = contents(user, safeConversationId, maskedMessage);
        List<Map<String, Object>> declarations = toolRegistry.declarationsFor(user);
        Map<String, GeminiToolExecutor.Result> resultsForThisTurn = new HashMap<>();
        String navigateTo = null;

        try {
            for (int iteration = 0; iteration < MAX_TOOL_CALL_ITERATIONS; iteration++) {
                GeminiClient.Generation generation = gemini.generate(contents, declarations);
                if (generation.functionCalls().isEmpty()) {
                    conversations.append(user, safeConversationId, maskedMessage, generation.text());
                    return new ChatResponse(generation.text(), navigateTo, List.of(), role(user));
                }
                if (generation.functionCalls().size() > MAX_PARALLEL_TOOL_CALLS) {
                    log.warn("Gemini tool-call batch exceeded limit: count={}", generation.functionCalls().size());
                    return say(user, LOOP_FALLBACK, null);
                }

                contents.add(Map.of("role", "model", "parts", generation.modelContent().path("parts")));
                List<Map<String, Object>> responseParts = new ArrayList<>();
                for (GeminiClient.FunctionCall call : generation.functionCalls()) {
                    String cacheKey = call.name() + ":" + call.arguments();
                    GeminiToolExecutor.Result result = resultsForThisTurn.computeIfAbsent(cacheKey,
                            key -> toolExecutor.execute(user, call));
                    String error = result.response().path("error").asText("");
                    if ("SERVICE_UNAVAILABLE".equals(error)) {
                        return say(user, "Banking information is temporarily unavailable. Please try again later.", null);
                    }
                    if ("UNAUTHORIZED".equals(error)) {
                        return say(user, "You are not authorized to access that information.", null);
                    }
                    if ("UNAVAILABLE".equals(error)) return say(user, LOOP_FALLBACK, null);
                    if (result.navigateTo() != null) navigateTo = result.navigateTo();
                    Map<String, Object> response = new HashMap<>();
                    response.put("name", call.name());
                    response.put("response", result.response());
                    if (call.id() != null && !call.id().isBlank()) response.put("id", call.id());
                    responseParts.add(Map.of("functionResponse", response));
                }
                contents.add(Map.of("role", "user", "parts", responseParts));
            }
            log.warn("Gemini tool-call iteration limit reached: limit={}", MAX_TOOL_CALL_ITERATIONS);
            return say(user, LOOP_FALLBACK, null);
        } catch (GeminiException exception) {
            log.warn("Gemini failure handled with safe fallback: category={}", exception.failure());
            return say(user, GEMINI_FALLBACK, null);
        } catch (RuntimeException exception) {
            log.error("Unexpected agentic assistant failure handled with safe fallback: exceptionType={}",
                    exception.getClass().getSimpleName());
            return say(user, GEMINI_FALLBACK, null);
        }
    }

    private List<Map<String, Object>> contents(AuthUser user, String conversationId, String message) {
        List<Map<String, Object>> contents = new ArrayList<>();
        for (ConversationContextService.Message previous : conversations.history(user, conversationId)) {
            contents.add(Map.of("role", previous.role(), "parts", List.of(Map.of("text", previous.text()))));
        }
        contents.add(Map.of("role", "user", "parts", List.of(Map.of("text", message))));
        return contents;
    }

    private ChatResponse quickReply(AuthUser user, Choice choice) {
        return switch (choice.action()) {
            case HELP -> say(user, user == null
                    ? "You can ask about loan rates, or log in to see your own banking information."
                    : "Ask me about your accounts, transaction history, loans, or other dashboard information.", null);
            case LOAN_RATES -> say(user, java.util.Arrays.stream(Loan.Type.values())
                    .map(type -> type.name() + " " + type.getAnnualRate() + "%")
                    .collect(Collectors.joining(", ", "Yearly rates: ", ".")), null);
            default -> say(user, "I couldn't work that out. Try 'help' or use the menu.", null);
        };
    }

    private ChatResponse lookupAccountLocally(AuthUser user, String accountNumber) {
        GeminiToolExecutor.Result result = toolExecutor.executeLocal(user, "lookupAccount",
                Map.of("accountNumber", accountNumber));
        if (result.response().has("error")) {
            return say(user, result.response().path("message").asText(
                    "Banking information is temporarily unavailable."), null);
        }
        String ending = result.response().path("accountEnding").asText();
        String type = result.response().path("type").asText();
        String status = result.response().path("status").asText();
        return say(user, "Account ending " + ending + ": " + type + ", " + status + ".", null);
    }

    private boolean isStaff(AuthUser user) {
        return user != null && (user.role() == Role.CASHIER || user.role() == Role.MANAGER);
    }

    private ChatResponse say(AuthUser user, String reply, String path) {
        return new ChatResponse(reply, path, List.of(), role(user));
    }

    private String role(AuthUser user) {
        return user == null ? "GUEST" : user.role().name();
    }
}