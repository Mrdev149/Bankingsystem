package com.bankdemo.transaction;

import com.bankdemo.common.AuthUser;
import com.bankdemo.transaction.TransactionDtos.CashRequest;
import com.bankdemo.transaction.TransactionDtos.TransactionDto;
import com.bankdemo.transaction.TransactionDtos.TransferRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {
    private final TransactionService service;

    public TransactionController(TransactionService service) {
        this.service = service;
    }

    @PostMapping("/transfer")
    public TransactionDto transfer(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody TransferRequest request) {
        return service.transfer(user, request);
    }

    @PostMapping("/deposit")
    public TransactionDto deposit(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody CashRequest request) {
        return service.deposit(user, request);
    }

    @PostMapping("/withdraw")
    public TransactionDto withdraw(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody CashRequest request) {
        return service.withdraw(user, request);
    }

    @GetMapping("/history")
    public List<HistoryItem> history(@AuthenticationPrincipal AuthUser user, @RequestParam Long accountId,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "20") int size) {
        return service.history(user, accountId, page, size);
    }
}