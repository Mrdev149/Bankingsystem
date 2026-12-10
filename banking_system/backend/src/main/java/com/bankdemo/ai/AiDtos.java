package com.bankdemo.ai;

import com.bankdemo.account.Account;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class AiDtos {
    private AiDtos() { }

    public record ChatRequest(@NotBlank @Size(max = 300) String message) { }

    public record Link(String label, String path) { }

    public record ChatResponse(String reply, String navigateTo, List<Link> links, String role) { }

    public record Choice(AiAction action, Account.Type accountType) { }
}