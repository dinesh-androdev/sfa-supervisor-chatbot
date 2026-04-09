package com.sfa.aipoc.config;

import com.sfa.aipoc.entity.*;
import com.sfa.aipoc.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements ApplicationRunner {

    private final RouteRepository routeRepository;
    private final SalesmanRepository salesmanRepository;
    private final SalesmanRouteRepository salesmanRouteRepository;
    private final OutletRepository outletRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final VisitRepository visitRepository;
    private final SalesmanTargetRepository salesmanTargetRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (routeRepository.count() > 0) {
            log.info("Data already seeded, skipping.");
            return;
        }

        log.info("Seeding demo data...");

        // 4 routes — one per salesman (unique constraint: one route = one salesman)
        Route north     = routeRepository.save(new Route("North Route"));
        Route northwest = routeRepository.save(new Route("Northwest Route"));
        Route south     = routeRepository.save(new Route("South Route"));
        Route east      = routeRepository.save(new Route("East Route"));

        // Salesmen — no route FK; assigned via SalesmanRoute mapping table
        Salesman raj   = salesmanRepository.save(new Salesman("Raj Kumar"));
        Salesman priya = salesmanRepository.save(new Salesman("Priya Sharma"));
        Salesman ahmed = salesmanRepository.save(new Salesman("Ahmed Hassan"));
        Salesman david = salesmanRepository.save(new Salesman("David Lee"));

        // Inactive salesman — former employee
        Salesman sara = salesmanRepository.save(new Salesman("Sara Tan"));
        sara.setActive(false);
        salesmanRepository.save(sara);

        // SalesmanRoute mappings — each route maps to exactly one salesman (unique on route_id)
        // One salesman can cover multiple routes (demonstrated by being able to add extra rows for same salesman)
        salesmanRouteRepository.save(new SalesmanRoute(raj,   north));
        salesmanRouteRepository.save(new SalesmanRoute(priya, northwest));
        salesmanRouteRepository.save(new SalesmanRoute(ahmed, south));
        salesmanRouteRepository.save(new SalesmanRoute(david, east));

        // Outlets — 5 per route
        List<Outlet> northOutlets = List.of(
                outletRepository.save(new Outlet("City Supermart",     "Supermarket",      north)),
                outletRepository.save(new Outlet("Quick Stop Grocery", "Convenience Store", north)),
                outletRepository.save(new Outlet("North Pharmacy",     "Pharmacy",          north))
        );

        List<Outlet> northwestOutlets = List.of(
                outletRepository.save(new Outlet("Plaza Minimart",   "Convenience Store", northwest)),
                outletRepository.save(new Outlet("Wellness Chemist", "Pharmacy",          northwest))
        );

        List<Outlet> southOutlets = List.of(
                outletRepository.save(new Outlet("Metro Mart",       "Supermarket",       south)),
                outletRepository.save(new Outlet("City Kiosk",       "Convenience Store", south)),
                outletRepository.save(new Outlet("Sun Pharmacy",     "Pharmacy",          south)),
                outletRepository.save(new Outlet("South Star Store", "Supermarket",       south)),
                outletRepository.save(new Outlet("Corner Shop",      "Convenience Store", south))
        );

        List<Outlet> eastOutlets = List.of(
                outletRepository.save(new Outlet("East End Superstore", "Supermarket",       east)),
                outletRepository.save(new Outlet("Fresh Mart",          "Supermarket",       east)),
                outletRepository.save(new Outlet("Valley Kiosk",        "Convenience Store", east)),
                outletRepository.save(new Outlet("East Pharmacy Plus",  "Pharmacy",          east)),
                outletRepository.save(new Outlet("Sunrise Minimart",    "Convenience Store", east))
        );

        // Inactive outlet — closed down
        Outlet oldWarehouse = outletRepository.save(new Outlet("Old Warehouse", "Convenience Store", east));
        oldWarehouse.setActive(false);
        outletRepository.save(oldWarehouse);

        // Products
        Product cola330     = productRepository.save(new Product("Cola 330ml",         "Beverages", new BigDecimal("1.20")));
        Product cola15l     = productRepository.save(new Product("Cola 1.5L",           "Beverages", new BigDecimal("2.50")));
        Product orangeJuice = productRepository.save(new Product("Orange Juice 1L",    "Beverages", new BigDecimal("3.00")));
        Product water       = productRepository.save(new Product("Water 500ml",        "Beverages", new BigDecimal("0.80")));
        Product energyDrink = productRepository.save(new Product("Energy Drink 250ml", "Beverages", new BigDecimal("2.20")));
        Product chips       = productRepository.save(new Product("Chips 100g",          "Snacks",    new BigDecimal("1.50")));

        List<Product> products = List.of(cola330, cola15l, orangeJuice, water, energyDrink, chips);

        LocalDate today = LocalDate.now();
        Random random = new Random(42);

        // North outlets — Raj
        seedOutletOrders(northOutlets.get(0), raj, products, today, 90, 3, 0.85, random);
        seedOutletOrders(northOutlets.get(1), raj, products, today, 90, 5, 0.90, random);
        seedOutletOrders(northOutlets.get(2), raj, products, today, 90, 7, 0.80, random);

        // Northwest outlets — Priya
        seedOutletOrders(northwestOutlets.get(0), priya, products, today, 90, 4, 0.88, random);
        seedOutletOrders(northwestOutlets.get(1), priya, products, today, 60, 6, 0.70, random);

        // South outlets — Ahmed; Metro Mart, City Kiosk, Sun Pharmacy have no orders in last 30 days
        seedOutletOrders(southOutlets.get(0), ahmed, products, today, 90, 35, 0.0,  random);
        seedOutletOrders(southOutlets.get(1), ahmed, products, today, 90, 40, 0.0,  random);
        seedOutletOrders(southOutlets.get(2), ahmed, products, today, 90, 45, 0.0,  random);
        seedOutletOrders(southOutlets.get(3), ahmed, products, today, 90, 4,  0.85, random);
        seedOutletOrders(southOutlets.get(4), ahmed, products, today, 90, 6,  0.78, random);

        // East outlets — David, high performer
        seedOutletOrders(eastOutlets.get(0), david, products, today, 90, 3, 0.95, random);
        seedOutletOrders(eastOutlets.get(1), david, products, today, 90, 4, 0.92, random);
        seedOutletOrders(eastOutlets.get(2), david, products, today, 90, 6, 0.88, random);
        seedOutletOrders(eastOutlets.get(3), david, products, today, 90, 5, 0.90, random);
        seedOutletOrders(eastOutlets.get(4), david, products, today, 90, 7, 0.85, random);

        // Extra no-order visits for compliance gaps
        seedNoOrderVisits(raj,   northOutlets,     today, 90, random);
        seedNoOrderVisits(priya, northwestOutlets, today, 90, random);
        seedNoOrderVisits(ahmed, southOutlets,     today, 90, random);
        seedNoOrderVisits(david, eastOutlets,      today, 90, random);

        // Monthly targets (last 3 months + current month)
        seedTargets(raj,   new BigDecimal("8000"),  today);
        seedTargets(priya, new BigDecimal("6000"),  today);
        seedTargets(ahmed, new BigDecimal("7000"),  today);
        seedTargets(david, new BigDecimal("10000"), today);

        log.info("Seeding complete. {} orders, {} visits, {} targets, {} salesman-route mappings created.",
                orderRepository.count(), visitRepository.count(),
                salesmanTargetRepository.count(), salesmanRouteRepository.count());
    }

    private void seedOutletOrders(Outlet outlet, Salesman salesman, List<Product> products,
                                   LocalDate today, int daysAgoStart, int intervalDays,
                                   double recentFraction, Random random) {
        LocalDate cursor = today.minusDays(daysAgoStart);
        LocalDate cutoff = today.minusDays(30);
        LocalDate deliveredCutoff = today.minusDays(14);

        while (cursor.isBefore(today.minusDays(recentFraction > 0 ? 0 : 31))) {
            if (recentFraction == 0.0 && cursor.isAfter(cutoff)) {
                break;
            }

            int jitter = random.nextInt(3) - 1;
            int step = Math.max(1, intervalDays + jitter);

            String status = cursor.isBefore(deliveredCutoff) ? "DELIVERED" : "CONFIRMED";

            BigDecimal total = BigDecimal.ZERO;
            Order order = orderRepository.save(new Order(outlet, salesman, cursor, BigDecimal.ZERO, status));

            int itemCount = 2 + random.nextInt(4);
            List<Product> shuffled = new ArrayList<>(products);
            Collections.shuffle(shuffled, random);

            for (int i = 0; i < itemCount; i++) {
                Product p = shuffled.get(i % shuffled.size());
                int qty = 5 + random.nextInt(46); // 5–50
                BigDecimal lineTotal = p.getUnitPrice().multiply(BigDecimal.valueOf(qty));
                orderItemRepository.save(new OrderItem(order, p, qty, p.getUnitPrice()));
                total = total.add(lineTotal);
            }

            order.setTotalAmount(total);
            orderRepository.save(order);

            visitRepository.save(new Visit(salesman, outlet, cursor, true));

            cursor = cursor.plusDays(step);
        }
    }

    private void seedNoOrderVisits(Salesman salesman, List<Outlet> outlets, LocalDate today,
                                    int daysBack, Random random) {
        LocalDate cursor = today.minusDays(daysBack);
        while (cursor.isBefore(today)) {
            Outlet outlet = outlets.get(random.nextInt(outlets.size()));
            visitRepository.save(new Visit(salesman, outlet, cursor, false));
            cursor = cursor.plusDays(3 + random.nextInt(2));
        }
    }

    private void seedTargets(Salesman salesman, BigDecimal monthlyTarget, LocalDate today) {
        for (int i = 3; i >= 0; i--) {
            LocalDate month = today.minusMonths(i);
            salesmanTargetRepository.save(
                    new SalesmanTarget(salesman, month.getMonthValue(), month.getYear(), monthlyTarget));
        }
    }
}
