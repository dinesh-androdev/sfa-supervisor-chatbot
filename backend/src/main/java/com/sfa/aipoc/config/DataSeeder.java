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
    private final OutletRepository outletRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (routeRepository.count() > 0) {
            log.info("Data already seeded, skipping.");
            return;
        }

        log.info("Seeding demo data...");

        // Routes
        Route north = routeRepository.save(new Route("North Route"));
        Route south = routeRepository.save(new Route("South Route"));
        Route east = routeRepository.save(new Route("East Route"));

        // Salesmen (North has 2)
        Salesman raj = salesmanRepository.save(new Salesman("Raj Kumar", north));
        Salesman priya = salesmanRepository.save(new Salesman("Priya Sharma", north));
        Salesman ahmed = salesmanRepository.save(new Salesman("Ahmed Hassan", south));
        Salesman david = salesmanRepository.save(new Salesman("David Lee", east));

        // Outlets — 15 across routes
        List<Outlet> northOutlets = List.of(
                outletRepository.save(new Outlet("City Supermart", "Supermarket", north)),
                outletRepository.save(new Outlet("Quick Stop Grocery", "Convenience Store", north)),
                outletRepository.save(new Outlet("North Pharmacy", "Pharmacy", north)),
                outletRepository.save(new Outlet("Plaza Minimart", "Convenience Store", north)),
                outletRepository.save(new Outlet("Wellness Chemist", "Pharmacy", north))
        );

        List<Outlet> southOutlets = List.of(
                outletRepository.save(new Outlet("Metro Mart", "Supermarket", south)),
                outletRepository.save(new Outlet("City Kiosk", "Convenience Store", south)),
                outletRepository.save(new Outlet("Sun Pharmacy", "Pharmacy", south)),
                outletRepository.save(new Outlet("South Star Store", "Supermarket", south)),
                outletRepository.save(new Outlet("Corner Shop", "Convenience Store", south))
        );

        List<Outlet> eastOutlets = List.of(
                outletRepository.save(new Outlet("East End Superstore", "Supermarket", east)),
                outletRepository.save(new Outlet("Fresh Mart", "Supermarket", east)),
                outletRepository.save(new Outlet("Valley Kiosk", "Convenience Store", east)),
                outletRepository.save(new Outlet("East Pharmacy Plus", "Pharmacy", east)),
                outletRepository.save(new Outlet("Sunrise Minimart", "Convenience Store", east))
        );

        // Products
        Product cola330 = productRepository.save(new Product("Cola 330ml", "Beverages", new BigDecimal("1.20")));
        Product cola15l = productRepository.save(new Product("Cola 1.5L", "Beverages", new BigDecimal("2.50")));
        Product orangeJuice = productRepository.save(new Product("Orange Juice 1L", "Beverages", new BigDecimal("3.00")));
        Product water = productRepository.save(new Product("Water 500ml", "Beverages", new BigDecimal("0.80")));
        Product energyDrink = productRepository.save(new Product("Energy Drink 250ml", "Beverages", new BigDecimal("2.20")));
        Product chips = productRepository.save(new Product("Chips 100g", "Snacks", new BigDecimal("1.50")));

        List<Product> products = List.of(cola330, cola15l, orangeJuice, water, energyDrink, chips);

        LocalDate today = LocalDate.now();
        Random random = new Random(42);

        // North outlets — Raj covers 3, Priya covers 2
        // Most order regularly, 1 has gap in last 30 days
        seedOutletOrders(northOutlets.get(0), raj, products, today, 90, 3, 0.85, random);
        seedOutletOrders(northOutlets.get(1), raj, products, today, 90, 5, 0.90, random);
        seedOutletOrders(northOutlets.get(2), raj, products, today, 90, 7, 0.80, random);
        seedOutletOrders(northOutlets.get(3), priya, products, today, 90, 4, 0.88, random);
        seedOutletOrders(northOutlets.get(4), priya, products, today, 60, 6, 0.70, random); // last order ~60 days ago

        // South outlets — Ahmed covers all 5
        // Metro Mart, City Kiosk, Sun Pharmacy have zero orders in last 30 days
        seedOutletOrders(southOutlets.get(0), ahmed, products, today, 90, 35, 0.0, random);  // last order > 30 days ago
        seedOutletOrders(southOutlets.get(1), ahmed, products, today, 90, 40, 0.0, random);  // last order > 30 days ago
        seedOutletOrders(southOutlets.get(2), ahmed, products, today, 90, 45, 0.0, random);  // last order > 30 days ago
        seedOutletOrders(southOutlets.get(3), ahmed, products, today, 90, 4, 0.85, random);
        seedOutletOrders(southOutlets.get(4), ahmed, products, today, 90, 6, 0.78, random);

        // East outlets — David covers all 5, high performer
        seedOutletOrders(eastOutlets.get(0), david, products, today, 90, 3, 0.95, random);
        seedOutletOrders(eastOutlets.get(1), david, products, today, 90, 4, 0.92, random);
        seedOutletOrders(eastOutlets.get(2), david, products, today, 90, 6, 0.88, random);
        seedOutletOrders(eastOutlets.get(3), david, products, today, 90, 5, 0.90, random);
        seedOutletOrders(eastOutlets.get(4), david, products, today, 90, 7, 0.85, random);

        log.info("Seeding complete. {} orders created.", orderRepository.count());
    }

    private void seedOutletOrders(Outlet outlet, Salesman salesman, List<Product> products,
                                   LocalDate today, int daysAgoStart, int intervalDays,
                                   double recentFraction, Random random) {
        // recentFraction = 0.0 means no orders in last 30 days; > 0 means orders within last 30 days
        LocalDate cursor = today.minusDays(daysAgoStart);
        LocalDate cutoff = today.minusDays(30);

        while (cursor.isBefore(today.minusDays(recentFraction > 0 ? 0 : 31))) {
            if (recentFraction == 0.0 && cursor.isAfter(cutoff)) {
                break;
            }

            // Randomise interval slightly
            int jitter = random.nextInt(3) - 1;
            int step = Math.max(1, intervalDays + jitter);

            BigDecimal total = BigDecimal.ZERO;
            Order order = orderRepository.save(new Order(outlet, salesman, cursor, BigDecimal.ZERO));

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

            cursor = cursor.plusDays(step);
        }
    }
}
