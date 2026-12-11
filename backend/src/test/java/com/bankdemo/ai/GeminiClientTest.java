package com.bankdemo.ai;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

class GeminiClientTest {
    private static final String REQUEST_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/test-model:generateContent";

    @Test
    void classifiesExhaustedProviderQuota() {
        assertHttpFailure(HttpStatus.TOO_MANY_REQUESTS, "{\"error\":{\"status\":\"RESOURCE_EXHAUSTED\"}}",
                GeminiException.Failure.QUOTA_EXHAUSTED);
    }

    @Test
    void classifiesInvalidApiKey() {
        assertHttpFailure(HttpStatus.BAD_REQUEST, "{\"error\":{\"message\":\"API_KEY_INVALID\"}}",
                GeminiException.Failure.INVALID_API_KEY);
    }

    @Test
    void classifiesUnexpectedHttpFailure() {
        assertHttpFailure(HttpStatus.BAD_GATEWAY, "{\"error\":{\"message\":\"Unavailable\"}}",
                GeminiException.Failure.HTTP_ERROR);
    }

    @Test
    void treatsMalformedSuccessfulResponseAsFailure() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com/v1beta");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiClient client = new GeminiClient("test-api-key", "test-model", builder.build());
        server.expect(requestTo(REQUEST_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        GeminiException exception = assertThrows(GeminiException.class, () -> generate(client));

        assertEquals(GeminiException.Failure.INVALID_RESPONSE, exception.failure());
        server.verify();
    }

    @Test
    void parsesToolCallAndUsesAutomaticFunctionCallingMode() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com/v1beta");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiClient client = new GeminiClient("test-api-key", "test-model", builder.build());
        server.expect(requestTo(REQUEST_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {"toolConfig":{"functionCallingConfig":{"mode":"AUTO"}},
                         "tools":[{"functionDeclarations":[{"name":"getAccountBalance"}]}]}
                        """))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"role":"model","parts":[
                          {"functionCall":{"name":"getAccountBalance","args":{},"id":"call-1"}}
                        ]}}]}
                        """, MediaType.APPLICATION_JSON));

        GeminiClient.Generation generation = generate(client);

        assertEquals("getAccountBalance", generation.functionCalls().get(0).name());
        assertEquals("call-1", generation.functionCalls().get(0).id());
        assertTrue(generation.functionCalls().get(0).arguments().isObject());
        server.verify();
    }

    @Test
    void parsesFinalTextResponseWithoutToolCalls() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com/v1beta");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiClient client = new GeminiClient("test-api-key", "test-model", builder.build());
        server.expect(requestTo(REQUEST_URL)).andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"role":"model","parts":[{"text":"Hello there."}]}}]}
                        """, MediaType.APPLICATION_JSON));

        GeminiClient.Generation generation = generate(client);

        assertEquals("Hello there.", generation.text());
        assertTrue(generation.functionCalls().isEmpty());
        server.verify();
    }

    @Test
    void classifiesTransportTimeoutAndNetworkFailure() {
        assertTransportFailure(new SocketTimeoutException("timed out"), GeminiException.Failure.TIMEOUT);
        assertTransportFailure(new IOException("offline"), GeminiException.Failure.NETWORK);
    }

    @Test
    void reportsMissingApiKeyAsConfigurationFailure() {
        GeminiClient client = new GeminiClient("", "test-model", RestClient.builder().build());

        GeminiException exception = assertThrows(GeminiException.class, () -> generate(client));

        assertEquals(GeminiException.Failure.NOT_CONFIGURED, exception.failure());
    }

    private void assertHttpFailure(HttpStatus status, String body, GeminiException.Failure expectedFailure) {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com/v1beta");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiClient client = new GeminiClient("test-api-key", "test-model", builder.build());
        server.expect(requestTo(REQUEST_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(status).contentType(MediaType.APPLICATION_JSON).body(body));

        GeminiException exception = assertThrows(GeminiException.class, () -> generate(client));

        assertEquals(expectedFailure, exception.failure());
        server.verify();
    }

    private void assertTransportFailure(IOException transportFailure, GeminiException.Failure expectedFailure) {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com/v1beta");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiClient client = new GeminiClient("test-api-key", "test-model", builder.build());
        server.expect(requestTo(REQUEST_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(request -> {
                    throw transportFailure;
                });

        GeminiException exception = assertThrows(GeminiException.class, () -> generate(client));

        assertEquals(expectedFailure, exception.failure());
        server.verify();
    }

    private GeminiClient.Generation generate(GeminiClient client) {
        return client.generate(List.of(Map.of("role", "user", "parts", List.of(Map.of("text", "masked request")))),
                List.of(Map.of("name", "getAccountBalance", "description", "Get current balance",
                        "parameters", Map.of("type", "object", "properties", Map.of()))));
    }
}