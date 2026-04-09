package com.sfa.aipoc.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Entity
@Table(name = "visits", indexes = {
        @Index(name = "idx_visits_salesman_date", columnList = "salesman_id,visit_date"),
        @Index(name = "idx_visits_outlet_date",   columnList = "outlet_id,visit_date")
})
@Data
@NoArgsConstructor
public class Visit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "salesman_id", nullable = false)
    private Salesman salesman;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "outlet_id", nullable = false)
    private Outlet outlet;

    @Column(name = "visit_date", nullable = false)
    private LocalDate visitDate;

    @Column(nullable = false)
    private boolean hasOrder;

    public Visit(Salesman salesman, Outlet outlet, LocalDate visitDate, boolean hasOrder) {
        this.salesman = salesman;
        this.outlet = outlet;
        this.visitDate = visitDate;
        this.hasOrder = hasOrder;
    }
}
