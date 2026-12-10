package com.bankdemo.ai;

import com.bankdemo.account.Account;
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
        add("\\bemi\\b|insta(l|ll)ment", AiAction.SHOW_EMI);
        add("pending|approval", AiAction.PENDING_LOANS);
        add("interest rate|loan rate", AiAction.LOAN_RATES);
        add("history|transactions|statement", AiAction.SHOW_HISTORY);
        add("balance", AiAction.SHOW_BALANCE);
        add("notification", AiAction.SHOW_NOTIFICATIONS);
        add("salary", AiAction.MY_SALARY);
        add("transfer|send money", AiAction.OPEN_TRANSFER);
        add("staff|employee", AiAction.STAFF_LIST);
        add("find account|look ?up", AiAction.FIND_ACCOUNT);
        add("\\bloans?\\b", AiAction.SHOW_LOANS);
        add("\\bhelp\\b|\\bhello\\b|\\bhi\\b|log ?in", AiAction.HELP);
    }

    private void add(String regex, AiAction action) {
        rules.put(Pattern.compile(regex, Pattern.CASE_INSENSITIVE), action);
    }

    public Optional<Choice> route(String message) {
        return rules.entrySet().stream()
                .filter(entry -> entry.getKey().matcher(message).find())
                .findFirst()
                .map(entry -> new Choice(entry.getValue(), accountType(message)));
    }

    private Account.Type accountType(String message) {
        String normalized = message.toLowerCase();
        if (normalized.contains("saving")) return Account.Type.SAVINGS;
        if (normalized.contains("checking") || normalized.contains("current account")) return Account.Type.CHECKING;
        return null;
    }
}