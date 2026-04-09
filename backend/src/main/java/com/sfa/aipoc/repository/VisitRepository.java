package com.sfa.aipoc.repository;

import com.sfa.aipoc.entity.Visit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VisitRepository extends JpaRepository<Visit, Long> {

    @Query("SELECT v.salesman.id, v.salesman.name, " +
           "COUNT(v.id), " +
           "SUM(CASE WHEN v.hasOrder = true THEN 1 ELSE 0 END) " +
           "FROM Visit v " +
           "GROUP BY v.salesman.id, v.salesman.name " +
           "ORDER BY v.salesman.name")
    List<Object[]> findVisitComplianceSummary();
}
