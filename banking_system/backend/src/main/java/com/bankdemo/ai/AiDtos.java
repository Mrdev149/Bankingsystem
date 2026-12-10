package com.bankdemo.ai;

import com.bankdemo.account.Account;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class AiDtos {
    private AiDtos() { }

    public record ChatRequest(@NotBlank @Size(max = 300) String message,
                              @Pattern(regexp = "(?i)^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$")
                              String conversationId) { }

    public record Link(String label, String path) { }

    public record ChatResponse(String reply, String navigateTo, List<Link> links, String role) { }

    public record Choice(AiAction action, Account.Type accountType) { }
}