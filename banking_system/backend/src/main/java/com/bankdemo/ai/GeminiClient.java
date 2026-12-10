package com.bankdemo.ai;

import com.bankdemo.account.Account;
import com.bankdemo.ai.AiDtos.Choice;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.SocketTimeoutException;
import java.net.http.HttpClient;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeoutException;

@Component
public class GeminiClient {
    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);

    private final RestClient http;
    private final String apiKey;
    private final String model;

    @Autowired
    public GeminiClient(@Value("${app.ai.api-key:}") String apiKey,
                        @Value("${app.ai.model:gemini-3.5-flash-lite}") String model) {
        this(apiKey, model, createHttpClient());
    }

    GeminiClient(String apiKey, String model, RestClient http) {
        this.apiKey = apiKey;
        this.model = model;
        this.http = http;
    }

    private static RestClient createHttpClient() {
        var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        var factory = new JdkClientHttpRequestFactory(client);
        factory.setReadTimeout(Duration.ofSeconds(8));
        return RestClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com/v1beta")
                .requestFactory(factory).build();
    }

    public Optional<Choice> choose(String maskedMessage) {
        if (apiKey.isBlank()) {
            log.warn("Gemini request skipped: category={}, API key is not configured",
                    GeminiException.Failure.NOT_CONFIGURED);
            throw new GeminiException(GeminiException.Failure.NOT_CONFIGURED);
        }

        var functions = Arrays.stream(AiAction.values()).map(action -> Map.<String, Object>of(
                "name", action.name(),
                "description", action.description(),
                "parameters", Map.of("type", "object", "properties", Map.of(
                        "accountType", Map.of("type", "string", "enum", List.of("SAVINGS", "CHECKING"))))))
                .toList();
        var body = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text",
                        "You route requests in a banking app. Call exactly one function."))),
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", maskedMessage)))),
                "tools", List.of(Map.of("functionDeclarations", functions)),
                "toolConfig", Map.of("functionCallingConfig", Map.of("mode", "ANY")));

        JsonNode response;
        try {
            response = http.post().uri("/models/{model}:generateContent", model)
                    .header("x-goog-api-key", apiKey)
                    .body(body).retrieve().body(JsonNode.class);
        } catch (RestClientResponseException exception) {
            throw httpFailure(exception);
        } catch (ResourceAccessException exception) {
            throw transportFailure(exception);
        } catch (RestClientException exception) {
            log.error("Gemini request failed: category={}, causeType={}", GeminiException.Failure.UNEXPECTED,
                    exception.getClass().getSimpleName());
            throw new GeminiException(GeminiException.Failure.UNEXPECTED);
        }

        return parseChoice(response);
    }

    private Optional<Choice> parseChoice(JsonNode response) {
        if (response == null) throw invalidResponse();
        for (JsonNode part : response.path("candidates").path(0).path("content").path("parts")) {
            JsonNode call = part.path("functionCall");
            if (call.isMissingNode()) continue;
            String type = call.path("args").path("accountType").asText("");
            try {
                return Optional.of(new Choice(
                        AiAction.valueOf(call.path("name").asText()),
                        type.isBlank() ? null : Account.Type.valueOf(type)));
            } catch (IllegalArgumentException exception) {
                throw invalidResponse();
            }
        }
        throw invalidResponse();
    }

    private GeminiException invalidResponse() {
        log.warn("Gemini request failed: category={}", GeminiException.Failure.INVALID_RESPONSE);
        return new GeminiException(GeminiException.Failure.INVALID_RESPONSE);
    }

    private GeminiException httpFailure(RestClientResponseException exception) {
        int status = exception.getStatusCode().value();
        GeminiException.Failure failure = classifyHttpFailure(status, exception.getResponseBodyAsString());
        log.warn("Gemini request failed: category={}, httpStatus={}", failure, status);
        return new GeminiException(failure);
    }

    private GeminiException transportFailure(ResourceAccessException exception) {
        GeminiException.Failure failure = classifyTransportFailure(exception);
        log.warn("Gemini request failed: category={}, causeType={}", failure,
                rootCause(exception).getClass().getSimpleName());
        return new GeminiException(failure);
    }

    static GeminiException.Failure classifyHttpFailure(int status, String responseBody) {
        String body = responseBody == null ? "" : responseBody.toLowerCase(Locale.ROOT);
        if (status == 429 || body.contains("resource_exhausted") || body.contains("quota")) {
            return GeminiException.Failure.QUOTA_EXHAUSTED;
        }
        if (status == 401 || body.contains("api_key_invalid") || body.contains("api key not valid")
                || body.contains("invalid api key")) {
            return GeminiException.Failure.INVALID_API_KEY;
        }
        return GeminiException.Failure.HTTP_ERROR;
    }

    static GeminiException.Failure classifyTransportFailure(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof HttpTimeoutException || cause instanceof SocketTimeoutException
                    || cause instanceof TimeoutException) {
                return GeminiException.Failure.TIMEOUT;
            }
        }
        return GeminiException.Failure.NETWORK;
    }

    private Throwable rootCause(Throwable exception) {
        Throwable cause = exception;
        while (cause.getCause() != null) cause = cause.getCause();
        return cause;
    }
}
