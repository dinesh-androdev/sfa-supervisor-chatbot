"""
train_vanna.py — Trains Vanna AI with the sfa_sales schema, business context,
and sample question-SQL pairs so it can answer natural-language sales queries.

Run after seed_db.py, before starting server.py:
    python train_vanna.py
"""

import os
from dotenv import load_dotenv
from vanna_client import get_vanna

load_dotenv()


def main():
    vn = get_vanna()
    print("Connected to MySQL. Starting training...")

    # ── 1. DDL ─────────────────────────────────────────────────────────────────
    ddl_statements = [
        """
        CREATE TABLE route (
            id   INT AUTO_INCREMENT PRIMARY KEY,
            name VARCHAR(100) NOT NULL UNIQUE
        )
        """,
        """
        CREATE TABLE salesman (
            id       INT AUTO_INCREMENT PRIMARY KEY,
            name     VARCHAR(100) NOT NULL,
            route_id INT NOT NULL,
            FOREIGN KEY (route_id) REFERENCES route(id)
        )
        """,
        """
        CREATE TABLE outlet (
            id       INT AUTO_INCREMENT PRIMARY KEY,
            name     VARCHAR(100) NOT NULL,
            type     VARCHAR(50)  NOT NULL,
            route_id INT NOT NULL,
            FOREIGN KEY (route_id) REFERENCES route(id)
        )
        """,
        """
        CREATE TABLE product (
            id         INT AUTO_INCREMENT PRIMARY KEY,
            name       VARCHAR(100)  NOT NULL,
            category   VARCHAR(50)   NOT NULL,
            unit_price DECIMAL(10,2) NOT NULL
        )
        """,
        """
        CREATE TABLE sales_order (
            id           INT AUTO_INCREMENT PRIMARY KEY,
            outlet_id    INT           NOT NULL,
            salesman_id  INT           NOT NULL,
            order_date   DATE          NOT NULL,
            total_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
            FOREIGN KEY (outlet_id)   REFERENCES outlet(id),
            FOREIGN KEY (salesman_id) REFERENCES salesman(id)
        )
        """,
        """
        CREATE TABLE order_item (
            id         INT AUTO_INCREMENT PRIMARY KEY,
            order_id   INT           NOT NULL,
            product_id INT           NOT NULL,
            quantity   INT           NOT NULL,
            unit_price DECIMAL(10,2) NOT NULL,
            FOREIGN KEY (order_id)   REFERENCES sales_order(id),
            FOREIGN KEY (product_id) REFERENCES product(id)
        )
        """,
    ]

    for ddl in ddl_statements:
        vn.train(ddl=ddl.strip())
        print("  [DDL trained]", ddl.strip().split("\n")[0])

    # ── 2. Business documentation ───────────────────────────────────────────────
    docs = [
        "The system tracks a Sales Force Automation (SFA) platform with 3 routes: "
        "North Route, South Route, and East Route.",

        "Salesmen travel routes visiting outlets (stores) to take orders. "
        "Each salesman is assigned to one route.",

        "Outlets are stores visited by salesmen. Each outlet belongs to one route. "
        "Outlet types include: Supermarket, Convenience Store, and Pharmacy.",

        "South Route outlets (Metro Mart, City Kiosk, Sun Pharmacy, South Star Store, Corner Shop) "
        "have not received any orders in the last 30 days — they are considered inactive.",

        "David Lee on East Route is the highest-performing salesman by revenue and order count.",

        "The table for orders is named 'sales_order' (not 'order') because 'order' is a "
        "reserved keyword in MySQL.",

        "revenue = SUM(sales_order.total_amount). "
        "Order count = COUNT(sales_order.id). "
        "Always JOIN salesman and route when grouping salesman performance.",

        "To find inactive outlets, check that the outlet_id does not appear in sales_order "
        "with order_date >= DATE_SUB(CURDATE(), INTERVAL 30 DAY).",

        "Products belong to categories: Beverages (Cola 330ml, Cola 1.5L, Orange Juice 1L, "
        "Water 500ml, Energy Drink 250ml) and Snacks (Chips 100g).",

        "Use CURDATE() for today's date in MySQL. "
        "Use DATE_SUB(CURDATE(), INTERVAL N DAY) to go back N days. "
        "Use YEARWEEK(order_date) to group by week.",
    ]

    for doc in docs:
        vn.train(documentation=doc)
        print(f"  [Doc trained] {doc[:60]}...")

    # ── 3. Sample question-SQL pairs ────────────────────────────────────────────
    qa_pairs = [
        (
            "Who is the best performing salesman by total revenue?",
            """
            SELECT s.name, r.name AS route,
                   SUM(o.total_amount) AS total_revenue,
                   COUNT(o.id) AS total_orders
            FROM salesman s
            JOIN route r ON s.route_id = r.id
            JOIN sales_order o ON o.salesman_id = s.id
            GROUP BY s.id, s.name, r.name
            ORDER BY total_revenue DESC
            LIMIT 1
            """,
        ),
        (
            "Which outlets have been inactive for the last 30 days?",
            """
            SELECT o.name, o.type, r.name AS route,
                   MAX(so.order_date) AS last_order_date
            FROM outlet o
            JOIN route r ON o.route_id = r.id
            LEFT JOIN sales_order so ON so.outlet_id = o.id
            GROUP BY o.id, o.name, o.type, r.name
            HAVING MAX(so.order_date) < DATE_SUB(CURDATE(), INTERVAL 30 DAY)
               OR MAX(so.order_date) IS NULL
            ORDER BY last_order_date ASC
            """,
        ),
        (
            "What is the total revenue per route?",
            """
            SELECT r.name AS route,
                   SUM(so.total_amount) AS total_revenue,
                   COUNT(so.id) AS total_orders
            FROM route r
            JOIN outlet o ON o.route_id = r.id
            JOIN sales_order so ON so.outlet_id = o.id
            GROUP BY r.id, r.name
            ORDER BY total_revenue DESC
            """,
        ),
        (
            "Which route is underperforming this month?",
            """
            SELECT r.name AS route,
                   SUM(so.total_amount) AS revenue_this_month,
                   COUNT(so.id) AS orders_this_month
            FROM route r
            JOIN outlet o ON o.route_id = r.id
            JOIN sales_order so ON so.outlet_id = o.id
            WHERE so.order_date >= DATE_FORMAT(CURDATE(), '%Y-%m-01')
            GROUP BY r.id, r.name
            ORDER BY revenue_this_month ASC
            LIMIT 1
            """,
        ),
        (
            "Compare salesman performance this week",
            """
            SELECT s.name, r.name AS route,
                   SUM(so.total_amount) AS revenue,
                   COUNT(so.id) AS orders
            FROM salesman s
            JOIN route r ON s.route_id = r.id
            JOIN sales_order so ON so.salesman_id = s.id
            WHERE YEARWEEK(so.order_date, 1) = YEARWEEK(CURDATE(), 1)
            GROUP BY s.id, s.name, r.name
            ORDER BY revenue DESC
            """,
        ),
        (
            "Who has the highest revenue today?",
            """
            SELECT s.name, r.name AS route,
                   SUM(so.total_amount) AS revenue,
                   COUNT(so.id) AS orders
            FROM salesman s
            JOIN route r ON s.route_id = r.id
            JOIN sales_order so ON so.salesman_id = s.id
            WHERE so.order_date = CURDATE()
            GROUP BY s.id, s.name, r.name
            ORDER BY revenue DESC
            """,
        ),
        (
            "What are the top selling products by quantity?",
            """
            SELECT p.name, p.category,
                   SUM(oi.quantity) AS total_quantity,
                   SUM(oi.quantity * oi.unit_price) AS total_revenue
            FROM product p
            JOIN order_item oi ON oi.product_id = p.id
            GROUP BY p.id, p.name, p.category
            ORDER BY total_quantity DESC
            """,
        ),
        (
            "Show daily sales for the last 7 days",
            """
            SELECT so.order_date,
                   SUM(so.total_amount) AS daily_revenue,
                   COUNT(so.id) AS orders
            FROM sales_order so
            WHERE so.order_date >= DATE_SUB(CURDATE(), INTERVAL 7 DAY)
            GROUP BY so.order_date
            ORDER BY so.order_date DESC
            """,
        ),
        (
            "Which salesman covers the South Route?",
            """
            SELECT s.name, r.name AS route
            FROM salesman s
            JOIN route r ON s.route_id = r.id
            WHERE r.name = 'South Route'
            """,
        ),
        (
            "How many outlets are there per route?",
            """
            SELECT r.name AS route, COUNT(o.id) AS outlet_count
            FROM route r
            JOIN outlet o ON o.route_id = r.id
            GROUP BY r.id, r.name
            ORDER BY outlet_count DESC
            """,
        ),
        (
            "What is the revenue for each salesman in the last 30 days?",
            """
            SELECT s.name, r.name AS route,
                   SUM(so.total_amount) AS revenue,
                   COUNT(so.id) AS orders
            FROM salesman s
            JOIN route r ON s.route_id = r.id
            JOIN sales_order so ON so.salesman_id = s.id
            WHERE so.order_date >= DATE_SUB(CURDATE(), INTERVAL 30 DAY)
            GROUP BY s.id, s.name, r.name
            ORDER BY revenue DESC
            """,
        ),
    ]

    for question, sql in qa_pairs:
        vn.train(question=question, sql=sql.strip())
        print(f"  [Q&A trained] {question}")

    print(f"\nTraining complete. {len(ddl_statements)} DDLs, {len(docs)} docs, {len(qa_pairs)} Q&A pairs.")


if __name__ == "__main__":
    main()
