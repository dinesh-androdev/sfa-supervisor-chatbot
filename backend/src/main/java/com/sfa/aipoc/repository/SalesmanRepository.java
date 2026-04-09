package com.sfa.aipoc.repository;

import com.sfa.aipoc.entity.Salesman;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SalesmanRepository extends JpaRepository<Salesman, Long> {
    boolean existsByName(String name);
}
