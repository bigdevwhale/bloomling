"""Finds creature sheets that can't be cut: too little magenta background (a painted scene) or a figure touching
the cell borders. Prints their names; with --delete removes them so gen_art.py draws them again.

    python tools/check_sheets.py [--delete]
"""
import sys
from pathlib import Path

from PIL import Image

SHEETS = Path(__file__).resolve().parent.parent / "art" / "sheets"


def magenta(p):
    r, g, b = p[:3]
    return r > 200 and b > 200 and g < 90


def bad(f):
    im = Image.open(f).convert("RGB").resize((256, 256))
    px = im.load()
    n = sum(magenta(px[x, y]) for x in range(256) for y in range(256))
    if n / 65536 < 0.45:
        return "background"
    # the middle lines between the four cells must be clear
    line = [px[128, y] for y in range(256)] + [px[x, 128] for x in range(256)]
    if sum(not magenta(p) for p in line) > 40:
        return "touches"
    return None


def main():
    found = []
    for f in sorted(SHEETS.glob("sp_*.png")):
        why = bad(f)
        if why:
            found.append(f)
            print(f.stem, why)
    if "--delete" in sys.argv:
        for f in found:
            f.unlink()
    print(len(found), "bad")


if __name__ == "__main__":
    main()
