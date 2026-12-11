package com.bankdemo.ai;

import com.bankdemo.ai.AiDtos.Choice;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

@Component
public class KeywordRouter {
    private final Map<Pattern, AiAction> rules = new LinkedHashMap<>();

    public KeywordRouter() {
        add("interest rate|loan rate", AiAction.LOAN_RATES);
        add("^\\s*(?:help|hello|hi)[.!?\\s]*$|log ?in", AiAction.HELP);
    }

    private void add(String regex, AiAction action) {
        rules.put(Pattern.compile(regex, Pattern.CASE_INSENSITIVE), action);
    }

    public Optional<Choice> route(String message) {
        return rules.entrySet().stream()
                .filter(entry -> entry.getKey().matcher(message).find())
                .findFirst()
                .map(entry -> new Choice(entry.getValue(), null));
    }
}