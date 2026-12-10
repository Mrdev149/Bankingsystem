package com.bankdemo.fixeddeposit;

import com.bankdemo.common.AuthUser;
import com.bankdemo.fixeddeposit.FixedDepositDtos.FixedDepositDto;
import com.bankdemo.fixeddeposit.FixedDepositDtos.OpenRequest;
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
@RequestMapping("/api/fixed-deposits")
@PreAuthorize("hasRole('CUSTOMER')")
public class FixedDepositController {
    private final FixedDepositService service;

    public FixedDepositController(FixedDepositService service) {
        this.service = service;
    }

    @GetMapping
    public List<FixedDepositDto> mine(@AuthenticationPrincipal AuthUser user) {
        return service.mine(user);
    }

    @PostMapping
    public FixedDepositDto open(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody OpenRequest request) {
        return service.open(user, request);
    }

    @PostMapping("/{id}/redeem")
    public FixedDepositDto redeem(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return service.redeem(user, id);
    }
}