package com.bankdemo.common;

public record AuthUser(Long id, String username, Role role) {
    public boolean isStaff() {
        return role != Role.CUSTOMER;
    }
}