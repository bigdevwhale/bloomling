"""Cuts the Codex sheets in art/sheets into the app's pictures (res/drawable-nodpi).

    python tools/cut.py            # everything
    python tools/cut.py sp_hammock_sloth flowers_joy   # only these sheets

Animals (2x2): sp_<key>_<0..3> – sitting, happy, caring with a cup, asleep. Flowers (4x3): flower_<mood>_<shade>.
Stages (4x2): stage_<i>. Weather (3x2): weather_<name>. Treats (4x3): treat_<name>. Hats, decor (4x4): hat_<i>, decor_<i>. Badges (two 4x4): badge_<0..31>.
Icons (4x4): ic_<name>. Houses (4x3 sheets in houses.json order): house_<key>. Backgrounds: garden_*, area_*, bg_book.
The magenta background is flood-filled from the edges, plus enclosed pure-magenta holes; each frame is cropped to its picture.
"""
import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image
from scipy import ndimage

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "tools"))
from gen_art import ICONS, TREATS, FLOWERS, TAGS, TAGS2, WEATHER  # noqa: E402

SHEETS = ROOT / "art" / "sheets"
OUT = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
MAX = 300


# flowers that are magenta or pink themselves: the usual cleaning would wash them grey
PINK = {"flowers_love", "flowers_spark", "stage_love", "stage_spark"}


def key_pink(im):
    """Cuts a pink figure out of the magenta: only the outer two pixels are touched, they take the colour from inside."""
    arr = np.array(im.convert("RGBA"))
    d = dist(arr)
    lab, _ = ndimage.label(d < 60)
    edge = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
    bg = np.isin(lab, list(edge))
    lab2, n2 = ndimage.label(d < 32)   # gaps between stems
    sizes = ndimage.sum(np.ones_like(lab2), lab2, range(n2 + 1))
    bg |= np.isin(lab2, [k for k in range(1, n2 + 1) if sizes[k] >= 12])
    # slivers between leaves are magenta mixed with ink: red and blue alike and strong, almost no green
    r, g, b = (arr[..., i].astype(float) for i in range(3))
    bg |= (b > r * 0.84) & (r > 140) & (g < r * 0.33)
    band = ndimage.binary_dilation(bg, iterations=2) & ~bg
    # and their darker rims, wherever they are
    band |= ~bg & (b > r * 0.8) & (r > 85) & (g < r * 0.42) & ndimage.binary_dilation(bg, iterations=5)
    solid = ~bg & ~band
    _, (yy, xx) = ndimage.distance_transform_edt(~solid, return_indices=True)
    inner = arr[yy, xx]
    away = dist(inner)
    out = arr.copy()
    # how much of the pixel is the figure, by how far it has gone from magenta toward the colour inside
    a = np.clip(d / np.maximum(away, 1), 0, 1)
    for c in range(3):
        out[..., c] = np.where(band, inner[..., c], arr[..., c])
    out[..., 3] = np.where(bg, 0, np.where(band, a * 255, 255)).astype(np.uint8)
    return Image.fromarray(out)


def dist(arr):
    """How far each pixel is from pure magenta (0 = exactly #FF00FF)."""
    r, g, b = arr[..., 0].astype(float), arr[..., 1].astype(float), arr[..., 2].astype(float)
    return np.sqrt((255 - r) ** 2 + g ** 2 + (255 - b) ** 2)


def key(im, flood=True):
    arr = np.array(im.convert("RGBA"))
    d = dist(arr)
    near = d < 100          # could be background (tighter than Inkling's: lavender and pink fur sit near magenta)
    if flood:
        lab, _ = ndimage.label(near)
        edge = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
        bg = np.isin(lab, list(edge))
        # background shut inside a shape (between an arm and a bag): pure magenta patches of some size
        lab2, n2 = ndimage.label(d < 32)
        if n2:
            sizes = ndimage.sum(np.ones_like(lab2), lab2, range(n2 + 1))
            holes = np.isin(lab2, [k for k in range(1, n2 + 1) if sizes[k] >= 25])
            bg = bg | ndimage.binary_dilation(holes, iterations=2) & near
    else:
        bg = d < 110
    alpha = arr[..., 3].astype(float)
    alpha[bg & (d < 65)] = 0
    fringe = bg & (d >= 65)
    # pull the pink out of the fringe and fade it
    k = np.clip((100 - d) / 35, 0, 1)
    for c in (0, 2):
        ch = arr[..., c].astype(float)
        arr[..., c] = np.where(fringe, ch - (ch - arr[..., 1]) * k, ch).astype(np.uint8)
    alpha = np.where(fringe, alpha * (1 - k), alpha)
    # pixels next to the cut-out that still look pink lose their tint too
    grown = ndimage.binary_dilation(alpha == 0, iterations=1) & (alpha > 0) & (d < 120)
    for c in (0, 2):
        ch = arr[..., c].astype(float)
        arr[..., c] = np.where(grown, np.minimum(ch, arr[..., 1] + 40), ch).astype(np.uint8)
    # watercolour edges keep a pink cast: within a few pixels of the cut, pull magenta-ish pixels to grey and fade them
    arr[..., 3] = alpha.astype(np.uint8)
    r, g, b = (arr[..., i].astype(float) for i in range(3))
    m = np.minimum(r, b) - g
    band = ndimage.binary_dilation(arr[..., 3] < 20, iterations=6) & (arr[..., 3] > 0)
    # near the cut any pink cast goes; inside a figure only strong magenta (lilac fur and rosy cheeks stay)
    pink = (band & (m > 18)) | ((arr[..., 3] > 0) & (m > 48))
    k = np.clip((m - 18) / 70, 0, 1)
    for c, ch in ((0, r), (2, b)):
        arr[..., c] = np.where(pink, ch - (ch - g) * np.maximum(k, 0.6), ch).astype(np.uint8)
    a = arr[..., 3].astype(float)
    arr[..., 3] = np.where(pink, a * (1 - 0.85 * k), a).astype(np.uint8)
    # bits of pure background shut inside a figure (a lens, a gap under an arm)
    left = (r > 190) & (b > 190) & (g < 100)
    arr[..., 3] = np.where(left, 0, arr[..., 3]).astype(np.uint8)
    return Image.fromarray(arr)


def border_clean(cell):
    """Drops bits of the neighbouring cells: anything opaque that touches the cell's edge."""
    import numpy as np
    from scipy import ndimage
    arr = np.array(cell)
    lab, n = ndimage.label(arr[:, :, 3] > 30)
    edge = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
    sizes = ndimage.sum(np.ones_like(lab), lab, range(n + 1))
    big = max(range(1, n + 1), key=lambda k: sizes[k]) if n else 0
    for k in edge:
        if k != big:
            arr[lab == k, 3] = 0
    return Image.fromarray(arr)


def frames(sheet, cols, rows):
    im = (key_pink if sheet.stem in PINK else key)(Image.open(sheet))
    w, h = im.size
    cw, ch = w / cols, h / rows
    out = []
    for j in range(rows):
        for i in range(cols):
            cell = border_clean(im.crop((int(i * cw), int(j * ch), int((i + 1) * cw), int((j + 1) * ch))))
            box = cell.getchannel("A").point(lambda v: 255 if v > 30 else 0).getbbox()
            cell = cell.crop(box) if box else cell
            s = MAX / max(cell.size)
            if s < 1:
                cell = cell.resize((max(1, round(cell.width * s)), max(1, round(cell.height * s))), Image.LANCZOS)
            out.append(cell)
    return out


def save(im, name, q=90):
    im.save(OUT / f"{name}.webp", "WEBP", quality=q, method=6)



def grid(name, cols, rows, names, size, want):
    f = SHEETS / f"{name}.png"
    if not f.exists() or (want and name not in want):
        return
    for n, fr in zip(names, frames(f, cols, rows)):
        if n is None:
            continue
        fr.thumbnail((size, size), Image.LANCZOS)
        save(fr, n)
    print(name, flush=True)


BGS = ["garden_spring", "garden_summer", "garden_autumn", "garden_winter", "area_meadow", "area_brook", "area_grove",
       "area_hills", "area_lake", "area_rocks", "bg_book"]


def despill(path, light=170):
    """Pale mist and snowflakes pick up the magenta: their light pinkish pixels go back to a soft warm grey-white."""
    arr = np.array(Image.open(path).convert("RGBA")).astype(float)
    r, g, b = arr[..., 0], arr[..., 1], arr[..., 2]
    v = (r + g + b) / 3
    pink = ((r + b) / 2 - g > 8) & (v > light)
    for c, k in ((0, 1.0), (1, 0.99), (2, 0.97)):
        arr[..., c] = np.where(pink, np.minimum(255, v * k + 6), arr[..., c])
    Image.fromarray(arr.astype(np.uint8), "RGBA").save(path, "WEBP", lossless=True)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    want = set(sys.argv[1:])
    for f in sorted(SHEETS.glob("sp_*.png")):
        if want and f.stem not in want:
            continue
        key = f.stem[3:]
        grid(f.stem, 2, 2, [f"sp_{key}_{i}" for i in range(4)], MAX, set())
    for m in FLOWERS:
        grid(f"flowers_{m}", 4, 3, [f"flower_{m}_{i}" for i in range(12)], 220, want)
    grid("stages", 4, 2, [f"stage_{i}" for i in range(8)], 200, want)
    grid("stage_apathy", 1, 1, ["stage_8"], 200, want)
    grid("stage_love", 1, 1, ["stage_9"], 200, want)
    grid("stage_spark", 1, 1, ["stage_10"], 200, want)
    grid("treats", 4, 3, [f"treat_{k}" for k, _ in TREATS], 160, want)
    grid("hats", 4, 4, [f"hat_{i}" for i in range(16)], 160, want)
    grid("tags", 4, 2, [f"tag_{k}" for k, _ in TAGS], 160, want)
    grid("tags2", 4, 4, [f"tag_{k}" for k, _ in TAGS2], 160, want)
    grid("weather", 3, 2, [f"weather_{k}" for k, _ in WEATHER], 160, want)
    if not want or "weather" in want:
        despill(OUT / "weather_fog.webp")
        despill(OUT / "weather_snow.webp", light=110)
    grid("wraps", 2, 1, ["wrap_0", "wrap_1"], 360, want)
    grid("decor", 4, 4, [f"decor_{i}" for i in range(16)], 240, want)
    grid("badges1", 4, 4, [f"badge_{i}" for i in range(16)], 160, want)
    grid("badges2", 4, 4, [f"badge_{i + 16}" for i in range(16)], 160, want)
    grid("icons", 4, 4, [f"ic_{k}" for k, _ in ICONS], 112, want)
    houses = json.loads((ROOT / "tools" / "catalog" / "houses.json").read_text(encoding="utf-8"))
    for i in range(0, len(houses), 12):
        part = [f"house_{h['key']}" for h in houses[i:i + 12]]
        grid(f"houses_{i // 12}", 4, 3, part + [None] * (12 - len(part)), 280, want)
    for b in BGS:
        f = SHEETS / f"{b}.png"
        if f.exists() and (not want or b in want):
            im = Image.open(f).convert("RGB")
            if im.width > 941:
                im = im.resize((941, round(im.height * 941 / im.width)), Image.LANCZOS)
            im.save(OUT / f"{b}.webp", "WEBP", quality=84, method=6)
            print(b, flush=True)


if __name__ == "__main__":
    main()
