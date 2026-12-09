package com.bankdemo.account;

import com.bankdemo.account.AccountDtos.AccountDto;
import com.bankdemo.account.AccountDtos.OpenAccountRequest;
import com.bankdemo.common.AuthUser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {
    private final AccountService service;

    public AccountController(AccountService service) {
        this.service = service;
    }

    @GetMapping
    public List<AccountDto> mine(@AuthenticationPrincipal AuthUser user) {
        return service.mine(user);
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public AccountDto open(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody OpenAccountRequest request) {
        return service.open(user, request.type());
    }

    @GetMapping("/{id}")
    public AccountDto get(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return service.get(user, id);
    }

    @GetMapping("/lookup")
    @PreAuthorize("hasAnyRole('CASHIER','MANAGER')")
    public AccountDto lookup(@RequestParam String number) {
        return service.lookup(number);
    }
}