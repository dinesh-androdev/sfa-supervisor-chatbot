package com.sfa.aipoc.repository;

import com.sfa.aipoc.entity.Outlet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OutletRepository extends JpaRepository<Outlet, Long> {
    boolean existsByName(String name);
}
