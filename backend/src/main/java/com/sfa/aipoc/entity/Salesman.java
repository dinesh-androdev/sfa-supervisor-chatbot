package com.sfa.aipoc.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "salesmen")
@Data
@NoArgsConstructor
public class Salesman {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private boolean isActive = true;

    public Salesman(String name) {
        this.name = name;
        this.isActive = true;
    }
}
