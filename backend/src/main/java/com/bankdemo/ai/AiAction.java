package com.bankdemo.ai;

import com.bankdemo.common.AuthUser;
import com.bankdemo.common.Role;

import java.util.Set;

public enum AiAction {
    HELP("Greeting, help, or how to log in", true),
    LOAN_RATES("General loan types and interest rates", true),
    UNKNOWN("Anything not covered by another action", true),
    SHOW_BALANCE("The user's account balance", false, Role.CUSTOMER),
    SHOW_HISTORY("The user's transaction history", false, Role.CUSTOMER),
    OPEN_TRANSFER("The user wants to send money", false, Role.CUSTOMER),
    SHOW_LOANS("The user's own loans and their status", false, Role.CUSTOMER),
    SHOW_EMI("The user's monthly loan payment (EMI)", false, Role.CUSTOMER),
    SHOW_NOTIFICATIONS("The user's notifications", false, Role.CUSTOMER, Role.CASHIER, Role.MANAGER),
    MY_SALARY("The staff member's own salary or job", false, Role.CASHIER, Role.MANAGER),
    FIND_ACCOUNT("Staff looking up a customer account", false, Role.CASHIER, Role.MANAGER),
    PENDING_LOANS("Loan requests waiting for approval", false, Role.MANAGER),
    STAFF_LIST("List of employees", false, Role.MANAGER);

    private final String description;
    private final boolean open;
    private final Set<Role> roles;

    AiAction(String description, boolean open, Role... roles) {
        this.description = description;
        this.open = open;
        this.roles = Set.of(roles);
    }

    public String description() {
        return description;
    }

    /** User is null for a guest. */
    public boolean allowedFor(AuthUser user) {
        return open || (user != null && roles.contains(user.role()));
    }
}