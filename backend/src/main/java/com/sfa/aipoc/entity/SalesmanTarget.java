package com.sfa.aipoc.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "salesman_targets", indexes = {
        @Index(name = "idx_targets_salesman_month", columnList = "salesman_id,month,year")
})
@Data
@NoArgsConstructor
public class SalesmanTarget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "salesman_id", nullable = false)
    private Salesman salesman;

    @Column(nullable = false)
    private int month;

    @Column(nullable = false)
    private int year;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal targetRevenue;

    public SalesmanTarget(Salesman salesman, int month, int year, BigDecimal targetRevenue) {
        this.salesman = salesman;
        this.month = month;
        this.year = year;
        this.targetRevenue = targetRevenue;
    }
}
