package com.bankdemo.ai;

import com.bankdemo.ai.AiDtos.Choice;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** In-memory LRU cache of Gemini's intent choices; it never stores service results. */
@Component
public class AiIntentCache {
    private static final int MAX_ENTRIES = 500;
    private static final Duration TTL = Duration.ofHours(24);

    private record Entry(Choice choice, Instant expires) { }

    private final Map<String, Entry> entries = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Entry> eldest) {
            return size() > MAX_ENTRIES;
        }
    };

    public synchronized Optional<Choice> get(String question) {
        String key = normalize(question);
        Entry entry = entries.get(key);
        if (entry == null) return Optional.empty();
        if (Instant.now().isAfter(entry.expires())) {
            entries.remove(key);
            return Optional.empty();
        }
        return Optional.of(entry.choice());
    }

    public synchronized void put(String question, Choice choice) {
        entries.put(normalize(question), new Entry(choice, Instant.now().plus(TTL)));
    }

    private String normalize(String question) {
        return question.toLowerCase()
                .replaceAll("[^\\p{L}\\p{M}\\p{N}\\[\\] ]", " ")
                .replaceAll("\\s+", " ").trim();
    }
}