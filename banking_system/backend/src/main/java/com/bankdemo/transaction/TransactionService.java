package com.bankdemo.transaction;

import com.bankdemo.account.Account;
import com.bankdemo.account.AccountRepository;
import com.bankdemo.audit.AuditService;
import com.bankdemo.common.ApiException;
import com.bankdemo.common.AuthUser;
import com.bankdemo.common.Role;
import com.bankdemo.notification.NotificationService;
import com.bankdemo.transaction.TransactionDtos.CashRequest;
import com.bankdemo.transaction.TransactionDtos.TransactionDto;
import com.bankdemo.transaction.TransactionDtos.TransferRequest;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class TransactionService {
    private final AccountRepository accounts;
    private final BankTransactionRepository transactions;
    private final LedgerEntryRepository ledger;
    private final FraudCheckService fraud;
    private final NotificationService notifications;
    private final AuditService audit;

    public TransactionService(AccountRepository accounts, BankTransactionRepository transactions,
                              LedgerEntryRepository ledger, FraudCheckService fraud,
                              NotificationService notifications, AuditService audit) {
        this.accounts = accounts;
        this.transactions = transactions;
        this.ledger = ledger;
        this.fraud = fraud;
        this.notifications = notifications;
        this.audit = audit;
    }

    @Transactional
    public TransactionDto transfer(AuthUser actor, TransferRequest request) {
        var existing = transactions.findByInitiatedByAndIdempotencyKey(actor.id(), request.idempotencyKey());
        if (existing.isPresent()) return TransactionDto.from(existing.get());

        Long toId = accounts.findIdByAccountNumber(request.toAccountNumber())
                .orElseThrow(() -> ApiException.notFound("Recipient account not found"));
        if (toId.equals(request.fromAccountId())) throw ApiException.badRequest("Cannot transfer to the same account");

        List<Account> locked = accounts.lockAllByIdIn(List.of(request.fromAccountId(), toId));
        Account from = pick(locked, request.fromAccountId());
        Account to = pick(locked, toId);
        requireAccess(actor, from);
        requireActive(from);
        requireActive(to);
        fraud.check(actor, request.amount());
        if (from.getBalance().compareTo(request.amount()) < 0) {
            throw ApiException.unprocessable("Insufficient funds");
        }

        BankTransaction transaction = newTransaction(BankTransaction.Type.TRANSFER, request.amount(), actor.id(),
                request.idempotencyKey(), request.description());
        transaction.setFromAccountId(from.getId());
        transaction.setToAccountId(to.getId());
        transactions.save(transaction);
        post(transaction, from, LedgerEntry.Direction.DEBIT);
        post(transaction, to, LedgerEntry.Direction.CREDIT);
        audit.log(actor.username(), "TRANSFER", "Transaction", transaction.getReference(),
                request.amount() + " from " + from.getAccountNumber() + " to " + to.getAccountNumber());
        notifications.notify(to.getOwner().getId(),
                "You received INR " + request.amount() + " in account " + to.getAccountNumber());
        return TransactionDto.from(transaction);
    }

    @Transactional
    public TransactionDto deposit(AuthUser actor, CashRequest request) {
        return cash(actor, request, BankTransaction.Type.DEPOSIT);
    }

    @Transactional
    public TransactionDto withdraw(AuthUser actor, CashRequest request) {
        return cash(actor, request, BankTransaction.Type.WITHDRAWAL);
    }

    private TransactionDto cash(AuthUser actor, CashRequest request, BankTransaction.Type type) {
        var existing = transactions.findByInitiatedByAndIdempotencyKey(actor.id(), request.idempotencyKey());
        if (existing.isPresent()) return TransactionDto.from(existing.get());

        Account account = pick(accounts.lockAllByIdIn(List.of(request.accountId())), request.accountId());
        requireAccess(actor, account);
        requireActive(account);
        fraud.check(actor, request.amount());
        BankTransaction transaction = newTransaction(type, request.amount(), actor.id(),
                request.idempotencyKey(), request.description());
        if (type == BankTransaction.Type.DEPOSIT) {
            transaction.setToAccountId(account.getId());
            transactions.save(transaction);
            post(transaction, account, LedgerEntry.Direction.CREDIT);
        } else {
            if (account.getBalance().compareTo(request.amount()) < 0) {
                throw ApiException.unprocessable("Insufficient funds");
            }
            transaction.setFromAccountId(account.getId());
            transactions.save(transaction);
            post(transaction, account, LedgerEntry.Direction.DEBIT);
        }
        audit.log(actor.username(), type.name(), "Transaction", transaction.getReference(),
                request.amount() + " on " + account.getAccountNumber());
        return TransactionDto.from(transaction);
    }

    @Transactional
    public void disburse(Long accountId, BigDecimal amount, Long managerId, String key, String description) {
        var existing = transactions.findByInitiatedByAndIdempotencyKey(managerId, key);
        if (existing.isPresent()) return;
        Account account = pick(accounts.lockAllByIdIn(List.of(accountId)), accountId);
        requireActive(account);
        BankTransaction transaction = newTransaction(BankTransaction.Type.LOAN_DISBURSEMENT, amount,
                managerId, key, description);
        transaction.setToAccountId(account.getId());
        transactions.save(transaction);
        post(transaction, account, LedgerEntry.Direction.CREDIT);
    }

    @Transactional
    public void fixedDepositPayout(AuthUser actor, Long accountId, BigDecimal amount, Long fixedDepositId) {
        if (actor == null || actor.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("Only customers can redeem fixed deposits");
        }
        if (accountId == null || amount == null || amount.signum() <= 0
                || fixedDepositId == null || fixedDepositId <= 0) {
            throw ApiException.badRequest("Invalid fixed deposit payout");
        }
        String key = "fd-maturity-" + fixedDepositId;
        var existing = transactions.findByInitiatedByAndIdempotencyKey(actor.id(), key);
        if (existing.isPresent()) {
            BankTransaction transaction = existing.get();
            if (transaction.getType() != BankTransaction.Type.FIXED_DEPOSIT_MATURITY
                    || transaction.getStatus() != BankTransaction.Status.COMPLETED
                    || !accountId.equals(transaction.getToAccountId())
                    || amount.compareTo(transaction.getAmount()) != 0) {
                throw ApiException.conflict("Fixed deposit payout key was already used");
            }
            return;
        }
        Account account = pick(accounts.lockAllByIdIn(List.of(accountId)), accountId);
        requireAccess(actor, account);
        requireActive(account);
        BankTransaction transaction = newTransaction(BankTransaction.Type.FIXED_DEPOSIT_MATURITY, amount,
                actor.id(), key, "Fixed deposit maturity payout #" + fixedDepositId);
        transaction.setToAccountId(account.getId());
        transactions.save(transaction);
        post(transaction, account, LedgerEntry.Direction.CREDIT);
        audit.log(actor.username(), "FIXED_DEPOSIT_PAYOUT", "Transaction", transaction.getReference(),
                amount + " credited to " + account.getAccountNumber());
    }

    @Transactional
    public void fixedDepositPlacement(AuthUser actor, Long accountId, BigDecimal amount, String idempotencyKey) {
        if (actor == null || actor.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("Only customers can open fixed deposits");
        }
        if (accountId == null || amount == null || amount.signum() <= 0
                || idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 64) {
            throw ApiException.badRequest("Invalid fixed deposit placement");
        }
        var existing = transactions.findByInitiatedByAndIdempotencyKey(actor.id(), idempotencyKey);
        if (existing.isPresent()) {
            BankTransaction transaction = existing.get();
            if (transaction.getType() != BankTransaction.Type.FIXED_DEPOSIT_PLACEMENT
                    || transaction.getStatus() != BankTransaction.Status.COMPLETED
                    || !accountId.equals(transaction.getFromAccountId())
                    || amount.compareTo(transaction.getAmount()) != 0) {
                throw ApiException.conflict("Fixed deposit placement key was already used");
            }
            return;
        }

        Account account = pick(accounts.lockAllByIdIn(List.of(accountId)), accountId);
        requireAccess(actor, account);
        requireActive(account);
        fraud.check(actor, amount);
        if (account.getBalance().compareTo(amount) < 0) {
            throw ApiException.unprocessable("Insufficient funds");
        }
        BankTransaction transaction = newTransaction(BankTransaction.Type.FIXED_DEPOSIT_PLACEMENT, amount,
                actor.id(), idempotencyKey, "Fixed deposit placement");
        transaction.setFromAccountId(account.getId());
        transactions.save(transaction);
        post(transaction, account, LedgerEntry.Direction.DEBIT);
        audit.log(actor.username(), "FIXED_DEPOSIT_PLACEMENT", "Transaction", transaction.getReference(),
                amount + " debited from " + account.getAccountNumber());
    }

    @Transactional(readOnly = true)
    public List<HistoryItem> history(AuthUser actor, Long accountId, int page, int size) {
        Account account = accounts.findById(accountId).orElseThrow(() -> ApiException.notFound("Account not found"));
        requireAccess(actor, account);
        return ledger.history(accountId,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100)));
    }

    @Transactional(readOnly = true)
    public List<HistoryItem> history(AuthUser actor, Long accountId, Instant fromInclusive,
                                     Instant toExclusive, int size) {
        Account account = accounts.findById(accountId).orElseThrow(() -> ApiException.notFound("Account not found"));
        requireAccess(actor, account);
        if (fromInclusive == null || toExclusive == null || !fromInclusive.isBefore(toExclusive)) {
            throw ApiException.badRequest("Invalid transaction history date range");
        }
        return ledger.historyBetween(accountId, fromInclusive, toExclusive,
                PageRequest.of(0, Math.min(Math.max(size, 1), 100)));
    }

    private void post(BankTransaction transaction, Account account, LedgerEntry.Direction direction) {
        BigDecimal newBalance = direction == LedgerEntry.Direction.CREDIT
                ? account.getBalance().add(transaction.getAmount())
                : account.getBalance().subtract(transaction.getAmount());
        account.setBalance(newBalance);
        LedgerEntry entry = new LedgerEntry();
        entry.setTransactionId(transaction.getId());
        entry.setAccountId(account.getId());
        entry.setDirection(direction);
        entry.setAmount(transaction.getAmount());
        entry.setBalanceAfter(newBalance);
        ledger.save(entry);
    }

    private BankTransaction newTransaction(BankTransaction.Type type, BigDecimal amount, Long initiatedBy,
                                            String idempotencyKey, String description) {
        BankTransaction transaction = new BankTransaction();
        transaction.setType(type);
        transaction.setAmount(amount);
        transaction.setInitiatedBy(initiatedBy);
        transaction.setIdempotencyKey(idempotencyKey);
        transaction.setDescription(description);
        return transaction;
    }

    private Account pick(List<Account> locked, Long id) {
        return locked.stream().filter(account -> account.getId().equals(id)).findFirst()
                .orElseThrow(() -> ApiException.notFound("Account not found"));
    }

    private void requireAccess(AuthUser actor, Account account) {
        if (!actor.isStaff() && !account.getOwner().getId().equals(actor.id())) {
            throw ApiException.forbidden("Not your account");
        }
    }

    private void requireActive(Account account) {
        if (account.getStatus() != Account.Status.ACTIVE) {
            throw ApiException.unprocessable("Account " + account.getAccountNumber() + " is not active");
        }
    }
}