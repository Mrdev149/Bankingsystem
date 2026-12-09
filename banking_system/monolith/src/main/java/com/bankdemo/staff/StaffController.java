package com.bankdemo.staff;

import com.bankdemo.common.AuthUser;
import com.bankdemo.staff.StaffDtos.PromoteRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/staff")
public class StaffController {
    private final StaffService service;

    public StaffController(StaffService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasRole('MANAGER')")
    public List<EmployeeDto> list() {
        return service.list();
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('CASHIER','MANAGER')")
    public EmployeeDto me(@AuthenticationPrincipal AuthUser user) {
        return service.me(user);
    }

    @GetMapping("/{id}/promotions")
    @PreAuthorize("hasRole('MANAGER')")
    public List<Promotion> promotions(@PathVariable Long id) {
        return service.promotionsOf(id);
    }

    @PostMapping("/{id}/promote")
    @PreAuthorize("hasRole('MANAGER')")
    public EmployeeDto promote(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
                               @Valid @RequestBody PromoteRequest request) {
        return service.promote(user, id, request);
    }
}