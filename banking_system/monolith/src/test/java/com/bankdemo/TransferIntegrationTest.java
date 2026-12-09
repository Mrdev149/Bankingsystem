package com.bankdemo;

import com.bankdemo.account.Account;
import com.bankdemo.account.AccountRepository;
import com.bankdemo.common.AuthUser;
import com.bankdemo.common.Role;
import com.bankdemo.transaction.TransactionDtos.TransferRequest;
import com.bankdemo.transaction.TransactionService;
import com.bankdemo.user.User;
import com.bankdemo.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = {"app.demo.enabled=false", "app.fraud.max-per-minute=1000"})
@Testcontainers
class TransferIntegrationTest {
    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired TransactionService transactions;
    @Autowired AccountRepository accounts;
    @Autowired UserRepository users;

    @Test
    void concurrentOppositeTransfersConserveMoney() throws Exception {
        User alice = newUser();
        User bob = newUser();
        Account a = newAccount(alice, "1000");
        Account b = newAccount(bob, "1000");
        AuthUser aliceAuth = auth(alice);
        AuthUser bobAuth = auth(bob);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < 40; i++) {
                final boolean forward = i % 2 == 0;
                futures.add(pool.submit(() -> {
                    if (forward) transactions.transfer(aliceAuth, request(a, b, "5.00", UUID.randomUUID().toString()));
                    else transactions.transfer(bobAuth, request(b, a, "5.00", UUID.randomUUID().toString()));
                }));
            }
            for (Future<?> future : futures) future.get();
        } finally {
            pool.shutdownNow();
        }
        BigDecimal total = balance(a).add(balance(b));
        assertEquals(0, total.compareTo(new BigDecimal("2000")), "total money must not change");
    }

    @Test
    void sameIdempotencyKeyIsProcessedOnce() {
        User alice = newUser();
        User bob = newUser();
        Account a = newAccount(alice, "100");
        Account b = newAccount(bob, "0");
        AuthUser actor = auth(alice);
        transactions.transfer(actor, request(a, b, "10.00", "same-key"));
        transactions.transfer(actor, request(a, b, "10.00", "same-key"));
        assertEquals(0, balance(a).compareTo(new BigDecimal("90")));
        assertEquals(0, balance(b).compareTo(new BigDecimal("10")));
    }

    private User newUser() {
        User user = new User();
        String username = "u" + UUID.randomUUID().toString().substring(0, 8);
        user.setUsername(username);
        user.setEmail(username + "@test.io");
        user.setFullName(username);
        user.setPasswordHash("not-used");
        user.setRole(Role.CUSTOMER);
        return users.save(user);
    }

    private Account newAccount(User owner, String openingBalance) {
        Account account = new Account();
        account.setOwner(owner);
        account.setType(Account.Type.CHECKING);
        account.setAccountNumber(String.valueOf(Math.abs(UUID.randomUUID().getMostSignificantBits() % 900_000_000_000L)
                + 100_000_000_000L));
        account.setBalance(new BigDecimal(openingBalance));
        return accounts.save(account);
    }

    private AuthUser auth(User user) {
        return new AuthUser(user.getId(), user.getUsername(), user.getRole());
    }

    private TransferRequest request(Account from, Account to, String amount, String key) {
        return new TransferRequest(from.getId(), to.getAccountNumber(), new BigDecimal(amount), "test", key);
    }

    private BigDecimal balance(Account account) {
        return accounts.findById(account.getId()).orElseThrow().getBalance();
    }
}