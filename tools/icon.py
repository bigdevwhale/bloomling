"""The launcher icon: a hedgehog with a daisy by a sprout (art/sheets/icon.png) on the adaptive icon, and docs/logo.png.

    python tools/icon.py
"""
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
src = Image.open(ROOT / "art/sheets/icon.png").convert("RGBA")
BG = src.getpixel((8, 8))
print("icon_bg #%02X%02X%02X" % BG[:3])

# the painting has its own indigo; shrink it a little so the nest sits inside the safe zone, the rest is the same colour
fg = Image.new("RGBA", (432, 432), BG)
s = round(432 * 0.86)
pic = src.resize((s, s), Image.LANCZOS)
fg.paste(pic, ((432 - s) // 2, (432 - s) // 2 + 6))
out = ROOT / "app/src/main/res/drawable-nodpi"
fg.save(out / "ic_launcher_fg.webp", "WEBP", quality=92)

logo = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
m = Image.new("L", (512, 512), 0)
ImageDraw.Draw(m).rounded_rectangle((0, 0, 511, 511), 112, fill=255)
logo.paste(src.resize((512, 512), Image.LANCZOS), (0, 0), m)
(ROOT / "docs").mkdir(exist_ok=True)
logo.save(ROOT / "docs/logo.png")
print("icon ok")
