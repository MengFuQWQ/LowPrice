import sqlite3, sys, uuid, random, datetime, os

db = r"screenshots\perf-base.db"
c = sqlite3.connect(db)
for name in ("products", "price_records"):
    row = c.execute("select sql from sqlite_master where name=?", (name,)).fetchone()
    print(name, row[0] if row else "MISSING")
print("products", c.execute("select count(*) from products").fetchone()[0])
print("records", c.execute("select count(*) from price_records").fetchone()[0])
