package com.bankdemo.ai;

import com.bankdemo.account.Account;
import com.bankdemo.account.AccountDtos.AccountDto;
import com.bankdemo.account.AccountService;
import com.bankdemo.ai.GeminiToolRegistry.ToolDefinition;
import com.bankdemo.auth.AuthService;
import com.bankdemo.common.AuthUser;
import com.bankdemo.common.Role;
import com.bankdemo.fixeddeposit.FixedDepositDtos.FixedDepositDto;
import com.bankdemo.fixeddeposit.FixedDepositService;
import com.bankdemo.loan.Loan;
import com.bankdemo.loan.LoanDtos.LoanDto;
import com.bankdemo.loan.LoanService;
import com.bankdemo.notification.NotificationService;
import com.bankdemo.staff.StaffService;
import com.bankdemo.transaction.HistoryItem;
import com.bankdemo.transaction.TransactionService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;

@Component
public class BankingTools {
    private static final ZoneId BANK_TIME_ZONE = ZoneId.of("Asia/Kolkata");
    private static final Set<Role> CUSTOMER = Set.of(Role.CUSTOMER);
    private static final Set<Role> STAFF = Set.of(Role.CASHIER, Role.MANAGER);
    private static final Set<Role> AUTHENTICATED = Set.of(Role.CUSTOMER, Role.CASHIER, Role.MANAGER);

    private final AccountService accounts;
    private final TransactionService transactions;
    private final LoanService loans;
    private final FixedDepositService fixedDeposits;
    private final AuthService auth;
    private final NotificationService notifications;
    private final StaffService staff;
    private final AiDataMasker masker;

    public BankingTools(AccountService accounts, TransactionService transactions, LoanService loans,
                        FixedDepositService fixedDeposits,
                        AuthService auth, NotificationService notifications, StaffService staff,
                        AiDataMasker masker) {
        this.accounts = accounts;
        this.transactions = transactions;
        this.loans = loans;
        this.fixedDeposits = fixedDeposits;
        this.auth = auth;
        this.notifications = notifications;
        this.staff = staff;
        this.masker = masker;
    }

    List<ToolDefinition> tools() {
        return List.of(
                tool("getAccountBalance", "Gets fresh balances for the authenticated customer's own accounts.",
                        CUSTOMER, properties("accountType", stringProperty("Optional SAVINGS or CHECKING account type")),
                        Set.of("accountType"), Set.of(), this::accountBalance),
                tool("getAccountDetails", "Gets safe details for the authenticated customer's own accounts; never accepts an account or user ID.",
                        CUSTOMER, properties("accountType", stringProperty("Optional SAVINGS or CHECKING account type")),
                        Set.of("accountType"), Set.of(), this::accountDetails),
                tool("getTransactionHistory", "Gets recent ledger entries for the authenticated customer's own accounts.",
                        CUSTOMER, properties(
                                "accountType", stringProperty("Optional SAVINGS or CHECKING account type"),
                                "month", plainStringProperty("Optional calendar month in YYYY-MM format"),
                                "limit", integerProperty("Maximum number of recent entries, from 1 to 50")),
                        Set.of("accountType", "month", "limit"), Set.of(), this::transactionHistory),
                tool("getLoanDetails", "Gets loans belonging to the authenticated customer only.", CUSTOMER,
                        emptyProperties(), Set.of(), Set.of(), this::loanDetails),
                tool("getMyFixedDeposits", "Gets the authenticated customer's fixed deposits, maturity dates, and estimated payouts.",
                        CUSTOMER, emptyProperties(), Set.of(), Set.of(), this::myFixedDeposits),
                tool("calculateEMI", "Calculates a non-binding monthly installment estimate; does not create or submit a loan.",
                        Set.of(), properties(
                                "principal", numberProperty("Loan principal in INR, at least 1000"),
                                "termMonths", integerProperty("Loan term in months, from 6 to 360"),
                                "loanType", enumProperty("Loan type", Arrays.stream(Loan.Type.values())
                                        .map(Enum::name).toList())),
                        Set.of("principal", "termMonths", "loanType"),
                        Set.of("principal", "termMonths", "loanType"), this::calculateEmi),
                tool("getCustomerProfile", "Gets only the current authenticated user's own basic profile.", AUTHENTICATED,
                        emptyProperties(), Set.of(), Set.of(), (user, args) -> auth.profile(user)),
                tool("getMyNotifications", "Counts unread notifications for the current authenticated user.", AUTHENTICATED,
                        emptyProperties(), Set.of(), Set.of(), this::myNotifications),
                tool("getMySalary", "Gets the current authenticated staff member's own job title and salary.", STAFF,
                        emptyProperties(), Set.of(), Set.of(), this::mySalary),
                tool("getPendingLoans", "Counts loan requests awaiting manager approval.", Set.of(Role.MANAGER),
                        emptyProperties(), Set.of(), Set.of(), (user, args) -> Map.of("pendingCount", loans.pending().size())),
                tool("getStaffCount", "Counts employees; does not return staff records.", Set.of(Role.MANAGER),
                        emptyProperties(), Set.of(), Set.of(), (user, args) -> Map.of("employeeCount", staff.list().size())),
                localTool("lookupAccount", "Looks up an account by full account number for authorized bank staff only.", STAFF,
                        properties("accountNumber", plainStringProperty("The 12-digit account number")),
                        Set.of("accountNumber"), Set.of("accountNumber"), this::lookupAccount),
                tool("openTransferPage", "Opens the existing transfer page; does not initiate a transfer.", CUSTOMER,
                        emptyProperties(), Set.of(), Set.of(), (user, args) -> Map.of("opened", true), "/transfer"),
                tool("openLoansPage", "Opens the customer's loans page; does not submit a loan request.", CUSTOMER,
                        emptyProperties(), Set.of(), Set.of(), (user, args) -> Map.of("opened", true), "/loans"),
                tool("openFixedDepositsPage", "Opens the customer's fixed deposit page; does not create or redeem a deposit.",
                        CUSTOMER, emptyProperties(), Set.of(), Set.of(), (user, args) -> Map.of("opened", true),
                        "/fixed-deposits"),
                tool("openApprovalsPage", "Opens the manager's loan approvals page; does not decide a request.",
                        Set.of(Role.MANAGER), emptyProperties(), Set.of(), Set.of(),
                        (user, args) -> Map.of("opened", true), "/approvals"),
                tool("openStaffPage", "Opens the staff directory; does not return employee records.",
                        Set.of(Role.MANAGER), emptyProperties(), Set.of(), Set.of(),
                        (user, args) -> Map.of("opened", true), "/staff")
        );
    }

    private Object accountBalance(AuthUser user, JsonNode args) {
        List<AccountDto> ownAccounts = ownAccounts(user, args);
        BigDecimal available = ownAccounts.stream().filter(account -> account.status() == Account.Status.ACTIVE)
                .map(AccountDto::balance).reduce(BigDecimal.ZERO, BigDecimal::add);
        return Map.of("currency", "INR", "availableBalance", available, "accounts", ownAccounts.stream()
                .map(account -> Map.of("type", account.type(), "accountEnding", lastFour(account.accountNumber()),
                        "balance", account.balance(), "status", account.status())).toList());
    }

    private Object accountDetails(AuthUser user, JsonNode args) {
        return ownAccounts(user, args).stream().map(account -> Map.of(
                "type", account.type(), "accountEnding", lastFour(account.accountNumber()),
                "status", account.status(), "balance", account.balance(),
                "currency", "INR", "createdAt", account.createdAt())).toList();
    }

    private Object transactionHistory(AuthUser user, JsonNode args) {
        List<AccountDto> ownAccounts = ownAccounts(user, args);
        int limit = intArgument(args, "limit", 20);
        if (limit < 1 || limit > 50) throw new IllegalArgumentException("limit out of range");
        String month = optionalTextArgument(args, "month");
        List<HistoryItem> history = new ArrayList<>();
        try {
            YearMonth requestedMonth = month == null ? null : YearMonth.parse(month);
            for (AccountDto account : ownAccounts) {
                if (requestedMonth == null) {
                    history.addAll(transactions.history(user, account.id(), 0, limit));
                } else {
                    history.addAll(transactions.history(user, account.id(),
                            requestedMonth.atDay(1).atStartOfDay(BANK_TIME_ZONE).toInstant(),
                            requestedMonth.plusMonths(1).atDay(1).atStartOfDay(BANK_TIME_ZONE).toInstant(), limit));
                }
            }
        } catch (java.time.DateTimeException exception) {
            throw new IllegalArgumentException("month must use YYYY-MM format", exception);
        }
        return Map.of("month", month == null ? "RECENT" : month,
                "transactions", history.stream().sorted((left, right) -> right.createdAt().compareTo(left.createdAt()))
                        .limit(limit).map(this::historyItem).toList());
    }

    private Object historyItem(HistoryItem item) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("type", item.type());
        value.put("status", item.status());
        value.put("direction", item.direction());
        value.put("amount", item.amount());
        value.put("currency", "INR");
        value.put("balanceAfter", item.balanceAfter());
        value.put("description", masker.mask(item.description() == null ? "" : item.description()));
        value.put("occurredAt", item.createdAt());
        return value;
    }

    private Object loanDetails(AuthUser user, JsonNode args) {
        return loans.mine(user).stream().map(this::loanSummary).toList();
    }

    private Object myFixedDeposits(AuthUser user, JsonNode args) {
        return fixedDeposits.mine(user).stream().map(this::fixedDepositSummary).toList();
    }

    private Map<String, Object> fixedDepositSummary(FixedDepositDto deposit) {
        return Map.of("principal", deposit.principal(), "annualInterestRate", deposit.annualInterestRate(),
                "termMonths", deposit.termMonths(), "maturityDate", deposit.maturityDate(),
                "interestAmount", deposit.interestAmount(), "maturityAmount", deposit.maturityAmount(),
                "status", deposit.status(), "currency", "INR");
    }

    private Map<String, Object> loanSummary(LoanDto loan) {
        return Map.of("loanType", loan.loanType(), "status", loan.status(), "principal", loan.principal(),
                "termMonths", loan.termMonths(), "annualInterestRate", loan.interestRate(),
                "monthlyPayment", loan.monthlyPayment(), "currency", "INR");
    }

    private Object calculateEmi(AuthUser user, JsonNode args) {
        BigDecimal principal = decimalArgument(args, "principal");
        if (principal.compareTo(new BigDecimal("1000")) < 0
                || principal.compareTo(new BigDecimal("999999999999")) > 0) {
            throw new IllegalArgumentException("principal out of range");
        }
        int months = intArgument(args, "termMonths", -1);
        if (months < 6 || months > 360) throw new IllegalArgumentException("term out of range");
        Loan.Type type = enumArgument(args, "loanType", Loan.Type.class);
        BigDecimal payment = LoanService.emi(principal, type.getAnnualRate(), months);
        return Map.of("loanType", type, "principal", principal, "termMonths", months,
                "annualInterestRate", type.getAnnualRate(), "monthlyPayment", payment, "currency", "INR");
    }

    private Object myNotifications(AuthUser user, JsonNode args) {
        long unread = notifications.mine(user.id()).stream().filter(notification -> !notification.isRead()).count();
        return Map.of("unreadCount", unread);
    }

    private Object mySalary(AuthUser user, JsonNode args) {
        var employee = staff.me(user);
        return Map.of("jobTitle", employee.jobTitle(), "monthlySalary", employee.salary(), "currency", "INR");
    }

    private Object lookupAccount(AuthUser user, JsonNode args) {
        String number = textArgument(args, "accountNumber");
        if (!number.matches("\\d{12}")) throw new IllegalArgumentException("invalid account number");
        AccountDto account = accounts.lookup(number);
        return Map.of("type", account.type(), "status", account.status(),
                "accountEnding", lastFour(account.accountNumber()));
    }

    private List<AccountDto> ownAccounts(AuthUser user, JsonNode args) {
        Account.Type type = optionalAccountType(args);
        return accounts.mine(user).stream().filter(account -> type == null || account.type() == type).toList();
    }

    private Account.Type optionalAccountType(JsonNode args) {
        if (!args.hasNonNull("accountType")) return null;
        return enumArgument(args, "accountType", Account.Type.class);
    }

    private <T extends Enum<T>> T enumArgument(JsonNode args, String name, Class<T> type) {
        String value = textArgument(args, name);
        return Enum.valueOf(type, value);
    }

    private String textArgument(JsonNode args, String name) {
        JsonNode value = args.get(name);
        if (value == null || !value.isTextual() || value.asText().isBlank()) {
            throw new IllegalArgumentException("invalid " + name);
        }
        return value.asText();
    }

    private String optionalTextArgument(JsonNode args, String name) {
        JsonNode value = args.get(name);
        if (value == null || value.isNull()) return null;
        if (!value.isTextual() || value.asText().isBlank()) throw new IllegalArgumentException("invalid " + name);
        return value.asText();
    }

    private int intArgument(JsonNode args, String name, int defaultValue) {
        JsonNode value = args.get(name);
        if (value == null) return defaultValue;
        if (!value.canConvertToInt() || !value.isIntegralNumber()) throw new IllegalArgumentException("invalid " + name);
        return value.intValue();
    }

    private BigDecimal decimalArgument(JsonNode args, String name) {
        JsonNode value = args.get(name);
        if (value == null || !value.isNumber()) throw new IllegalArgumentException("invalid " + name);
        return value.decimalValue();
    }

    private String lastFour(String accountNumber) {
        return accountNumber.substring(Math.max(0, accountNumber.length() - 4));
    }

    private ToolDefinition tool(String name, String description, Set<Role> roles, Map<String, Object> properties,
                                Set<String> allowedArguments, Set<String> requiredArguments,
                                BiFunction<AuthUser, JsonNode, Object> handler) {
        return definition(name, description, roles, properties, allowedArguments, requiredArguments, handler, null, true);
    }

    private ToolDefinition tool(String name, String description, Set<Role> roles, Map<String, Object> properties,
                                Set<String> allowedArguments, Set<String> requiredArguments,
                                BiFunction<AuthUser, JsonNode, Object> handler, String navigateTo) {
        return definition(name, description, roles, properties, allowedArguments, requiredArguments,
                handler, navigateTo, true);
    }

    private ToolDefinition localTool(String name, String description, Set<Role> roles,
                                     Map<String, Object> properties, Set<String> allowedArguments,
                                     Set<String> requiredArguments, BiFunction<AuthUser, JsonNode, Object> handler) {
        return definition(name, description, roles, properties, allowedArguments, requiredArguments,
                handler, null, false);
    }

    private ToolDefinition definition(String name, String description, Set<Role> roles,
                                      Map<String, Object> properties, Set<String> allowedArguments,
                                      Set<String> requiredArguments, BiFunction<AuthUser, JsonNode, Object> handler,
                                      String navigateTo, boolean exposedToGemini) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "OBJECT");
        schema.put("properties", properties);
        if (!requiredArguments.isEmpty()) schema.put("required", List.copyOf(requiredArguments));
        return new ToolDefinition(name, description, roles, Map.copyOf(schema), allowedArguments,
                requiredArguments, handler, navigateTo, exposedToGemini);
    }

    private static Map<String, Object> emptyProperties() {
        return Map.of();
    }

    private static Map<String, Object> properties(Object... values) {
        Map<String, Object> properties = new LinkedHashMap<>();
        for (int i = 0; i < values.length; i += 2) properties.put((String) values[i], values[i + 1]);
        return Map.copyOf(properties);
    }

    private static Map<String, Object> stringProperty(String description) {
        return Map.of("type", "STRING", "description", description, "enum", List.of("SAVINGS", "CHECKING"));
    }

    private static Map<String, Object> plainStringProperty(String description) {
        return Map.of("type", "STRING", "description", description);
    }

    private static Map<String, Object> integerProperty(String description) {
        return Map.of("type", "INTEGER", "description", description);
    }

    private static Map<String, Object> numberProperty(String description) {
        return Map.of("type", "NUMBER", "description", description);
    }

    private static Map<String, Object> enumProperty(String description, List<String> values) {
        return Map.of("type", "STRING", "description", description, "enum", values);
    }
}