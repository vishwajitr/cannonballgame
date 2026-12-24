"""Rebuild store/ graphics from the game's artwork and the captures in store/raw. Needs Pillow, numpy and ImageMagick.

Run from the project root: python3 tools/gen_store_assets.py
"""
import re, subprocess, tempfile
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

RES = Path("app/src/main/res")
STORE = Path("store")
FONT = "app/src/main/assets/fredoka.ttf"
NAVY, GOLD = (16, 41, 90), (255, 203, 53)


def lettering(size):
    f = ImageFont.truetype(FONT, size)
    f.set_variation_by_axes([700, 100])  # weight, width
    return f


def icon():
    """The launcher icon itself: the visible 72x72 centre of the 108x108 adaptive layers."""
    paths = re.findall(r'fillColor="(#\w+)" android:pathData="([^"]+)"', (RES / "drawable/ic_launcher_foreground.xml").read_text())
    body = "".join(f'<path fill="{c}" d="{d}"/>' for c, d in paths)
    svg = f'''<svg xmlns="http://www.w3.org/2000/svg" width="1024" height="1024" viewBox="18 18 72 72">
{body}</svg>'''
    with tempfile.TemporaryDirectory() as tmp:
        src, out = Path(tmp, "i.svg"), Path(tmp, "i.png")
        src.write_text(svg)
        subprocess.run(["magick", "-background", "none", str(src), str(out)], check=True)
        # Launcher background gradient, over the same visible window (18..90 of 108).
        t = (18 + 72 * np.arange(1024) / 1023) / 108
        rows = np.outer(1 - t, (0x14, 0x61, 0xef)) + np.outer(t, (0x05, 0xe3, 0xdc))
        page = Image.fromarray(np.repeat(rows[:, None], 1024, axis=1).round().astype(np.uint8)).convert("RGBA")
        page.alpha_composite(Image.open(out).convert("RGBA"))
        page.convert("RGB").resize((512, 512), Image.LANCZOS).save(STORE / "icon-512.png")


def logo(home):
    """Cut the title out of the home artwork: everything the sky colour cannot reach from the edge."""
    crop = home.crop((30, 80, 820, 345))
    a = np.asarray(crop).astype(int)
    sky = a[:, :6].mean(axis=1, keepdims=True)
    solid = Image.fromarray(((np.abs(a - sky).sum(axis=2) >= 90) * 255).astype(np.uint8))
    # Pad so the sky is one connected region, then flood it from outside; letters keep their insides.
    m = Image.new("L", (crop.width + 2, crop.height + 2), 0)
    m.paste(solid, (1, 1))
    ImageDraw.floodfill(m, (0, 0), 128)
    alpha = Image.fromarray(((np.asarray(m)[1:-1, 1:-1] != 128) * 255).astype(np.uint8))
    crop = crop.convert("RGBA")
    crop.putalpha(alpha.filter(ImageFilter.MinFilter(3)).filter(ImageFilter.GaussianBlur(.8)))
    return crop.crop(crop.getbbox())


def feature():
    home = Image.open(RES / "drawable-nodpi/home.png").convert("RGB")
    lagoon = Image.open(RES / "drawable-nodpi/lagoon.png").convert("RGB")
    k = .72
    horizon = 262
    bg = lagoon.resize((1024, round(lagoon.height * 1024 / lagoon.width)), Image.LANCZOS)
    top = round(1015 * 1024 / lagoon.width) - horizon
    out = bg.crop((0, top, 1024, top + 500))
    scene = home.resize((round(home.width * k), round(home.height * k)), Image.LANCZOS)
    y0 = round(762 * k) - horizon
    scene = scene.crop((0, y0, scene.width, y0 + 500))
    # The two paintings have different skies: shift the lagoon's, row by row, to the scene's.
    a, b = np.asarray(out).astype(float), np.asarray(scene).astype(float)
    x = round(205 * k)
    shift = b[:horizon - 4, x - 6:x + 6].mean(axis=1) - a[:horizon - 4, 500:540].mean(axis=1)
    a[:horizon - 4] += shift[:, None]
    out = Image.fromarray(a.clip(0, 255).astype(np.uint8))
    # Keep the cannon and tower; hand over to the plain lagoon just right of them.
    mask = Image.new("L", scene.size, 0)
    edge = [(400, 655), (520, 655), (536, 752), (636, 752), (650, 708), (736, 708), (750, 762), (930, 768), (940, 805), (1200, 805)]
    ys, xs = zip(*edge)
    d = ImageDraw.Draw(mask)
    for y in range(500):
        d.line([(0, y), (np.interp((y + y0) / k, ys, xs) * k - 7, y)], fill=255)
    out.paste(scene, (0, 0), mask.filter(ImageFilter.GaussianBlur(9)))
    title = logo(home)
    title = title.resize((450, round(title.height * 450 / title.width)), Image.LANCZOS)
    out.paste(title, (558, 52), title)
    d = ImageDraw.Draw(out)
    for dy, colour in ((3, NAVY), (0, "white")):
        d.text((783, 228 + dy), "by VihaGames", colour, lettering(36), "mm", stroke_width=5, stroke_fill=NAVY)
    out.save(STORE / "feature-graphic.png")


SHOTS = [
    ("crash", "TOPPLE", "every block"),
    ("aim", "AIM & FIRE", "one finger, big splash"),
    ("giraffe", "ANIMAL TOWERS", "every 10th level"),
    ("turning", "TURNING TOWERS", "time the perfect shot"),
    ("panda", "SPECIAL BLOCKS", "ice, steel, springs and more"),
    ("levels", "1000 LEVELS", "how far can you go?"),
]


def screenshots():
    """1080x1920 frames: Play refuses anything taller than 2:1, which the raw captures are."""
    lagoon = Image.open(RES / "drawable-nodpi/lagoon.png").convert("RGB")
    for n, (name, head, sub) in enumerate(SHOTS, 1):
        page = lagoon.resize((1080, round(lagoon.height * 1080 / lagoon.width)), Image.LANCZOS).crop((0, 0, 1080, 1920))
        page = page.filter(ImageFilter.GaussianBlur(5))
        d = ImageDraw.Draw(page)
        size = 118
        while d.textlength(head, lettering(size)) > 960:
            size -= 2
        for text, y, font, colour, stroke in ((head, 118, size, GOLD, 10), (sub, 232, 56, "white", 6)):
            f = lettering(font)
            d.text((540, y + 6), text, NAVY, f, "mm", stroke_width=stroke, stroke_fill=NAVY)
            d.text((540, y), text, colour, f, "mm", stroke_width=stroke, stroke_fill=NAVY)
        shot = Image.open(STORE / f"raw/{name}.png").convert("RGB")
        h = 1570
        w = round(shot.width * h / shot.height)
        shot = shot.resize((w, h), Image.LANCZOS)
        x, y = (1080 - w) // 2, 312
        d.rounded_rectangle((x - 14, y - 14, x + w + 14, y + h + 14), 62, fill=NAVY)
        round_mask = Image.new("L", (w, h), 0)
        ImageDraw.Draw(round_mask).rounded_rectangle((0, 0, w - 1, h - 1), 50, fill=255)
        page.paste(shot, (x, y), round_mask)
        page.save(STORE / f"screenshots/{n}-{name}.png")


icon()
feature()
screenshots()
