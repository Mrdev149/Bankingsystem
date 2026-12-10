package com.bankdemo.ai;

import com.bankdemo.common.AuthUser;
import com.bankdemo.common.Role;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

@Component
public class GeminiToolRegistry {
    public record ToolDefinition(String name, String description, Set<Role> roles, Map<String, Object> parameters,
                                 Set<String> allowedArguments, Set<String> requiredArguments,
                                 BiFunction<AuthUser, JsonNode, Object> handler, String navigateTo,
                                 boolean exposedToGemini) {
        public boolean allowedFor(AuthUser user) {
            return roles.isEmpty() || (user != null && roles.contains(user.role()));
        }

        public Map<String, Object> declaration() {
            return Map.of("name", name, "description", description, "parameters", parameters);
        }
    }

    private final ObjectMapper objectMapper;
    private final Map<String, ToolDefinition> tools;

    public GeminiToolRegistry(BankingTools bankingTools, ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.tools = bankingTools.tools().stream().collect(Collectors.toUnmodifiableMap(
                ToolDefinition::name, tool -> tool));
    }

    public List<Map<String, Object>> declarationsFor(AuthUser user) {
        return tools.values().stream().filter(ToolDefinition::exposedToGemini).filter(tool -> tool.allowedFor(user))
                .map(ToolDefinition::declaration).toList();
    }

    ToolDefinition find(String name) {
        return tools.get(name);
    }

    JsonNode toJson(Object value) {
        return objectMapper.valueToTree(value);
    }
}