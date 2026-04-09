package com.sfa.aipoc.service;

import com.sfa.aipoc.entity.Outlet;
import com.sfa.aipoc.entity.Salesman;
import com.sfa.aipoc.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SalesDataService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OutletRepository outletRepository;
    private final SalesmanRepository salesmanRepository;
    private final SalesmanRouteRepository salesmanRouteRepository;
    private final VisitRepository visitRepository;
    private final SalesmanTargetRepository salesmanTargetRepository;

    public String buildSummaryJson() {
        LocalDate today = LocalDate.now();
        LocalDate thirtyDaysAgo = today.minusDays(30);
        LocalDate currentMonthStart = today.withDayOfMonth(1);

        // Preload is_active flags
        Map<Long, Boolean> outletActiveMap = outletRepository.findAll().stream()
                .collect(Collectors.toMap(Outlet::getId, Outlet::isActive));
        Map<Long, Boolean> salesmanActiveMap = salesmanRepository.findAll().stream()
                .collect(Collectors.toMap(Salesman::getId, Salesman::isActive));

        // Build salesmanId → comma-separated route names from SalesmanRoute mapping table
        Map<Long, String> salesmanRouteNameMap = new LinkedHashMap<>();
        for (Object[] r : salesmanRouteRepository.findActiveSalesmanRouteNames()) {
            Long salesmanId = (Long) r[0];
            String routeName = (String) r[2];
            salesmanRouteNameMap.merge(salesmanId, routeName, (a, b) -> a + ", " + b);
        }

        // Current month actuals per salesman: [0]=salesmanId, [1]=name, [2]=revenue
        Map<Long, BigDecimal> currentMonthActuals = orderRepository
                .findSalesmanRevenueSince(currentMonthStart).stream()
                .collect(Collectors.toMap(r -> (Long) r[0], r -> (BigDecimal) r[2]));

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
            boolean isActive = outletActiveMap.getOrDefault(outletId, true);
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
              .append(", \"is_active\": ").append(isActive)
              .append("}");
            if (i < outletRows.size() - 1) sb.append(",");
            sb.append("\n");
        }

        // Outlets with zero orders ever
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
                  .append(", \"is_active\": ").append(outlet.isActive())
                  .append("}\n");
                firstZero = false;
            }
        }
        sb.append("  ],\n");

        // Salesman performance summary: [0]=salesmanId, [1]=name, [2]=orderCount, [3]=revenue
        sb.append("  \"salesman_performance\": [\n");
        List<Object[]> salesmanRows = orderRepository.findSalesmanPerformanceSummary();
        for (int i = 0; i < salesmanRows.size(); i++) {
            Object[] r = salesmanRows.get(i);
            Long salesmanId = (Long) r[0];
            boolean isActive = salesmanActiveMap.getOrDefault(salesmanId, true);
            String routes = salesmanRouteNameMap.getOrDefault(salesmanId, "Unassigned");
            sb.append("    {")
              .append("\"salesman_id\": ").append(salesmanId)
              .append(", \"name\": \"").append(r[1]).append("\"")
              .append(", \"routes\": \"").append(routes).append("\"")
              .append(", \"total_orders\": ").append(((Number) r[2]).longValue())
              .append(", \"total_revenue\": ").append(r[3])
              .append(", \"is_active\": ").append(isActive)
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

        // Daily salesman sales (last 30 days): [0]=date, [1]=salesmanId, [2]=name, [3]=orders, [4]=revenue
        sb.append("  \"daily_salesman_sales\": [\n");
        List<Object[]> dailySalesmanRows = orderRepository.findDailySalesmanSales(thirtyDaysAgo, today);
        for (int i = 0; i < dailySalesmanRows.size(); i++) {
            Object[] r = dailySalesmanRows.get(i);
            Long salesmanId = (Long) r[1];
            String routes = salesmanRouteNameMap.getOrDefault(salesmanId, "Unassigned");
            sb.append("    {")
              .append("\"date\": \"").append(r[0]).append("\"")
              .append(", \"salesman\": \"").append(r[2]).append("\"")
              .append(", \"routes\": \"").append(routes).append("\"")
              .append(", \"orders\": ").append(((Number) r[3]).longValue())
              .append(", \"revenue\": ").append(r[4])
              .append("}");
            if (i < dailySalesmanRows.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ],\n");

        // Daily route sales (last 30 days): [0]=date, [1]=routeId, [2]=routeName, [3]=orders, [4]=revenue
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

        // Daily outlet sales (last 30 days)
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

        // Daily product sales (last 30 days)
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

        // Visit compliance: [0]=salesmanId, [1]=name, [2]=totalVisits, [3]=visitsWithOrder
        sb.append("  \"visit_compliance\": [\n");
        List<Object[]> visitRows = visitRepository.findVisitComplianceSummary();
        for (int i = 0; i < visitRows.size(); i++) {
            Object[] r = visitRows.get(i);
            Long salesmanId = (Long) r[0];
            String routes = salesmanRouteNameMap.getOrDefault(salesmanId, "Unassigned");
            long totalVisits = ((Number) r[2]).longValue();
            long visitsWithOrder = ((Number) r[3]).longValue();
            int conversionPct = totalVisits > 0
                    ? (int) Math.round(visitsWithOrder * 100.0 / totalVisits)
                    : 0;
            sb.append("    {")
              .append("\"salesman_id\": ").append(salesmanId)
              .append(", \"salesman\": \"").append(r[1]).append("\"")
              .append(", \"routes\": \"").append(routes).append("\"")
              .append(", \"total_visits\": ").append(totalVisits)
              .append(", \"visits_with_order\": ").append(visitsWithOrder)
              .append(", \"conversion_rate_pct\": ").append(conversionPct)
              .append("}");
            if (i < visitRows.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ],\n");

        // Salesman targets vs actuals (current month): [0]=salesmanId, [1]=name, [2]=targetRevenue
        sb.append("  \"salesman_targets\": [\n");
        List<Object[]> targetRows = salesmanTargetRepository
                .findTargetsByMonthYear(today.getMonthValue(), today.getYear());
        for (int i = 0; i < targetRows.size(); i++) {
            Object[] r = targetRows.get(i);
            Long salesmanId = (Long) r[0];
            String routes = salesmanRouteNameMap.getOrDefault(salesmanId, "Unassigned");
            BigDecimal target = (BigDecimal) r[2];
            BigDecimal actual = currentMonthActuals.getOrDefault(salesmanId, BigDecimal.ZERO);
            BigDecimal variance = actual.subtract(target);
            int achievedPct = target.compareTo(BigDecimal.ZERO) > 0
                    ? actual.multiply(BigDecimal.valueOf(100))
                            .divide(target, 0, RoundingMode.HALF_UP).intValue()
                    : 0;
            sb.append("    {")
              .append("\"salesman_id\": ").append(salesmanId)
              .append(", \"salesman\": \"").append(r[1]).append("\"")
              .append(", \"routes\": \"").append(routes).append("\"")
              .append(", \"month\": \"").append(today.getYear()).append("-")
                      .append(String.format("%02d", today.getMonthValue())).append("\"")
              .append(", \"target\": ").append(target)
              .append(", \"actual\": ").append(actual.setScale(2, RoundingMode.HALF_UP))
              .append(", \"variance\": ").append(variance.setScale(2, RoundingMode.HALF_UP))
              .append(", \"achieved_pct\": ").append(achievedPct)
              .append("}");
            if (i < targetRows.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ],\n");

        sb.append("  \"report_date\": \"").append(today).append("\"\n");
        sb.append("}");

        return sb.toString();
    }
}
