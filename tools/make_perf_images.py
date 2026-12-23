from PIL import Image, ImageDraw
import os, math

root = "screenshots/perf-images"
os.makedirs(root, exist_ok=True)
for i in range(200):
    hue = i / 200.0
    r = int(180 + 60 * math.sin(hue * math.tau))
    g = int(150 + 70 * math.sin(hue * math.tau + 1.2))
    b = int(130 + 60 * math.sin(hue * math.tau + 2.4))
    img = Image.new("RGB", (1200, 1200), (r, g, b))
    d = ImageDraw.Draw(img)
    d.ellipse((80 + (i % 7) * 40, 120, 1120, 1080), fill=(min(r + 25, 255), min(g + 20, 255), min(b + 15, 255)))
    d.rounded_rectangle((250, 300, 950, 900), radius=120, fill=(max(r - 50, 0), max(g - 40, 0), max(b - 30, 0)))
    d.text((300, 1010), f"Product {i+1}", fill=(40, 35, 30))
    img.save(os.path.join(root, f"p{i}.jpg"), quality=86)
print("created 200 images")
