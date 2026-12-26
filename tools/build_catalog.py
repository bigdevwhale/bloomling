"""Merges tools/catalog/*.json into app/src/main/assets/catalog.json and checks it.

Species get their house here: the houses of the species' gift, in turn, so each house has two or three tenants-to-be.
    python tools/build_catalog.py
"""
import json
import re
import sys
from collections import Counter, defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
CAT = ROOT / "tools" / "catalog"
OUT = ROOT / "app" / "src" / "main" / "assets" / "catalog.json"

MOODS = {"JOY", "CALM", "LOVE", "SPARK", "SAD", "ANXIOUS", "ANGRY", "APATHY"}
SHADES = {"LAZY", "TENDER", "DREAMY", "PLAYFUL", "INSPIRED", "TIRED", "LONELY", "GRATEFUL", "PROUD", "LOST", "PRICKLY", "THOUGHTFUL"}
TAGS = {"SLEPT", "PEOPLE", "WORK", "MOVE", "OUTSIDE", "CREATE", "HOME", "UNWELL"}
TREATS = {"honey", "berries", "nuts", "mint", "apple", "cookie", "seeds", "carrot", "mushroom", "pear", "bun", "clover"}
GIFTS = ["THOUGHT", "THANKS", "REST", "WORRY", "MEMORY", "BODY", "PEOPLE", "COURAGE", "DREAM", "STEAM", "QUIET", "PLAY", "MAKE", "WONDER", "KIND"]
COUNT = re.compile(r"^(mood|shade|tag):([A-Z]+)\s*(>=|<=|==|=|>|<)\s*\d+(\.\d+)?$")
PLAIN = re.compile(r"^(energy|notes|photos|moods|shades|same|days|twice)\s*(>=|<=|==|=|>|<)\s*\d+(\.\d+)?$")
ARC = re.compile(r"^arc:([A-Z]+)\s*>\s*([A-Z]+)$")


def check_cond(c):
    errs = []
    for part in [p.strip() for p in c.split("&") if p.strip()]:
        m = COUNT.match(part)
        if m:
            kind, key = m.group(1), m.group(2)
            ok = {"mood": MOODS, "shade": SHADES, "tag": TAGS}[kind]
            if key not in ok:
                errs.append(part)
            continue
        if PLAIN.match(part):
            continue
        m = ARC.match(part)
        if m and m.group(1) in MOODS and m.group(2) in MOODS:
            continue
        errs.append(part)
    return errs


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    species = []
    for f in sorted(CAT.glob("species_*.json")):
        species += json.loads(f.read_text(encoding="utf-8"))
    houses = json.loads((CAT / "houses.json").read_text(encoding="utf-8"))
    gifts = json.loads((CAT / "gifts.json").read_text(encoding="utf-8"))
    problems = []

    # unique keys and names
    seen = Counter()
    for s in species:
        k = s["key"]
        seen[k] += 1
        if seen[k] > 1:
            s["key"] = f"{k[:18]}_{seen[k]}"
            problems.append(f"key renamed: {k} -> {s['key']}")
    names = Counter(s["ru"] for s in species)
    for n, c in names.items():
        if c > 1:
            problems.append(f"RU name used {c} times: {n}")
    for s in species:
        for e in check_cond(s.get("cond", "")):
            problems.append(f"{s['key']}: bad clause {e!r}")
        if s.get("treat") not in TREATS:
            problems.append(f"{s['key']}: bad treat {s.get('treat')}")
        if s["gift"] not in GIFTS:
            problems.append(f"{s['key']}: bad gift {s['gift']}")
        for f in ("aboutRu", "storyRu", "riddleRu"):
            if "—" in s.get(f, ""):
                s[f] = s[f].replace("—", "–")

    # houses by gift, in turn
    by_gift = defaultdict(list)
    for h in houses:
        by_gift[h["gift"]].append(h["key"])
    turn = Counter()
    for s in species:
        hs = by_gift.get(s["gift"]) or [h["key"] for h in houses]
        s["house"] = hs[turn[s["gift"]] % len(hs)]
        turn[s["gift"]] += 1

    out = {
        "species": [{k: s[k] for k in ("key", "ru", "en", "gift", "rarity", "season", "cond", "treat", "house",
                                       "aboutRu", "aboutEn", "storyRu", "storyEn", "riddleRu", "riddleEn") if k in s} for s in species],
        "houses": [{k: h[k] for k in ("key", "ru", "en", "gift")} for h in houses],
        "gifts": gifts,
    }
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(json.dumps(out, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    print(f"{len(species)} species, {len(houses)} houses, {len(gifts)} gifts -> {OUT.relative_to(ROOT)}")
    print("by gift:", dict(Counter(s["gift"] for s in species)))
    print("by rarity:", dict(Counter(s["rarity"] for s in species)))
    for p in problems:
        print("!", p)
    # write back renamed keys so the art jobs use them too
    if any(p.startswith("key renamed") for p in problems):
        print("note: renamed keys apply to the art jobs only through assets; fix the source files to keep them stable")


if __name__ == "__main__":
    main()
