package com.sfa.aipoc.repository;

import com.sfa.aipoc.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    @Query("SELECT oi.product.id, oi.product.name, oi.product.category, " +
           "SUM(oi.quantity), SUM(oi.quantity * oi.unitPrice) " +
           "FROM OrderItem oi GROUP BY oi.product.id, oi.product.name, oi.product.category " +
           "ORDER BY SUM(oi.quantity) DESC")
    List<Object[]> findProductSalesSummary();

    @Query("SELECT oi.order.orderDate, oi.product.id, oi.product.name, oi.product.category, " +
           "SUM(oi.quantity), SUM(oi.quantity * oi.unitPrice) " +
           "FROM OrderItem oi " +
           "WHERE oi.order.orderDate BETWEEN :startDate AND :endDate " +
           "GROUP BY oi.order.orderDate, oi.product.id, oi.product.name, oi.product.category " +
           "ORDER BY oi.order.orderDate DESC, SUM(oi.quantity) DESC")
    List<Object[]> findDailyProductSales(@Param("startDate") LocalDate startDate,
                                          @Param("endDate") LocalDate endDate);
}
