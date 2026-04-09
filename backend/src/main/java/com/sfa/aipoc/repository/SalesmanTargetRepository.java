package com.sfa.aipoc.repository;

import com.sfa.aipoc.entity.SalesmanTarget;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SalesmanTargetRepository extends JpaRepository<SalesmanTarget, Long> {

    @Query("SELECT t.salesman.id, t.salesman.name, t.targetRevenue " +
           "FROM SalesmanTarget t " +
           "WHERE t.month = :month AND t.year = :year " +
           "ORDER BY t.salesman.name")
    List<Object[]> findTargetsByMonthYear(@Param("month") int month, @Param("year") int year);
}
