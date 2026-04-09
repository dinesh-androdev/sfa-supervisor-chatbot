package com.sfa.aipoc.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "salesman_routes", uniqueConstraints = {
        @UniqueConstraint(name = "uq_salesman_routes_route", columnNames = "route_id")
})
@Data
@NoArgsConstructor
public class SalesmanRoute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "salesman_id", nullable = false)
    private Salesman salesman;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "route_id", nullable = false)
    private Route route;

    @Column(nullable = false)
    private boolean isActive = true;

    public SalesmanRoute(Salesman salesman, Route route) {
        this.salesman = salesman;
        this.route = route;
        this.isActive = true;
    }
}
