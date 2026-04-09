package com.sfa.aipoc.service;

import com.sfa.aipoc.entity.Outlet;
import com.sfa.aipoc.repository.OrderItemRepository;
import com.sfa.aipoc.repository.OrderRepository;
import com.sfa.aipoc.repository.OutletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SalesDataService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OutletRepository outletRepository;

    public String buildSummaryJson() {
        LocalDate today = LocalDate.now();
        LocalDate thirtyDaysAgo = today.minusDays(30);
        LocalDate sevenDaysAgo = today.minusDays(7);

        StringBuilder sb = new StringBuilder();
        sb.append("{\n");

        // Outlet order summary
        sb.append("  \"outlet_summary\": [\n");
        List<Object[]> outletRows = orderRepository.findOutletOrderSummary();
        List<Long> activeOutletIds = outletRows.stream()
                .map(r -> (Long) r[0])
                .toList();

        for (int i = 0; i < outletRows.size(); i++) {
            Object[] r = outletRows.get(i);
            Long outletId = (Long) r[0];
            String outletName = (String) r[1];
            String outletType = (String) r[2];
            String routeName = (String) r[3];
            long orderCount = ((Number) r[4]).longValue();
            java.time.LocalDate lastOrder = (java.time.LocalDate) r[5];
            java.math.BigDecimal revenue = (java.math.BigDecimal) r[6];

            boolean noOrderLast30 = lastOrder.isBefore(thirtyDaysAgo);

            sb.append("    {")
              .append("\"outlet_id\": ").append(outletId)
              .append(", \"name\": \"").append(outletName).append("\"")
              .append(", \"type\": \"").append(outletType).append("\"")
              .append(", \"route\": \"").append(routeName).append("\"")
              .append(", \"total_orders\": ").append(orderCount)
              .append(", \"last_order_date\": \"").append(lastOrder).append("\"")
              .append(", \"total_revenue\": ").append(revenue)
              .append(", \"no_order_last_30_days\": ").append(noOrderLast30)
              .append("}");
            if (i < outletRows.size() - 1) sb.append(",");
            sb.append("\n");
        }

        // Add outlets with zero orders ever
        List<Outlet> allOutlets = outletRepository.findAll();
        boolean firstZero = true;
        for (Outlet outlet : allOutlets) {
            if (!activeOutletIds.contains(outlet.getId())) {
                if (!outletRows.isEmpty() || !firstZero) sb.append(",\n");
                sb.append("    {")
                  .append("\"outlet_id\": ").append(outlet.getId())
                  .append(", \"name\": \"").append(outlet.getName()).append("\"")
                  .append(", \"type\": \"").append(outlet.getType()).append("\"")
                  .append(", \"route\": \"").append(outlet.getRoute().getName()).append("\"")
                  .append(", \"total_orders\": 0")
                  .append(", \"last_order_date\": null")
                  .append(", \"total_revenue\": 0")
                  .append(", \"no_order_last_30_days\": true")
                  .append("}\n");
                firstZero = false;
            }
        }
        sb.append("  ],\n");

        // Salesman performance summary
        sb.append("  \"salesman_performance\": [\n");
        List<Object[]> salesmanRows = orderRepository.findSalesmanPerformanceSummary();
        for (int i = 0; i < salesmanRows.size(); i++) {
            Object[] r = salesmanRows.get(i);
            sb.append("    {")
              .append("\"salesman_id\": ").append(r[0])
              .append(", \"name\": \"").append(r[1]).append("\"")
              .append(", \"route\": \"").append(r[2]).append("\"")
              .append(", \"total_orders\": ").append(((Number) r[3]).longValue())
              .append(", \"total_revenue\": ").append(r[4])
              .append("}");
            if (i < salesmanRows.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ],\n");

        // Route revenue summary
        sb.append("  \"route_revenue\": [\n");
        List<Object[]> routeRows = orderRepository.findRouteRevenueSummary();
        for (int i = 0; i < routeRows.size(); i++) {
            Object[] r = routeRows.get(i);
            sb.append("    {")
              .append("\"route_id\": ").append(r[0])
              .append(", \"route_name\": \"").append(r[1]).append("\"")
              .append(", \"total_revenue\": ").append(r[2])
              .append(", \"total_orders\": ").append(((Number) r[3]).longValue())
              .append("}");
            if (i < routeRows.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ],\n");

        // Product sales summary
        sb.append("  \"product_sales\": [\n");
        List<Object[]> productRows = orderItemRepository.findProductSalesSummary();
        for (int i = 0; i < productRows.size(); i++) {
            Object[] r = productRows.get(i);
            sb.append("    {")
              .append("\"product_id\": ").append(r[0])
              .append(", \"name\": \"").append(r[1]).append("\"")
              .append(", \"category\": \"").append(r[2]).append("\"")
              .append(", \"total_quantity_sold\": ").append(((Number) r[3]).longValue())
              .append(", \"total_revenue\": ").append(r[4])
              .append("}");
            if (i < productRows.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ],\n");

        // Daily salesman-wise sales (last 30 days)
        sb.append("  \"daily_salesman_sales\": [\n");
        List<Object[]> dailySalesmanRows = orderRepository.findDailySalesmanSales(thirtyDaysAgo, today);
        for (int i = 0; i < dailySalesmanRows.size(); i++) {
            Object[] r = dailySalesmanRows.get(i);
            sb.append("    {")
              .append("\"date\": \"").append(r[0]).append("\"")
              .append(", \"salesman\": \"").append(r[1]).append("\"")
              .append(", \"route\": \"").append(r[2]).append("\"")
              .append(", \"orders\": ").append(((Number) r[3]).longValue())
              .append(", \"revenue\": ").append(r[4])
              .append("}");
            if (i < dailySalesmanRows.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ],\n");

        // Daily route-wise sales (last 30 days)
        sb.append("  \"daily_route_sales\": [\n");
        List<Object[]> dailyRouteRows = orderRepository.findDailyRouteSales(thirtyDaysAgo, today);
        for (int i = 0; i < dailyRouteRows.size(); i++) {
            Object[] r = dailyRouteRows.get(i);
            sb.append("    {")
              .append("\"date\": \"").append(r[0]).append("\"")
              .append(", \"route\": \"").append(r[2]).append("\"")
              .append(", \"orders\": ").append(((Number) r[3]).longValue())
              .append(", \"revenue\": ").append(r[4])
              .append("}");
            if (i < dailyRouteRows.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ],\n");

        // Daily outlet-wise sales (last 30 days)
        sb.append("  \"daily_outlet_sales\": [\n");
        List<Object[]> dailyOutletRows = orderRepository.findDailyOutletSales(thirtyDaysAgo, today);
        for (int i = 0; i < dailyOutletRows.size(); i++) {
            Object[] r = dailyOutletRows.get(i);
            sb.append("    {")
              .append("\"date\": \"").append(r[0]).append("\"")
              .append(", \"outlet\": \"").append(r[2]).append("\"")
              .append(", \"type\": \"").append(r[3]).append("\"")
              .append(", \"route\": \"").append(r[4]).append("\"")
              .append(", \"orders\": ").append(((Number) r[5]).longValue())
              .append(", \"revenue\": ").append(r[6])
              .append("}");
            if (i < dailyOutletRows.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ],\n");

        // Daily product-wise sales (last 30 days)
        sb.append("  \"daily_product_sales\": [\n");
        List<Object[]> dailyProductRows = orderItemRepository.findDailyProductSales(thirtyDaysAgo, today);
        for (int i = 0; i < dailyProductRows.size(); i++) {
            Object[] r = dailyProductRows.get(i);
            sb.append("    {")
              .append("\"date\": \"").append(r[0]).append("\"")
              .append(", \"product\": \"").append(r[2]).append("\"")
              .append(", \"category\": \"").append(r[3]).append("\"")
              .append(", \"quantity_sold\": ").append(((Number) r[4]).longValue())
              .append(", \"revenue\": ").append(r[5])
              .append("}");
            if (i < dailyProductRows.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ],\n");

        sb.append("  \"report_date\": \"").append(today).append("\"\n");
        sb.append("}");

        return sb.toString();
    }
}
