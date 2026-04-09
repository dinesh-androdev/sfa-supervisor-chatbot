package com.sfa.aipoc.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "orders", indexes = {
        @Index(name = "idx_orders_date",          columnList = "order_date"),
        @Index(name = "idx_orders_salesman_date", columnList = "salesman_id,order_date"),
        @Index(name = "idx_orders_outlet_date",   columnList = "outlet_id,order_date")
})
@Data
@NoArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "outlet_id", nullable = false)
    private Outlet outlet;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "salesman_id", nullable = false)
    private Salesman salesman;

    @Column(nullable = false)
    private LocalDate orderDate;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(nullable = false)
    private String status = "CONFIRMED";

    public Order(Outlet outlet, Salesman salesman, LocalDate orderDate, BigDecimal totalAmount) {
        this.outlet = outlet;
        this.salesman = salesman;
        this.orderDate = orderDate;
        this.totalAmount = totalAmount;
        this.status = "CONFIRMED";
    }

    public Order(Outlet outlet, Salesman salesman, LocalDate orderDate, BigDecimal totalAmount, String status) {
        this.outlet = outlet;
        this.salesman = salesman;
        this.orderDate = orderDate;
        this.totalAmount = totalAmount;
        this.status = status;
    }
}
