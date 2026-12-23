import os
import shutil
import sqlite3
import time
import uuid

SOURCE = "screenshots/perf-base.db"
BRANDS = ["Sony", "Anker", "Dyson", "Logitech", "Xiaomi", "Apple", "Huawei", "Nike", "Midea", "Philips"]
TYPES = ["耳机", "充电器", "吸尘器", "鼠标", "手机", "手表", "鞋", "电饭煲", "台灯", "键盘"]
NOW = int(time.time() * 1000)


def seed(target_count: int, output: str):
    shutil.copyfile(SOURCE, output)
    con = sqlite3.connect(output)
    groups = con.execute("select count(distinct groupId) from products").fetchone()[0]
    next_id = con.execute("select coalesce(max(id), 0) + 1 from products").fetchone()[0]
    if groups < target_count:
        for index in range(groups, target_count):
            group = str(uuid.uuid4())
            product_id = next_id
            next_id += 1
            created = NOW - (index % 30) * 86_400_000
            image = f"/data/user/0/com.lowprice.app/files/product_images/p{index % 200}.jpg"
            name = f"{BRANDS[index % len(BRANDS)]} {TYPES[index % len(TYPES)]} #{index + 1:04d}"
            tag = "#数码" if index % 4 == 0 else ""
            merchant = f"商家{index % 3 + 1}" if index % 2 == 0 else ""
            con.execute(
                "insert into products (id,name,imagePath,platform,productUrl,createdAt,updatedAt,groupId,specName,quantity,merchant,tag) "
                "values (?,?,?,?,?,?,?,?,?,?,?,?)",
                (product_id, name, image, ["taobao", "pdd", "jd", "other"][index % 4],
                 "", created, created, group, "Standard", 1.0, merchant, tag),
            )
            con.execute(
                "insert into price_records (productId,priceCents,recordedAt,note,createdAt,source) values (?,?,?,?,?,?)",
                (product_id, 1000 + (index * 137) % 50000, created, "", created,
                 ["", "百亿补贴", "淘金币", "神券"][index % 4]),
            )
    con.commit()
    print(output, "products", con.execute("select count(distinct groupId) from products").fetchone()[0],
          "rows", con.execute("select count(*) from products").fetchone()[0],
          "records", con.execute("select count(*) from price_records").fetchone()[0])
    con.close()


seed(300, "screenshots/perf-300.db")
seed(500, "screenshots/perf-500.db")
