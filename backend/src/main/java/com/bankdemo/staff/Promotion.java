package com.bankdemo.staff;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "promotions")
@Getter
@Setter
@NoArgsConstructor
public class Promotion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long employeeId;
    @Column(nullable = false)
    private String oldTitle;
    @Column(nullable = false)
    private String newTitle;
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal oldSalary;
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal newSalary;
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal bonus = BigDecimal.ZERO;
    @Column(nullable = false)
    private Long promotedBy;
    private Instant createdAt = Instant.now();
}