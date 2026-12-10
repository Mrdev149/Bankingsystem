package com.bankdemo.ai;

public final class GeminiException extends RuntimeException {
    public enum Failure {
        NOT_CONFIGURED,
        QUOTA_EXHAUSTED,
        TIMEOUT,
        NETWORK,
        INVALID_API_KEY,
        HTTP_ERROR,
        INVALID_RESPONSE,
        UNEXPECTED
    }

    private final Failure failure;

    public GeminiException(Failure failure) {
        super("Gemini request failed: " + failure);
        this.failure = failure;
    }

    public Failure failure() {
        return failure;
    }
}