package com.bankdemo.loan;

import com.bankdemo.account.Account;
import com.bankdemo.account.AccountRepository;
import com.bankdemo.audit.AuditService;
import com.bankdemo.common.ApiException;
import com.bankdemo.common.AuthUser;
import com.bankdemo.loan.LoanDtos.DecisionRequest;
import com.bankdemo.loan.LoanDtos.LoanDto;
import com.bankdemo.loan.LoanDtos.LoanRequest;
import com.bankdemo.notification.NotificationService;
import com.bankdemo.transaction.TransactionService;
import com.bankdemo.user.User;
import com.bankdemo.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

@Service
public class LoanService {
    private static final int MAX_PENDING_PER_CUSTOMER = 3;
    private final LoanRepository loans;
    private final AccountRepository accounts;
    private final UserRepository users;
    private final TransactionService transactions;
    private final NotificationService notifications;
    private final AuditService audit;

    public LoanService(LoanRepository loans, AccountRepository accounts, UserRepository users,
                       TransactionService transactions, NotificationService notifications, AuditService audit) {
        this.loans = loans;
        this.accounts = accounts;
        this.users = users;
        this.transactions = transactions;
        this.notifications = notifications;
        this.audit = audit;
    }

    @Transactional
    public LoanDto request(AuthUser actor, LoanRequest request) {
        Account target = accounts.findById(request.disbursementAccountId())
                .orElseThrow(() -> ApiException.notFound("Account not found"));
        if (!target.getOwner().getId().equals(actor.id())) {
            throw ApiException.forbidden("Disbursement account must be yours");
        }
        if (target.getStatus() != Account.Status.ACTIVE) {
            throw ApiException.unprocessable("Disbursement account is not active");
        }
        if (loans.countByApplicantIdAndStatus(actor.id(), Loan.Status.PENDING) >= MAX_PENDING_PER_CUSTOMER) {
            throw ApiException.unprocessable("Too many pending loan requests");
        }
        Loan loan = new Loan();
        loan.setApplicantId(actor.id());
        loan.setLoanType(request.loanType());
        loan.setPrincipal(request.principal());
        loan.setTermMonths(request.termMonths());
        loan.setInterestRate(request.loanType().getAnnualRate());
        loan.setMonthlyPayment(emi(request.principal(), loan.getInterestRate(), request.termMonths()));
        loan.setPurpose(request.purpose());
        loan.setDisbursementAccountId(target.getId());
        loans.save(loan);
        audit.log(actor.username(), "LOAN_REQUESTED", "Loan", String.valueOf(loan.getId()),
                request.loanType() + " " + request.principal() + " / " + request.termMonths() + " months");
        return LoanDto.from(loan, actor.username());
    }

    @Transactional(readOnly = true)
    public List<LoanDto> mine(AuthUser actor) {
        return loans.findByApplicantIdOrderByIdDesc(actor.id()).stream()
                .map(loan -> LoanDto.from(loan, actor.username())).toList();
    }

    @Transactional(readOnly = true)
    public List<LoanDto> pending() {
        return loans.findByStatusOrderByIdAsc(Loan.Status.PENDING).stream()
                .map(loan -> LoanDto.from(loan, nameOf(loan.getApplicantId()))).toList();
    }

    @Transactional
    public LoanDto decide(AuthUser manager, Long loanId, DecisionRequest decision) {
        Loan loan = loans.findForUpdate(loanId).orElseThrow(() -> ApiException.notFound("Loan not found"));
        if (loan.getStatus() != Loan.Status.PENDING) throw ApiException.conflict("Loan already decided");
        loan.setDecidedBy(manager.id());
        loan.setDecidedAt(Instant.now());
        loan.setDecisionNote(decision.note());
        if (decision.approve()) {
            loan.setStatus(Loan.Status.APPROVED);
            transactions.disburse(loan.getDisbursementAccountId(), loan.getPrincipal(), manager.id(),
                    "loan-" + loan.getId(), "Loan disbursement #" + loan.getId());
            notifications.notify(loan.getApplicantId(), "Your " + loan.getLoanType() + " loan of INR "
                    + loan.getPrincipal() + " was approved and credited.");
        } else {
            loan.setStatus(Loan.Status.REJECTED);
            notifications.notify(loan.getApplicantId(), "Your " + loan.getLoanType()
                    + " loan request was rejected." + (decision.note() == null ? "" : " Note: " + decision.note()));
        }
        audit.log(manager.username(), decision.approve() ? "LOAN_APPROVED" : "LOAN_REJECTED", "Loan",
                String.valueOf(loan.getId()), decision.note());
        return LoanDto.from(loan, nameOf(loan.getApplicantId()));
    }

    public static BigDecimal emi(BigDecimal principal, BigDecimal annualRate, int months) {
        BigDecimal monthlyRate = annualRate.divide(BigDecimal.valueOf(1200), MathContext.DECIMAL128);
        if (monthlyRate.signum() == 0) {
            return principal.divide(BigDecimal.valueOf(months), 4, RoundingMode.HALF_UP);
        }
        BigDecimal factor = BigDecimal.ONE.add(monthlyRate).pow(months, MathContext.DECIMAL128);
        BigDecimal payment = principal.multiply(monthlyRate)
                .multiply(factor, MathContext.DECIMAL128)
                .divide(factor.subtract(BigDecimal.ONE), MathContext.DECIMAL128);
        return payment.setScale(4, RoundingMode.HALF_UP);
    }

    private String nameOf(Long userId) {
        return users.findById(userId).map(User::getFullName).orElse("Unknown customer");
    }
}