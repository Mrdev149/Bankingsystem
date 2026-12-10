package com.bankdemo.ai;

import com.bankdemo.ai.AiDtos.ChatRequest;
import com.bankdemo.ai.AiDtos.ChatResponse;
import com.bankdemo.common.AuthUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class AiController {
    private final AiAssistantService assistant;

    public AiController(AiAssistantService assistant) {
        this.assistant = assistant;
    }

    @PostMapping("/chat")
    public ChatResponse chat(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody ChatRequest request) {
        return assistant.handle(user, request.message(), request.conversationId());
    }
}