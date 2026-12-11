package com.bankdemo.fixeddeposit;

import com.bankdemo.account.Account;
import com.bankdemo.account.AccountRepository;
import com.bankdemo.audit.AuditService;
import com.bankdemo.common.ApiException;
import com.bankdemo.common.AuthUser;
import com.bankdemo.common.Role;
import com.bankdemo.fixeddeposit.FixedDepositDtos.FixedDepositDto;
import com.bankdemo.fixeddeposit.FixedDepositDtos.OpenRequest;
import com.bankdemo.notification.NotificationService;
import com.bankdemo.transaction.TransactionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HexFormat;
import java.util.List;

@Service
public class FixedDepositService {
    public static final BigDecimal ANNUAL_INTEREST_RATE = new BigDecimal("6.50");
    private static final BigDecimal MINIMUM_PRINCIPAL = new BigDecimal("1000.00");
    private static final BigDecimal MONTHS_PER_YEAR = new BigDecimal("1200");
    private static final ZoneId BANK_TIME_ZONE = ZoneId.of("Asia/Kolkata");

    private final FixedDepositRepository deposits;
    private final AccountRepository accounts;
    private final TransactionService transactions;
    private final AuditService audit;
    private final NotificationService notifications;

    public FixedDepositService(FixedDepositRepository deposits, AccountRepository accounts,
                               TransactionService transactions, AuditService audit,
                               NotificationService notifications) {
        this.deposits = deposits;
        this.accounts = accounts;
        this.transactions = transactions;
        this.audit = audit;
        this.notifications = notifications;
    }

    @Transactional
    public FixedDepositDto open(AuthUser actor, OpenRequest request) {
        requireCustomer(actor);
        validate(request);
        var existing = deposits.findByCreatedByAndIdempotencyKey(actor.id(), request.idempotencyKey());
        if (existing.isPresent()) {
            FixedDeposit deposit = existing.get();
            if (!deposit.getSourceAccountId().equals(request.sourceAccountId())
                    || deposit.getPrincipal().compareTo(request.principal()) != 0
                    || deposit.getTermMonths() != request.termMonths()) {
                throw ApiException.conflict("This request key was already used for a different fixed deposit");
            }
            return toDto(deposit, LocalDate.now(BANK_TIME_ZONE));
        }

        Account account = accounts.findById(request.sourceAccountId())
                .orElseThrow(() -> ApiException.notFound("Account not found"));
        if (!account.getOwner().getId().equals(actor.id())) {
            throw ApiException.forbidden("Source account must be yours");
        }
        if (account.getStatus() != Account.Status.ACTIVE) {
            throw ApiException.unprocessable("Source account is not active");
        }

        LocalDate openedOn = LocalDate.now(BANK_TIME_ZONE);
        FixedDeposit deposit = new FixedDeposit();
        deposit.setSourceAccountId(account.getId());
        deposit.setCreatedBy(actor.id());
        deposit.setPrincipal(request.principal());
        deposit.setAnnualInterestRate(ANNUAL_INTEREST_RATE);
        deposit.setTermMonths(request.termMonths());
        deposit.setOpenedOn(openedOn);
        deposit.setMaturityDate(openedOn.plusMonths(request.termMonths()));
        deposit.setIdempotencyKey(request.idempotencyKey());
        deposits.save(deposit);

        transactions.fixedDepositPlacement(actor, account.getId(), request.principal(),
                transactionKey(request.idempotencyKey()));
        audit.log(actor.username(), "FIXED_DEPOSIT_OPENED", "FixedDeposit", String.valueOf(deposit.getId()),
                request.principal() + " INR for " + request.termMonths() + " months");
        notifications.notify(actor.id(), "Fixed deposit #" + deposit.getId()
                + " opened. Funds are locked until " + deposit.getMaturityDate() + ".");
        return toDto(deposit, openedOn);
    }

    @Transactional(readOnly = true)
    public List<FixedDepositDto> mine(AuthUser actor) {
        requireCustomer(actor);
        LocalDate today = LocalDate.now(BANK_TIME_ZONE);
        return deposits.findByCreatedByOrderByIdDesc(actor.id()).stream()
                .map(deposit -> toDto(deposit, today)).toList();
    }

    @Transactional
    public FixedDepositDto redeem(AuthUser actor, Long depositId) {
        requireCustomer(actor);
        FixedDeposit deposit = deposits.findForUpdate(depositId)
                .orElseThrow(() -> ApiException.notFound("Fixed deposit not found"));
        if (!deposit.getCreatedBy().equals(actor.id())) {
            throw ApiException.forbidden("This fixed deposit does not belong to you");
        }
        if (deposit.getStatus() == FixedDeposit.Status.REDEEMED) {
            return toDto(deposit, LocalDate.now(BANK_TIME_ZONE));
        }
        LocalDate today = LocalDate.now(BANK_TIME_ZONE);
        if (today.isBefore(deposit.getMaturityDate())) {
            throw ApiException.unprocessable("This fixed deposit can only be redeemed on or after its maturity date");
        }

        BigDecimal payout = maturityAmount(deposit);
        transactions.fixedDepositPayout(actor, deposit.getSourceAccountId(), payout, deposit.getId());
        deposit.setStatus(FixedDeposit.Status.REDEEMED);
        deposit.setRedeemedAt(Instant.now());
        audit.log(actor.username(), "FIXED_DEPOSIT_REDEEMED", "FixedDeposit", String.valueOf(deposit.getId()),
                payout + " INR credited to account");
        notifications.notify(actor.id(), "Fixed deposit #" + deposit.getId()
                + " matured and " + payout + " INR was credited to your account.");
        return toDto(deposit, today);
    }

    public static BigDecimal maturityAmount(BigDecimal principal, BigDecimal annualRate, int termMonths) {
        BigDecimal interest = principal.multiply(annualRate).multiply(BigDecimal.valueOf(termMonths))
                .divide(MONTHS_PER_YEAR, 2, RoundingMode.HALF_UP);
        return principal.add(interest).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal maturityAmount(FixedDeposit deposit) {
        return maturityAmount(deposit.getPrincipal(), deposit.getAnnualInterestRate(), deposit.getTermMonths());
    }

    private FixedDepositDto toDto(FixedDeposit deposit, LocalDate today) {
        BigDecimal maturityAmount = maturityAmount(deposit);
        BigDecimal interest = maturityAmount.subtract(deposit.getPrincipal()).setScale(2, RoundingMode.HALF_UP);
        String status = deposit.getStatus() == FixedDeposit.Status.REDEEMED ? "REDEEMED"
                : today.isBefore(deposit.getMaturityDate()) ? "ACTIVE" : "MATURED";
        return new FixedDepositDto(deposit.getId(), deposit.getSourceAccountId(), deposit.getPrincipal(),
                deposit.getAnnualInterestRate(), deposit.getTermMonths(), deposit.getOpenedOn(),
                deposit.getMaturityDate(), interest, maturityAmount, status, deposit.getCreatedAt(),
                deposit.getRedeemedAt());
    }

    private String transactionKey(String idempotencyKey) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(idempotencyKey.getBytes(StandardCharsets.UTF_8));
            return "fd-open-" + HexFormat.of().formatHex(digest, 0, 28);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private void validate(OpenRequest request) {
        if (request == null || request.sourceAccountId() == null || request.principal() == null
                || request.idempotencyKey() == null || request.idempotencyKey().isBlank()) {
            throw ApiException.badRequest("A source account, principal, term, and request key are required");
        }
        if (request.principal().compareTo(MINIMUM_PRINCIPAL) < 0 || request.principal().scale() > 2) {
            throw ApiException.unprocessable("Fixed deposits require at least INR 1,000 with up to two decimal places");
        }
        if (request.termMonths() < 6 || request.termMonths() > 60) {
            throw ApiException.unprocessable("Fixed deposit term must be between 6 and 60 months");
        }
        if (request.idempotencyKey().length() > 64) {
            throw ApiException.badRequest("Request key is too long");
        }
    }

    private void requireCustomer(AuthUser actor) {
        if (actor == null || actor.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("Only customers can manage fixed deposits");
        }
    }
}