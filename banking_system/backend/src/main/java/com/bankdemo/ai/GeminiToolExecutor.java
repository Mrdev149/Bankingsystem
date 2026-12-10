package com.bankdemo.ai;

import com.bankdemo.common.AuthUser;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class GeminiToolExecutor {
    private static final Logger log = LoggerFactory.getLogger(GeminiToolExecutor.class);

    public record Result(JsonNode response, String navigateTo) { }

    private final GeminiToolRegistry registry;

    public GeminiToolExecutor(GeminiToolRegistry registry) {
        this.registry = registry;
    }

    public Result execute(AuthUser user, GeminiClient.FunctionCall call) {
        return execute(user, call, false);
    }

    Result executeLocal(AuthUser user, String name, Map<String, Object> arguments) {
        GeminiToolRegistry.ToolDefinition tool = registry.find(name);
        if (tool == null || tool.exposedToGemini()) {
            log.warn("Local assistant requested a non-local tool");
            return error("UNAVAILABLE", "That operation is not available.");
        }
        return execute(user, new GeminiClient.FunctionCall(name, registry.toJson(arguments), null), true);
    }

    private Result execute(AuthUser user, GeminiClient.FunctionCall call, boolean localOnly) {
        String name = call == null ? null : call.name();
        GeminiToolRegistry.ToolDefinition tool = name == null || name.isBlank() ? null : registry.find(name);
        if (tool == null) {
            log.warn("Gemini requested an unregistered tool");
            return error("UNAVAILABLE", "That operation is not available.");
        }
        if (!tool.exposedToGemini() && !localOnly) {
            log.warn("Gemini requested a local-only operation");
            return error("UNAVAILABLE", "That operation is not available.");
        }
        if (!tool.allowedFor(user)) {
            log.warn("Gemini tool authorization denied: tool={}, role={}", tool.name(),
                    user == null ? "GUEST" : user.role());
            return error("UNAUTHORIZED", "You are not authorized to use that operation.");
        }
        JsonNode arguments = call.arguments();
        if (arguments == null || !arguments.isObject()) {
            return invalidArguments(tool.name(), "Arguments must be a JSON object.");
        }
        var fields = arguments.fieldNames();
        while (fields.hasNext()) {
            if (!tool.allowedArguments().contains(fields.next())) {
                return invalidArguments(tool.name(), "The request included an unsupported argument.");
            }
        }
        for (String required : tool.requiredArguments()) {
            if (!arguments.has(required) || arguments.get(required).isNull()) {
                return invalidArguments(tool.name(), "A required argument is missing.");
            }
        }
        try {
            return new Result(registry.toJson(tool.handler().apply(user, arguments)), tool.navigateTo());
        } catch (IllegalArgumentException exception) {
            return invalidArguments(tool.name(), "One or more arguments are invalid.");
        } catch (RuntimeException exception) {
            log.error("Banking tool execution failed: tool={}, exceptionType={}", tool.name(),
                    exception.getClass().getSimpleName());
            return error("SERVICE_UNAVAILABLE", "Banking information is temporarily unavailable.");
        }
    }

    private Result invalidArguments(String tool, String message) {
        log.warn("Gemini tool arguments rejected: tool={}", tool);
        return error("INVALID_ARGUMENTS", message);
    }

    private Result error(String code, String message) {
        return new Result(registry.toJson(java.util.Map.of("error", code, "message", message)), null);
    }
}