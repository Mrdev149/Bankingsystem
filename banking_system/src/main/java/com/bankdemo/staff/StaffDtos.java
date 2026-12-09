package com.bankdemo.staff;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public final class StaffDtos {
    private StaffDtos() { }

    public record PromoteRequest(
            @NotBlank @Size(max = 60) String newTitle,
            @NotNull @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal newSalary,
            @DecimalMin("0") @Digits(integer = 12, fraction = 2) BigDecimal bonus) { }
}