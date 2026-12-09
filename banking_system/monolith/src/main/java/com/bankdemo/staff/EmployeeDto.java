package com.bankdemo.staff;

import java.math.BigDecimal;
import java.time.LocalDate;

public record EmployeeDto(Long id, String fullName, String username, String branch,
                          String jobTitle, BigDecimal salary, LocalDate hiredOn) { }