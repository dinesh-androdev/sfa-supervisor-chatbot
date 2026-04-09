package com.sfa.aipoc.repository;

import com.sfa.aipoc.entity.SalesmanRoute;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SalesmanRouteRepository extends JpaRepository<SalesmanRoute, Long> {

    /**
     * Returns [salesmanId, salesmanName, routeName] for all active route assignments.
     * One row per salesman-route pair (a salesman with 2 routes appears twice).
     */
    @Query("SELECT sr.salesman.id, sr.salesman.name, sr.route.name " +
           "FROM SalesmanRoute sr " +
           "WHERE sr.isActive = true " +
           "ORDER BY sr.salesman.name, sr.route.name")
    List<Object[]> findActiveSalesmanRouteNames();
}
