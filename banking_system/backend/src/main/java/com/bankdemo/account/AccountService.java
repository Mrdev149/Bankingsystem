package com.bankdemo.account;

import com.bankdemo.account.AccountDtos.AccountDto;
import com.bankdemo.audit.AuditService;
import com.bankdemo.common.ApiException;
import com.bankdemo.common.AuthUser;
import com.bankdemo.common.Role;
import com.bankdemo.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;

@Service
public class AccountService {
    private static final int MAX_ACCOUNTS_PER_CUSTOMER = 5;
    private final SecureRandom random = new SecureRandom();
    private final AccountRepository accounts;
    private final UserRepository users;
    private final AuditService audit;

    public AccountService(AccountRepository accounts, UserRepository users, AuditService audit) {
        this.accounts = accounts;
        this.users = users;
        this.audit = audit;
    }

    @Transactional
    public AccountDto open(AuthUser actor, Account.Type type) {
        if (actor.role() != Role.CUSTOMER) throw ApiException.forbidden("Only customers can open accounts");
        if (accounts.countByOwnerId(actor.id()) >= MAX_ACCOUNTS_PER_CUSTOMER) {
            throw ApiException.unprocessable("Account limit reached");
        }
        Account account = new Account();
        account.setOwner(users.getReferenceById(actor.id()));
        account.setType(type);
        account.setAccountNumber(newAccountNumber());
        accounts.save(account);
        audit.log(actor.username(), "ACCOUNT_OPENED", "Account", String.valueOf(account.getId()), type.name());
        return AccountDto.from(account);
    }

    @Transactional(readOnly = true)
    public List<AccountDto> mine(AuthUser actor) {
        return accounts.findByOwnerIdOrderByIdAsc(actor.id()).stream().map(AccountDto::from).toList();
    }

    @Transactional(readOnly = true)
    public AccountDto get(AuthUser actor, Long id) {
        Account account = accounts.findById(id).orElseThrow(() -> ApiException.notFound("Account not found"));
        if (!actor.isStaff() && !account.getOwner().getId().equals(actor.id())) {
            throw ApiException.forbidden("Not your account");
        }
        return AccountDto.from(account);
    }

    @Transactional(readOnly = true)
    public AccountDto lookup(String accountNumber) {
        return accounts.findByAccountNumber(accountNumber).map(AccountDto::from)
                .orElseThrow(() -> ApiException.notFound("Account not found"));
    }

    private String newAccountNumber() {
        String number;
        do {
            number = String.valueOf(random.nextLong(100_000_000_000L, 1_000_000_000_000L));
        } while (accounts.existsByAccountNumber(number));
        return number;
    }
}