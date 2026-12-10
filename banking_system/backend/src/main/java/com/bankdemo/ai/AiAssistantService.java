package com.bankdemo.ai;

import com.bankdemo.account.AccountDtos.AccountDto;
import com.bankdemo.account.AccountService;
import com.bankdemo.ai.AiDtos.ChatResponse;
import com.bankdemo.ai.AiDtos.Choice;
import com.bankdemo.ai.AiDtos.Link;
import com.bankdemo.common.AuthUser;
import com.bankdemo.loan.Loan;
import com.bankdemo.loan.LoanService;
import com.bankdemo.notification.NotificationService;
import com.bankdemo.staff.StaffService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class AiAssistantService {
    private static final Pattern ACCOUNT_NUMBER = Pattern.compile("\\b\\d{12}\\b");
    private static final Logger log = LoggerFactory.getLogger(AiAssistantService.class);
    private static final String GEMINI_FALLBACK =
            "The AI assistant is temporarily unavailable. Please try again later or use the menu.";

    private final KeywordRouter keywords;
    private final GeminiClient gemini;
    private final AiIntentCache cache;
    private final AccountService accounts;
    private final LoanService loans;
    private final NotificationService notifications;
    private final StaffService staff;

    public AiAssistantService(KeywordRouter keywords, GeminiClient gemini, AiIntentCache cache,
                              AccountService accounts, LoanService loans,
                              NotificationService notifications, StaffService staff) {
        this.keywords = keywords;
        this.gemini = gemini;
        this.cache = cache;
        this.accounts = accounts;
        this.loans = loans;
        this.notifications = notifications;
        this.staff = staff;
    }

    public ChatResponse handle(AuthUser user, String message) {
        Optional<Choice> routed = keywords.route(message);
        if (routed.isEmpty()) {
            try {
                routed = askGemini(message);
            } catch (GeminiException exception) {
                log.warn("Gemini failure handled with safe fallback: category={}", exception.failure());
                return say(user, GEMINI_FALLBACK, null);
            } catch (RuntimeException exception) {
                log.error("Unexpected AI intent-routing failure handled with safe fallback: exceptionType={}",
                        exception.getClass().getSimpleName());
                return say(user, GEMINI_FALLBACK, null);
            }
        }
        Choice choice = routed.orElse(new Choice(AiAction.UNKNOWN, null));

        if (!choice.action().allowedFor(user)) {
            return say(user, user == null
                    ? "Please log in first. I can't show private information to guests."
                    : "Your role doesn't have access to that.", null);
        }

        return switch (choice.action()) {
            case HELP -> say(user, user == null
                    ? "You can ask about loan rates, or log in to see your own information."
                    : "Ask me about the things on your dashboard, such as notifications.", null);
            case UNKNOWN -> say(user, "I couldn't work that out. Try 'help' or use the menu.", null);
            case LOAN_RATES -> say(user, Arrays.stream(Loan.Type.values())
                    .map(type -> type.name() + " " + type.getAnnualRate() + "%")
                    .collect(Collectors.joining(", ", "Yearly rates: ", ".")), null);
            case SHOW_BALANCE -> balance(user, choice);
            case SHOW_HISTORY -> history(user, choice);
            case OPEN_TRANSFER -> say(user, "Here is the transfer page. Check the details before sending.", "/transfer");
            case SHOW_LOANS -> say(user, "Here are your loans.", "/loans");
            case SHOW_EMI -> emi(user);
            case SHOW_NOTIFICATIONS -> {
                long unread = notifications.mine(user.id()).stream().filter(notification -> !notification.isRead()).count();
                yield say(user, "Unread notifications: " + unread + ".", "/");
            }
            case MY_SALARY -> {
                var employee = staff.me(user);
                yield say(user, employee.jobTitle() + ", monthly salary " + inr(employee.salary()) + ".", "/");
            }
            case FIND_ACCOUNT -> {
                var matcher = ACCOUNT_NUMBER.matcher(message);
                yield matcher.find()
                        ? say(user, "Opening that account.", "/accounts/" + accounts.lookup(matcher.group()).id())
                        : say(user, "Enter the account number at the counter.", "/counter");
            }
            case PENDING_LOANS -> say(user, "Pending loan requests: " + loans.pending().size() + ".", "/approvals");
            case STAFF_LIST -> say(user, "Employees: " + staff.list().size() + ".", "/staff");
        };
    }

    private Optional<Choice> askGemini(String message) {
        String masked = mask(message);
        Optional<Choice> cached = cache.get(masked);
        if (cached.isPresent()) return cached;
        Optional<Choice> fresh = gemini.choose(masked);
        fresh.ifPresent(choice -> cache.put(masked, choice));
        return fresh;
    }

    private List<AccountDto> myAccounts(AuthUser user, Choice choice) {
        return accounts.mine(user).stream()
                .filter(account -> choice.accountType() == null || account.type() == choice.accountType())
                .toList();
    }

    private ChatResponse balance(AuthUser user, Choice choice) {
        List<AccountDto> accountList = myAccounts(user, choice);
        if (accountList.isEmpty()) return say(user, "I found no matching account.", "/");
        return say(user, accountList.stream()
                .map(account -> label(account) + ": " + inr(account.balance()))
                .collect(Collectors.joining("\n")), null);
    }

    private ChatResponse history(AuthUser user, Choice choice) {
        List<AccountDto> accountList = myAccounts(user, choice);
        if (accountList.isEmpty()) return say(user, "I found no matching account.", "/");
        if (accountList.size() == 1) return say(user, "Opening your history.", "/accounts/" + accountList.get(0).id());
        List<Link> links = accountList.stream()
                .map(account -> new Link(label(account), "/accounts/" + account.id())).toList();
        return new ChatResponse("Which account?", null, links, user.role().name());
    }

    private ChatResponse emi(AuthUser user) {
        List<com.bankdemo.loan.LoanDtos.LoanDto> approvedLoans = loans.mine(user).stream()
                .filter(loan -> loan.status() == Loan.Status.APPROVED).toList();
        if (approvedLoans.isEmpty()) return say(user, "You have no approved loans.", "/loans");
        String lines = approvedLoans.stream()
                .map(loan -> loan.loanType() + ": " + inr(loan.monthlyPayment()) + " a month at "
                        + loan.interestRate() + "%")
                .collect(Collectors.joining("\n"));
        return say(user, lines, "/loans");
    }

    private ChatResponse say(AuthUser user, String reply, String path) {
        return new ChatResponse(reply, path, List.of(), user == null ? "GUEST" : user.role().name());
    }

    private String label(AccountDto account) {
        String accountNumber = account.accountNumber();
        return account.type() + " ending " + accountNumber.substring(Math.max(0, accountNumber.length() - 4));
    }

    private String inr(BigDecimal value) {
        return "INR " + value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String mask(String message) {
        return message.replaceAll("\\S+@\\S+", "[email]").replaceAll("\\d{4,}", "[number]");
    }
}