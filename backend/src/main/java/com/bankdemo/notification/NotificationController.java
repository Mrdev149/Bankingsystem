package com.bankdemo.notification;

import com.bankdemo.common.AuthUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping
    public List<Notification> mine(@AuthenticationPrincipal AuthUser user) {
        return service.mine(user.id());
    }

    @PostMapping("/read-all")
    public void markAllRead(@AuthenticationPrincipal AuthUser user) {
        service.markAllRead(user.id());
    }
}