package com.bankdemo.demo;

import com.bankdemo.account.Account;
import com.bankdemo.account.AccountRepository;
import com.bankdemo.common.AuthUser;
import com.bankdemo.common.Role;
import com.bankdemo.loan.Loan;
import com.bankdemo.loan.LoanRepository;
import com.bankdemo.loan.LoanService;
import com.bankdemo.notification.NotificationService;
import com.bankdemo.staff.Employee;
import com.bankdemo.staff.EmployeeRepository;
import com.bankdemo.transaction.TransactionDtos.CashRequest;
import com.bankdemo.transaction.TransactionDtos.TransferRequest;
import com.bankdemo.transaction.TransactionService;
import com.bankdemo.user.User;
import com.bankdemo.user.UserRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
public class DemoDataService {
    private static final String DEMO_PASSWORD = "Demo@1234";
    private final UserRepository users;
    private final AccountRepository accounts;
    private final EmployeeRepository employees;
    private final LoanRepository loans;
    private final TransactionService transactions;
    private final NotificationService notifications;
    private final PasswordEncoder encoder;
    private final JdbcTemplate jdbc;

    public DemoDataService(UserRepository users, AccountRepository accounts, EmployeeRepository employees,
                           LoanRepository loans, TransactionService transactions,
                           NotificationService notifications, PasswordEncoder encoder, JdbcTemplate jdbc) {
        this.users = users;
        this.accounts = accounts;
        this.employees = employees;
        this.loans = loans;
        this.transactions = transactions;
        this.notifications = notifications;
        this.encoder = encoder;
        this.jdbc = jdbc;
    }

    @Transactional
    public void truncate() {
        jdbc.execute("TRUNCATE TABLE audit_logs, notifications, promotions, employees, loans, fixed_deposits, "
                + "ledger_entries, transactions, accounts, users RESTART IDENTITY CASCADE");
    }

    @Transactional
    public void seedIfEmpty() {
        if (users.count() > 0) return;
        User customer = user("demo_customer", "Asha Verma", Role.CUSTOMER);
        User friend = user("demo_friend", "Rohan Mehta", Role.CUSTOMER);
        User cashier = user("demo_cashier", "Priya Nair", Role.CASHIER);
        User manager = user("demo_manager", "Vikram Rao", Role.MANAGER);
        employee(cashier, "Mumbai Main Branch", "Cashier", "35000");
        employee(manager, "Mumbai Main Branch", "Branch Manager", "90000");
        Account savings = account(customer, Account.Type.SAVINGS, "100000000001");
        Account checking = account(customer, Account.Type.CHECKING, "100000000002");
        Account friendAccount = account(friend, Account.Type.CHECKING, "100000000003");
        AuthUser teller = auth(cashier);
        transactions.deposit(teller, cash(savings, "50000", "Opening deposit", "seed-1"));
        transactions.deposit(teller, cash(checking, "8000", "Opening deposit", "seed-2"));
        transactions.deposit(teller, cash(friendAccount, "12000", "Opening deposit", "seed-3"));
        transactions.withdraw(teller, cash(savings, "2000", "Cash withdrawal at counter", "seed-4"));
        transactions.transfer(auth(customer), new TransferRequest(savings.getId(), friendAccount.getAccountNumber(),
                bd("1500"), "Rent share", "seed-5"));
        transactions.transfer(auth(friend), new TransferRequest(friendAccount.getId(), checking.getAccountNumber(),
                bd("500"), "Lunch", "seed-6"));
        Loan loan = new Loan();
        loan.setApplicantId(customer.getId());
        loan.setLoanType(Loan.Type.HOME);
        loan.setPrincipal(bd("500000"));
        loan.setTermMonths(120);
        loan.setInterestRate(Loan.Type.HOME.getAnnualRate());
        loan.setMonthlyPayment(LoanService.emi(loan.getPrincipal(), loan.getInterestRate(), 120));
        loan.setPurpose("Home renovation");
        loan.setDisbursementAccountId(savings.getId());
        loans.save(loan);
        notifications.notify(customer.getId(), "Welcome to the demo bank. This is sample data and resets nightly.");
    }

    private User user(String username, String fullName, Role role) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@demo.bank");
        user.setFullName(fullName);
        user.setRole(role);
        user.setPasswordHash(encoder.encode(DEMO_PASSWORD));
        return users.save(user);
    }

    private Account account(User owner, Account.Type type, String number) {
        Account account = new Account();
        account.setOwner(owner);
        account.setType(type);
        account.setAccountNumber(number);
        return accounts.save(account);
    }

    private void employee(User user, String branch, String title, String salary) {
        Employee employee = new Employee();
        employee.setUserId(user.getId());
        employee.setBranch(branch);
        employee.setJobTitle(title);
        employee.setSalary(bd(salary));
        employee.setHiredOn(LocalDate.now().minusYears(2));
        employees.save(employee);
    }

    private CashRequest cash(Account account, String amount, String description, String key) {
        return new CashRequest(account.getId(), bd(amount), description, key);
    }

    private AuthUser auth(User user) {
        return new AuthUser(user.getId(), user.getUsername(), user.getRole());
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }
}