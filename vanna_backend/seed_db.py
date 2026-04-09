"""
seed_db.py — Creates the sfa_sales MySQL schema and seeds demo data.
Run once before starting the server:  python seed_db.py
"""

import os
import random
from datetime import date, timedelta
from dotenv import load_dotenv
import pymysql

load_dotenv()

DB_CONFIG = {
    "host":     os.getenv("MYSQL_HOST", "localhost"),
    "port":     int(os.getenv("MYSQL_PORT", "3306")),
    "user":     os.getenv("MYSQL_USER", "root"),
    "password": os.getenv("MYSQL_PASSWORD", ""),
    "charset":  "utf8mb4",
}
DB_NAME = os.getenv("MYSQL_DATABASE", "sfa_sales")

# ── DDL ────────────────────────────────────────────────────────────────────────

SCHEMA_SQL = [
    f"CREATE DATABASE IF NOT EXISTS `{DB_NAME}` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci",
    f"USE `{DB_NAME}`",
    """
    CREATE TABLE IF NOT EXISTS route (
        id   INT AUTO_INCREMENT PRIMARY KEY,
        name VARCHAR(100) NOT NULL UNIQUE
    ) ENGINE=InnoDB
    """,
    """
    CREATE TABLE IF NOT EXISTS salesman (
        id       INT AUTO_INCREMENT PRIMARY KEY,
        name     VARCHAR(100) NOT NULL,
        route_id INT NOT NULL,
        FOREIGN KEY (route_id) REFERENCES route(id)
    ) ENGINE=InnoDB
    """,
    """
    CREATE TABLE IF NOT EXISTS outlet (
        id       INT AUTO_INCREMENT PRIMARY KEY,
        name     VARCHAR(100) NOT NULL,
        type     VARCHAR(50)  NOT NULL,
        route_id INT NOT NULL,
        FOREIGN KEY (route_id) REFERENCES route(id)
    ) ENGINE=InnoDB
    """,
    """
    CREATE TABLE IF NOT EXISTS product (
        id         INT AUTO_INCREMENT PRIMARY KEY,
        name       VARCHAR(100)   NOT NULL,
        category   VARCHAR(50)    NOT NULL,
        unit_price DECIMAL(10,2)  NOT NULL
    ) ENGINE=InnoDB
    """,
    """
    CREATE TABLE IF NOT EXISTS sales_order (
        id           INT AUTO_INCREMENT PRIMARY KEY,
        outlet_id    INT           NOT NULL,
        salesman_id  INT           NOT NULL,
        order_date   DATE          NOT NULL,
        total_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
        FOREIGN KEY (outlet_id)   REFERENCES outlet(id),
        FOREIGN KEY (salesman_id) REFERENCES salesman(id)
    ) ENGINE=InnoDB
    """,
    """
    CREATE TABLE IF NOT EXISTS order_item (
        id          INT AUTO_INCREMENT PRIMARY KEY,
        order_id    INT           NOT NULL,
        product_id  INT           NOT NULL,
        quantity    INT           NOT NULL,
        unit_price  DECIMAL(10,2) NOT NULL,
        FOREIGN KEY (order_id)   REFERENCES sales_order(id),
        FOREIGN KEY (product_id) REFERENCES product(id)
    ) ENGINE=InnoDB
    """,
]

# ── Seed data definitions ───────────────────────────────────────────────────────

ROUTES = ["North Route", "South Route", "East Route"]

SALESMEN = [
    ("Raj Kumar",    "North Route"),
    ("Priya Sharma", "North Route"),
    ("Ahmed Hassan", "South Route"),
    ("David Lee",    "East Route"),
]

OUTLETS = [
    # (name, type, route)
    ("City Supermart",       "Supermarket",       "North Route"),
    ("Quick Stop Grocery",   "Convenience Store", "North Route"),
    ("North Pharmacy",       "Pharmacy",          "North Route"),
    ("Plaza Minimart",       "Convenience Store", "North Route"),
    ("Wellness Chemist",     "Pharmacy",          "North Route"),
    ("Metro Mart",           "Supermarket",       "South Route"),
    ("City Kiosk",           "Convenience Store", "South Route"),
    ("Sun Pharmacy",         "Pharmacy",          "South Route"),
    ("South Star Store",     "Convenience Store", "South Route"),
    ("Corner Shop",          "Convenience Store", "South Route"),
    ("East End Superstore",  "Supermarket",       "East Route"),
    ("Fresh Mart",           "Supermarket",       "East Route"),
    ("Valley Kiosk",         "Convenience Store", "East Route"),
    ("East Pharmacy Plus",   "Pharmacy",          "East Route"),
    ("Sunrise Minimart",     "Convenience Store", "East Route"),
]

PRODUCTS = [
    # (name, category, unit_price)
    ("Cola 330ml",        "Beverages", 1.20),
    ("Cola 1.5L",         "Beverages", 2.50),
    ("Orange Juice 1L",   "Beverages", 3.00),
    ("Water 500ml",       "Beverages", 0.80),
    ("Energy Drink 250ml","Beverages", 2.20),
    ("Chips 100g",        "Snacks",    1.50),
]


def make_order_dates(route_name: str, outlet_name: str, today: date) -> list[date]:
    """
    Generate a list of order dates for an outlet over the last 90 days.
    South Route outlets only have orders > 30 days ago (inactive demo).
    """
    dates = []
    # South Route: orders only between 90 and 31 days ago
    if route_name == "South Route":
        start = today - timedelta(days=90)
        end   = today - timedelta(days=31)
    else:
        start = today - timedelta(days=90)
        end   = today

    # East Route / David Lee outlets → higher frequency
    interval = 3 if route_name == "East Route" else 5
    jitter   = 2

    current = start
    while current <= end:
        dates.append(current)
        current += timedelta(days=interval + random.randint(0, jitter))
    return dates


def seed(conn, cursor, today: date):
    # Routes
    route_id = {}
    for r in ROUTES:
        cursor.execute("INSERT IGNORE INTO route (name) VALUES (%s)", (r,))
        cursor.execute("SELECT id FROM route WHERE name=%s", (r,))
        route_id[r] = cursor.fetchone()[0]

    # Salesmen
    salesman_id = {}
    for (name, route) in SALESMEN:
        cursor.execute(
            "INSERT IGNORE INTO salesman (name, route_id) VALUES (%s, %s)",
            (name, route_id[route])
        )
        cursor.execute("SELECT id FROM salesman WHERE name=%s", (name,))
        salesman_id[name] = cursor.fetchone()[0]

    # Outlets
    outlet_id = {}
    for (name, otype, route) in OUTLETS:
        cursor.execute(
            "INSERT IGNORE INTO outlet (name, type, route_id) VALUES (%s, %s, %s)",
            (name, otype, route_id[route])
        )
        cursor.execute("SELECT id FROM outlet WHERE name=%s", (name,))
        outlet_id[name] = cursor.fetchone()[0]

    # Products
    product_data = {}  # name → (id, unit_price)
    for (name, cat, price) in PRODUCTS:
        cursor.execute(
            "INSERT IGNORE INTO product (name, category, unit_price) VALUES (%s, %s, %s)",
            (name, cat, price)
        )
        cursor.execute("SELECT id, unit_price FROM product WHERE name=%s", (name,))
        row = cursor.fetchone()
        product_data[name] = (row[0], float(row[1]))

    # Map outlets to their salesmen
    outlet_to_salesman = {}
    north_outlets = [n for (n, _, r) in OUTLETS if r == "North Route"]
    south_outlets = [n for (n, _, r) in OUTLETS if r == "South Route"]
    east_outlets  = [n for (n, _, r) in OUTLETS if r == "East Route"]

    for n in north_outlets:
        outlet_to_salesman[n] = random.choice(["Raj Kumar", "Priya Sharma"])
    for n in south_outlets:
        outlet_to_salesman[n] = "Ahmed Hassan"
    for n in east_outlets:
        outlet_to_salesman[n] = "David Lee"

    product_list = list(product_data.keys())

    # Orders
    for (outlet_name, _, route_name) in OUTLETS:
        oid = outlet_id[outlet_name]
        sid = salesman_id[outlet_to_salesman[outlet_name]]
        order_dates = make_order_dates(route_name, outlet_name, today)

        for odate in order_dates:
            cursor.execute(
                "INSERT INTO sales_order (outlet_id, salesman_id, order_date, total_amount) "
                "VALUES (%s, %s, %s, 0)",
                (oid, sid, odate)
            )
            order_id = cursor.lastrowid
            total = 0.0
            n_items = random.randint(2, 4)
            chosen_products = random.sample(product_list, n_items)
            for pname in chosen_products:
                pid, uprice = product_data[pname]
                qty = random.randint(5, 50)
                cursor.execute(
                    "INSERT INTO order_item (order_id, product_id, quantity, unit_price) "
                    "VALUES (%s, %s, %s, %s)",
                    (order_id, pid, qty, uprice)
                )
                total += qty * uprice
            cursor.execute(
                "UPDATE sales_order SET total_amount=%s WHERE id=%s",
                (round(total, 2), order_id)
            )

    conn.commit()


def main():
    today = date.today()
    print(f"Seeding database '{DB_NAME}' on {today}...")

    # Connect without DB first to create it
    conn = pymysql.connect(**DB_CONFIG)
    try:
        with conn.cursor() as cur:
            for stmt in SCHEMA_SQL:
                cur.execute(stmt)
        conn.commit()

        # Check if already seeded
        with conn.cursor() as cur:
            cur.execute(f"USE `{DB_NAME}`")
            cur.execute("SELECT COUNT(*) FROM sales_order")
            count = cur.fetchone()[0]
            if count > 0:
                print(f"Database already has {count} orders. Skipping seed.")
                return

        with conn.cursor() as cur:
            cur.execute(f"USE `{DB_NAME}`")
            seed(conn, cur, today)

        with conn.cursor() as cur:
            cur.execute("SELECT COUNT(*) FROM sales_order")
            total = cur.fetchone()[0]
        print(f"Done. {total} orders created.")
    finally:
        conn.close()


if __name__ == "__main__":
    random.seed(42)
    main()
