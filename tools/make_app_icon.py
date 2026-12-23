from PIL import Image, ImageDraw

src = Image.open("icon_mengfu.png").convert("RGBA")
# Remove the flat white outside the character, leaving interior white highlights.
ImageDraw.floodfill(src, (0, 0), (0, 0, 0, 0), thresh=26)
ImageDraw.floodfill(src, (src.width - 1, 0), (0, 0, 0, 0), thresh=26)
ImageDraw.floodfill(src, (0, src.height - 1), (0, 0, 0, 0), thresh=26)
ImageDraw.floodfill(src, (src.width - 1, src.height - 1), (0, 0, 0, 0), thresh=26)

bbox = src.getbbox()
art = src.crop(bbox)
canvas = Image.new("RGBA", (432, 432), (0, 0, 0, 0))
scale = min(360 / art.width, 360 / art.height)
art = art.resize((int(art.width * scale), int(art.height * scale)), Image.LANCZOS)
canvas.alpha_composite(art, ((432 - art.width) // 2, (432 - art.height) // 2))
canvas.save("app/src/main/res/drawable-nodpi/ic_launcher_foreground.png")

# Play-safe previews for the README / quick inspection.
preview = Image.new("RGBA", (512, 512), "#FBF8F4")
preview.alpha_composite(canvas.resize((512, 512), Image.LANCZOS))
preview.convert("RGB").save("screenshots/new-icon-preview.png")
print("saved adaptive foreground", canvas.size, "art bbox", bbox)
