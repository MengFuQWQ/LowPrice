import sqlite3

path = "screenshots/perf-base.db"
con = sqlite3.connect(path)
rows = con.execute("select id, imagePath from products where imagePath <> ''").fetchall()
for product_id, image_path in rows:
    name = image_path.rsplit("/", 1)[-1]
    con.execute(
        "update products set imagePath = ? where id = ?",
        ("/data/user/0/com.lowprice.app/files/product_images/" + name, product_id),
    )
con.commit()
print("updated", len(rows))
print(con.execute("select imagePath from products where imagePath <> '' limit 1").fetchone())
con.close()

# no-image copy is the same schema; keep it untouched
