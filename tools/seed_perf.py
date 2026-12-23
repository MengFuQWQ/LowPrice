import sqlite3, os, shutil, uuid, random, datetime, time

root = "screenshots/perf-images"
os.makedirs(root, exist_ok=True)
src = os.path.join(root, "p0.jpg")
for i in range(200):
    dst = os.path.join(root, f"p{i}.jpg")
    if not os.path.exists(dst):
        shutil.copyfile(src, dst)

db = "screenshots/perf-base.db"
c = sqlite3.connect(db)
now = int(time.time() * 1000)
groups = []
# Existing two rows form one group; keep them.
existing = c.execute("select distinct groupId from products").fetchall()
for (g,) in existing:
    groups.append(g)

base_names = ["Sony WH-1000XM5", "AirPods Pro 2", "Nintendo Switch 2", "Kindle Paperwhite",
              "Xiaomi 15", "Anker 737", "Logitech MX Master 3S", "Dyson V15"]
for i in range(200):
    gid = str(uuid.uuid4())
    groups.append(gid)
    name = f"{base_names[i % len(base_names)]} #{i+1:03d}"
    img = f"/data/user/0/com.lowprice.app/files/images/p{i}.jpg"
    platform = random.choice(["PDD", "TAOBAO", "JD", "OTHER"])
    created = now - random.randint(0, 120) * 86400000
    tag = random.choice(["", "", "DigitalX", "数码", "日用"])
    merchant = random.choice(["", "商家1", "商家2", "京东自营"])
    specs = [("Standard", 1.0)] if i % 4 else [("Standard", 1.0), ("XL", 2.0)]
    for j, (spec, qty) in enumerate(specs):
        cur = c.execute(
            "insert into products(name,imagePath,platform,productUrl,createdAt,updatedAt,groupId,specName,quantity,merchant,tag) values(?,?,?,?,?,?,?,?,?,?,?)",
            (name, img, platform, None, created, created, gid, spec, qty, merchant, tag),
        )
        pid = cur.lastrowid
        prices = [random.choice([999, 1299, 1599, 1799, 1999, 2499, 2999])]
        if i % 3 == 0:
            prices.append(max(499, prices[0] - random.choice([100, 200, 300])))
        for k, p in enumerate(prices):
            c.execute(
                "insert into price_records(productId,priceCents,recordedAt,note,createdAt,source) values(?,?,?,?,?,?)",
                (pid, p, now - (len(prices)-k) * 86400000, None, now, random.choice(["", "BILLION", "COUPON"])),
            )
c.commit()
print("products", c.execute("select count(*) from products").fetchone()[0])
print("records", c.execute("select count(*) from price_records").fetchone()[0])
print("groups", len(groups))
