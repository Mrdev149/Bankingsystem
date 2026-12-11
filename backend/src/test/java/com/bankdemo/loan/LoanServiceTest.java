package com.bankdemo.loan;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LoanServiceTest {
    @Test
    void emiUsesExpectedRateAndRoundsToFourDecimalPlaces() {
        BigDecimal result = LoanService.emi(new BigDecimal("500000"), new BigDecimal("8.50"), 120);

        assertEquals(0, result.compareTo(new BigDecimal("6199.2844")));
    }

    @Test
    void zeroRateLoanDividesPrincipalAcrossTerm() {
        BigDecimal result = LoanService.emi(new BigDecimal("1200"), BigDecimal.ZERO, 12);

        assertEquals(0, result.compareTo(new BigDecimal("100.0000")));
    }
}