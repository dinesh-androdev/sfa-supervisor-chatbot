package com.sfa.aipoc.repository;

import com.sfa.aipoc.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query("SELECT o.outlet.id, o.outlet.name, o.outlet.type, o.outlet.route.name, " +
           "COUNT(o.id), MAX(o.orderDate), SUM(o.totalAmount) " +
           "FROM Order o GROUP BY o.outlet.id, o.outlet.name, o.outlet.type, o.outlet.route.name")
    List<Object[]> findOutletOrderSummary();

    @Query("SELECT o.salesman.id, o.salesman.name, COUNT(o.id), SUM(o.totalAmount) " +
           "FROM Order o GROUP BY o.salesman.id, o.salesman.name")
    List<Object[]> findSalesmanPerformanceSummary();

    @Query("SELECT o.outlet.route.id, o.outlet.route.name, SUM(o.totalAmount), COUNT(o.id) " +
           "FROM Order o GROUP BY o.outlet.route.id, o.outlet.route.name")
    List<Object[]> findRouteRevenueSummary();

    @Query("SELECT o.orderDate, o.salesman.id, o.salesman.name, COUNT(o.id), SUM(o.totalAmount) " +
           "FROM Order o " +
           "WHERE o.orderDate BETWEEN :startDate AND :endDate " +
           "GROUP BY o.orderDate, o.salesman.id, o.salesman.name " +
           "ORDER BY o.orderDate DESC, o.salesman.name")
    List<Object[]> findDailySalesmanSales(@Param("startDate") LocalDate startDate,
                                           @Param("endDate") LocalDate endDate);

    @Query("SELECT o.orderDate, o.outlet.route.id, o.outlet.route.name, " +
           "COUNT(o.id), SUM(o.totalAmount) " +
           "FROM Order o " +
           "WHERE o.orderDate BETWEEN :startDate AND :endDate " +
           "GROUP BY o.orderDate, o.outlet.route.id, o.outlet.route.name " +
           "ORDER BY o.orderDate DESC, o.outlet.route.name")
    List<Object[]> findDailyRouteSales(@Param("startDate") LocalDate startDate,
                                        @Param("endDate") LocalDate endDate);

    @Query("SELECT o.orderDate, o.outlet.id, o.outlet.name, o.outlet.type, o.outlet.route.name, " +
           "COUNT(o.id), SUM(o.totalAmount) " +
           "FROM Order o " +
           "WHERE o.orderDate BETWEEN :startDate AND :endDate " +
           "GROUP BY o.orderDate, o.outlet.id, o.outlet.name, o.outlet.type, o.outlet.route.name " +
           "ORDER BY o.orderDate DESC, o.outlet.name")
    List<Object[]> findDailyOutletSales(@Param("startDate") LocalDate startDate,
                                         @Param("endDate") LocalDate endDate);

    @Query("SELECT o.salesman.id, o.salesman.name, SUM(o.totalAmount) " +
           "FROM Order o " +
           "WHERE o.orderDate >= :startDate " +
           "GROUP BY o.salesman.id, o.salesman.name " +
           "ORDER BY o.salesman.name")
    List<Object[]> findSalesmanRevenueSince(@Param("startDate") LocalDate startDate);
}
