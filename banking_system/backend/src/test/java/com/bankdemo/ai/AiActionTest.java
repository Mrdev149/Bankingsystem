package com.bankdemo.ai;

import com.bankdemo.common.AuthUser;
import com.bankdemo.common.Role;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiActionTest {
    @Test
    void guestActionsArePublicButPrivateActionsRequireTheirRoles() {
        AuthUser customer = user(Role.CUSTOMER);
        AuthUser cashier = user(Role.CASHIER);
        AuthUser manager = user(Role.MANAGER);

        assertTrue(AiAction.LOAN_RATES.allowedFor(null));
        assertTrue(AiAction.HELP.allowedFor(null));
        assertFalse(AiAction.SHOW_BALANCE.allowedFor(null));
        assertTrue(AiAction.SHOW_BALANCE.allowedFor(customer));
        assertFalse(AiAction.SHOW_BALANCE.allowedFor(cashier));
        assertTrue(AiAction.SHOW_NOTIFICATIONS.allowedFor(cashier));
        assertFalse(AiAction.STAFF_LIST.allowedFor(cashier));
        assertTrue(AiAction.PENDING_LOANS.allowedFor(manager));
    }

    private AuthUser user(Role role) {
        return new AuthUser(1L, "demo", role);
    }
}