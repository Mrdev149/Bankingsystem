package com.bankdemo.ai;

import com.bankdemo.common.AuthUser;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class ConversationContextService {
    private static final int MAX_SESSIONS = 500;
    private static final int MAX_MESSAGES = 12;
    private static final Duration TTL = Duration.ofMinutes(30);

    public record Message(String role, String text) { }

    private record Entry(List<Message> messages, Instant expiresAt) { }

    private final Map<String, Entry> sessions = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Entry> eldest) {
            return size() > MAX_SESSIONS;
        }
    };

    public synchronized List<Message> history(AuthUser user, String conversationId) {
        String key = key(user, conversationId);
        Entry entry = sessions.get(key);
        if (entry == null) return List.of();
        if (Instant.now().isAfter(entry.expiresAt())) {
            sessions.remove(key);
            return List.of();
        }
        sessions.put(key, new Entry(entry.messages(), Instant.now().plus(TTL)));
        return List.copyOf(entry.messages());
    }

    public synchronized void append(AuthUser user, String conversationId, String userMessage, String assistantMessage) {
        String key = key(user, conversationId);
        List<Message> messages = new ArrayList<>(history(user, conversationId));
        messages.add(new Message("user", userMessage));
        messages.add(new Message("model", assistantMessage));
        if (messages.size() > MAX_MESSAGES) {
            messages = new ArrayList<>(messages.subList(messages.size() - MAX_MESSAGES, messages.size()));
        }
        sessions.put(key, new Entry(List.copyOf(messages), Instant.now().plus(TTL)));
    }

    private String key(AuthUser user, String conversationId) {
        return (user == null ? "guest" : "user:" + user.id()) + ":" + conversationId;
    }
}