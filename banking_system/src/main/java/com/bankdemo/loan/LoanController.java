package com.bankdemo.loan;

import com.bankdemo.common.AuthUser;
import com.bankdemo.loan.LoanDtos.DecisionRequest;
import com.bankdemo.loan.LoanDtos.LoanDto;
import com.bankdemo.loan.LoanDtos.LoanRequest;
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
@RequestMapping("/api/loans")
public class LoanController {
    private final LoanService service;

    public LoanController(LoanService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public LoanDto request(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody LoanRequest request) {
        return service.request(user, request);
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<LoanDto> mine(@AuthenticationPrincipal AuthUser user) {
        return service.mine(user);
    }

    @GetMapping("/pending")
    @PreAuthorize("hasRole('MANAGER')")
    public List<LoanDto> pending() {
        return service.pending();
    }

    @PostMapping("/{id}/decision")
    @PreAuthorize("hasRole('MANAGER')")
    public LoanDto decide(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
                          @Valid @RequestBody DecisionRequest decision) {
        return service.decide(user, id, decision);
    }
}