"""Draws Bloomling's art with the Codex CLI image tool.

Codex saves images into ~/.codex/generated_images/<session>/; the image of the session named in
the run's output is copied to art/sheets/<id>.png. Already present sheets are skipped. Jobs run 4 at a time.
tools/cut.py then cuts the sheets into the app's drawables.

    python tools/gen_art.py               # everything missing
    python tools/gen_art.py garden_spring flowers_joy   # only these
    python tools/gen_art.py --list        # job names
"""
import json
import os
import re
import shutil
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "art" / "sheets"
GEN = Path.home() / ".codex" / "generated_images"
CAT = ROOT / "tools" / "catalog"

HEAD = "Use your image generation tool to create ONE image. Do nothing else (no file copying, no code).\n\n"

PALETTE = ("Muted daylight garden palette: sage and moss green, butter yellow, dusty rose, faded sky blue, lavender grey, warm ochre, "
           "terracotta, cream and warm grey; soft and faded like an old printed picture book, never neon, never candy-bright, not glossy, not 3D.")

STYLE = (
    "Style: a gentle hand-painted picture-book illustration in gouache and soft coloured pencil, like a fine classic children's book about a garden. "
    "Soft round shapes, kind and calm. " + PALETTE + " "
    "The creature is one of the little garden folk: an invented being whose whole body is made of one garden plant matter (petals, a seed pod, a berry, a bell flower, a leaf, twigs…), "
    "painted with real botanical detail (veins, fuzz, seams, stamens) by a skilled human illustrator, not a mascot, not a cartoon, not a generated picture. "
    "It is NOT an animal: no fur, no animal ears, no snout, no beak, no paws, no tail unless the description says so. "
    "Small dark gentle eyes with one tiny highlight, no nose, at most a tiny calm mouth. "
    "IMPORTANT for cutting out: every figure has a clean continuous dark outline and all paint stays strictly inside it; "
    "no glow or halo outside the outline, no paint splashes, no ground shadow, no grass, no texture on the background."
)

GRID4 = (
    "Layout: 2 columns x 2 rows of equal square cells on ONE flat, solid, perfectly uniform pure magenta (#FF00FF) background. "
    "One figure per cell, centred, about 75% of the cell, with clear margin; nothing touches the cell borders. "
    "No text, no letters, no numbers, no grid lines, no frames, nothing else in the picture."
)

FRAMES4 = """1) sitting calmly and contentedly, three-quarter view, looking at the viewer
2) happy: a little joyful hop with both little arms slightly raised, delighted
3) caring: sitting and holding out a small steaming cup of tea toward the viewer, kind and warm
4) asleep: curled up fast asleep, eyes closed, peaceful"""


def creature(s):
    return HEAD + f"""Image: a character sheet of a little garden creature for a cosy mood-diary app where tiny garden folk come to visit the owner's front garden: {s['desc']}.
{STYLE}
{GRID4}
Cells, left to right, top to bottom:
{FRAMES4}
The SAME creature with the same colours, shape and plant details in every cell, the same size, facing three-quarters right.
Correct anatomy: {s['anatomy']} Exactly the limbs listed, never an extra arm or leg. The cup has no face."""


OBJ = (
    "Style: a gentle hand-painted picture-book illustration in gouache and soft coloured pencil. " + PALETTE + " "
    "Clean continuous dark outline around each object, paint strictly inside it; no glow outside the outline, no shadow, no ground."
)


def sheet(title, items, cols, rows, extra=""):
    listed = "\n".join(f"{i + 1}) {t}" for i, t in enumerate(items))
    return HEAD + f"""Image: {title}
{OBJ}
These are plain objects and plants: NO faces, NO eyes, NO mouths, nothing alive about them. {extra}
Layout: {cols} columns x {rows} rows of equal square cells on ONE flat, solid, perfectly uniform pure magenta (#FF00FF) background. One object per cell, centred, about 70% of the cell, with clear margin; no text, no letters, no numbers, no grid lines.
Objects in order (left to right, top to bottom):
{listed}"""


# The flower of a day: mood → family of colours, shade (in this order) → the flower.
SHADES = ["LAZY", "TENDER", "DREAMY", "PLAYFUL", "INSPIRED", "TIRED", "LONELY", "GRATEFUL", "PROUD", "LOST", "PRICKLY", "THOUGHTFUL"]
FLOWERS = {
    "joy": ("warm yellows, apricot and soft orange", [
        "a sunflower whose big head nods lazily to one side",
        "a soft peach garden rose",
        "a pale yellow evening primrose",
        "a round orange pompom marigold",
        "a tall upright sunflower facing up",
        "a buttercup with a few small glossy yellow petals",
        "a single yellow tulip",
        "a small bunch of orange calendula",
        "a proud orange tiger lily",
        "a yellow daffodil looking to the side",
        "a flat prickly-pear cactus pad crowned with one yellow bloom",
        "a clump of golden tansy buttons",
    ]),
    "calm": ("soft blues, lavender and white", [
        "a soft bush of lavender",
        "a white field daisy with a yellow centre",
        "a cloud of tiny blue forget-me-nots",
        "a bright blue cornflower",
        "a tall blue delphinium spike",
        "a drooping stem of bluebells",
        "a single blue iris",
        "a little bunch of white clover",
        "a round blue agapanthus head",
        "a pale blue chicory with ragged petals",
        "a round blue globe thistle",
        "a nodding lilac harebell",
    ]),
    "sad": ("dusty blue-green succulents and cacti with small pale pink and white blooms", [
        "a round fat barrel cactus",
        "a small cactus with one soft pink flower on top",
        "a pale cactus with a tiny white star-shaped flower",
        "a bunny-ear cactus with two round pads",
        "a tall column cactus with a white bloom",
        "an aloe with its leaves drooping",
        "a single tiny round cactus",
        "a blue-grey echeveria rosette",
        "a small saguaro cactus with two arms",
        "a trailing string-of-pearls succulent",
        "a golden barrel cactus with long spines",
        "a striped haworthia",
    ]),
    "anxious": ("airy pale violets, ochre and silvery grasses", [
        "a tuft of cotton grass with white fluffy heads",
        "a pale lilac sweet pea",
        "a dandelion clock",
        "a clump of quaking grass",
        "a tall purple foxglove",
        "a pale poppy with one petal falling",
        "a single violet thistle",
        "a blue love-in-a-mist flower in its lacy collar",
        "a tall dry teasel head",
        "a tangle of wild clematis with pale flowers",
        "a spiky purple thistle bush",
        "a nodding violet columbine",
    ]),
    "angry": ("deep reds, crimson and burgundy", [
        "a red geranium",
        "a deep red rose",
        "a red anemone with a dark centre",
        "a red tulip",
        "a red-hot-poker flower spike",
        "a red poppy with its head bowed",
        "a single red amaryllis",
        "a red clover head",
        "a tall red gladiolus",
        "a hanging red amaranth tassel",
        "a wild red rose stem with big thorns",
        "a dark red dahlia",
    ]),
    # apathy (#4): the colour gone out of things – dried and faded plants, still standing
    "apathy": ("faded dry beige, straw, ash grey and pale grey-green, the colour gone out of them like dried flowers, nothing bright", [
        "a grey-green fern frond drooping lazily to one side",
        "a pale dried hydrangea head in faded beige-pink",
        "a soft dry pampas grass plume",
        "a few fluffy pale bunny-tail grass tufts",
        "a dried honesty stem with papery silver seed moons",
        "a wilted beige tulip with its head bowed low",
        "a single dry wheat ear on a thin stalk",
        "a small bunch of dried straw everlasting flowers in faded cream",
        "a tall dry mullein stalk standing straight",
        "a loose round tangle of dry grey tumbleweed",
        "a dried grey-blue sea holly head",
        "a silver dusty miller plant with soft felted leaves",
    ]),
    # tenderness and inspiration (#19): two more bright moods, so they are as many as the heavy ones
    "love": ("blush pink, dusty rose and cream", [
        "a lush pink peony whose heavy head nods lazily to one side",
        "a soft blush-pink ranunculus",
        "an upright young twig of pale pink cherry blossom",
        "an arching stem of pink bleeding heart with its row of small hanging blooms",
        "a tall upright pink hollyhock",
        "a pale pink tulip with its head bowed low",
        "a single pink magnolia bloom on a short bare stem",
        "a small bunch of pink sweet william",
        "a tall proud pink foxtail lily spike",
        "a pink Japanese anemone leaning to the side",
        "a wild pink dog-rose stem with small thorns",
        "a pale pink astrantia with its papery star collar",
    ]),
    "spark": ("deep fuchsia and plum-magenta with small golden centres", [
        "a big fuchsia hibiscus bloom nodding lazily to one side",
        "a magenta cyclamen with swept-back petals",
        "a purple passion flower with its ring of fine threads",
        "a fuchsia plant with several dancing hanging bells",
        "a tall upright magenta fireweed spike",
        "a magenta cosmos with its head bowed",
        "a single stem of a magenta orchid with one bloom",
        "a small bunch of magenta zinnias with golden centres",
        "a tall proud plum-magenta lupin",
        "a shaggy magenta bee-balm flower with ragged petals",
        "a spiky globe artichoke in purple flower",
        "a nodding chequered plum snake's-head fritillary",
    ]),
}


def flowers(mood):
    colours, items = FLOWERS[mood]
    return sheet(f"a sheet of twelve garden plants for a cosy mood-diary app, all in {colours}. Each plant is shown whole, growing straight up from a tiny mound of soil at its base, the same height for all, like specimens in a botanical picture book.",
                 items, 4, 3, "No pots, no vases.")


STAGES = [
    "a tiny green sprout with two round seed leaves from a small mound of soil",
    "a young green seedling with four leaves from a small mound of soil",
    "a closed flower bud on a green stem, warm yellow tip, from a small mound of soil",
    "a closed flower bud on a green stem, soft blue tip, from a small mound of soil",
    "a small round green cactus bud with a pale pink tip, from a small mound of soil",
    "a closed flower bud on a green stem, pale violet tip, from a small mound of soil",
    "a closed flower bud on a green stem, deep red tip, from a small mound of soil",
    "a small mound of dark soil with a few pebbles",
]

TREATS = [
    ("honey", "a small clay pot of honey with a wooden dipper"),
    ("berries", "a little heap of wild strawberries and blueberries"),
    ("nuts", "a few hazelnuts and a walnut"),
    ("mint", "a small cup of mint tea with a mint sprig"),
    ("apple", "a red apple with a leaf"),
    ("cookie", "two round oat cookies"),
    ("seeds", "a small heap of sunflower seeds"),
    ("carrot", "a small carrot with green leaves"),
    ("mushroom", "a small brown mushroom"),
    ("pear", "a ripe yellow pear"),
    ("bun", "a round poppy-seed bun"),
    ("clover", "a small bunch of clover with pink flowers"),
]

HATS = [
    "a tiny straw sun hat with a ribbon", "a small knitted beanie with a pompom", "a flower crown of daisies",
    "a tiny red beret", "a small paper crown", "a tiny green bow", "a small acorn-cap hat", "a tiny wizard hat with stars",
    "a small knitted hat with ear flaps", "a tiny felt top hat", "a small wreath of autumn leaves", "a tiny sailor cap",
    "a small sprig of cherry blossom", "a tiny fisherman's yellow rain hat", "a small crown of clover", "a tiny striped nightcap",
]

# what the day had: one painted thing per tag, in Tag order (SLEPT PEOPLE WORK MOVE OUTSIDE CREATE HOME UNWELL)
TAGS = [
    ("slept", "a plump white pillow with a small blue knitted blanket folded on it"),
    ("people", "two small teacups side by side on saucers, steam curling from both"),
    ("work", "a small worn leather satchel with a pencil sticking out"),
    ("move", "a pair of small red canvas sneakers with white laces"),
    ("outside", "a small sun peeking from behind a soft white cloud"),
    ("create", "a wooden painter's palette with dabs of paint and a brush"),
    ("home", "a pair of cosy felt slippers"),
    ("unwell", "a red hot-water bottle in a knitted cover"),
]

# More things of a day (#5): for one's own things and to repaint the built-in ones. No animals, no faces.
TAGS2 = [
    ("broom", "a small straw broom leaning on a little dustpan"),
    ("laundry", "a small wicker laundry basket with folded towels"),
    ("care", "a small round jar of face cream with a wooden comb beside it"),
    ("bath", "a small white clawfoot bathtub full of soap bubbles"),
    ("pills", "a small white pill bottle with two round pills beside it"),
    ("sport", "a small iron dumbbell"),
    ("food", "a bowl of hot soup with a wooden spoon, a little steam"),
    ("study", "a short stack of notebooks with a yellow pencil on top"),
    ("pet", "a pet food bowl with a few biscuits and a small red ball beside it"),
    ("music", "a pair of small headphones"),
    ("shop", "a small paper shopping bag with a baguette and greens sticking out"),
    ("coffee", "a cup of coffee on a saucer, a little steam"),
    ("garden", "a small tin watering can"),
    ("trip", "a small old brown suitcase with a strap"),
    ("games", "two dice and a few board-game pieces"),
    ("love", "two red cherries on one joined stem"),
]

# The weather of a day (#1): six little spot paintings, unlike the «outdoors» tag (a sun behind a cloud).
WEATHER = [
    ("sun", "a round warm butter-yellow sun with short soft rounded rays, nothing else"),
    ("clouds", "two soft overlapping clouds, one white and one pale grey, nothing else"),
    ("rain", "a soft grey rain cloud with slanted faded-blue raindrops falling below it"),
    ("snow", "a pale lavender-grey cloud with a few white six-pointed snowflakes falling below it"),
    ("storm", "a dark slate-blue cloud with one small ochre-yellow zigzag lightning bolt below it"),
    ("fog", "three soft horizontal bands of pale grey mist drifting over the tops of three small distant sage-green fir trees"),
]

DECOR = [
    "a small stone birdbath", "a wooden garden bench", "a little lantern on a post", "a small wooden birdhouse on a pole",
    "a terracotta watering can", "a small wheelbarrow with a pumpkin", "a low stone wall with moss", "a wooden swing on a frame",
    "a striped deck chair", "a small garden gnome-free stone lantern", "a woven beehive skep on a stand", "a small wooden signpost with no text",
    "a little pond edged with stones", "a garden arch with climbing roses", "a string of small paper bunting on two sticks", "a small weather vane with a rooster",
]

ICONS = [
    ("help", "a small round wooden sign with a big question mark burnt into it (the only mark in the whole picture)"),
    ("book", "a thick old book with a pressed flower on its cover"),
    ("valley", "a small green hill with a tiny tree"),
    ("shop", "a small wicker basket"),
    ("dew", "a single round clear water drop with a soft highlight"),
    ("letter", "a folded paper letter with a pressed flower"),
    ("errand", "a small paper note pinned with a pin"),
    ("gear", "a small brass cog wheel"),
    ("camera", "a small old film camera"),
    ("pen", "a pencil"),
    ("share", "a postcard with a flower stamp"),
    ("calendar", "a small paper calendar page with a flower printed on it"),
    ("heart", "a small knitted heart"),
    ("trust", "a small key on a ribbon"),
    ("treat", "a small clay pot of honey"),
    ("home", "a small cottage with a round door"),
]

BADGES = [
    "an enamel pin of a single sprout", "an enamel pin of a sunflower", "an enamel pin of a cactus", "an enamel pin of a teacup",
    "an enamel pin of a moon and a star", "an enamel pin of a key", "an enamel pin of a pressed flower", "an enamel pin of a paw print",
    "an enamel pin of a house", "an enamel pin of a camera", "an enamel pin of a pencil", "an enamel pin of a rainbow arc in muted colours",
    "an enamel pin of a snowflake", "an enamel pin of a falling leaf", "an enamel pin of a cherry blossom", "an enamel pin of a sun",
]

BADGES2 = [
    "an enamel pin of a drop of dew", "an enamel pin of a heart", "an enamel pin of a lantern", "an enamel pin of a feather",
    "an enamel pin of a book", "an enamel pin of a mountain", "an enamel pin of a wave", "an enamel pin of a tree",
    "an enamel pin of a cup of tea", "an enamel pin of a clover", "an enamel pin of a bird", "an enamel pin of a basket",
    "an enamel pin of a candle", "an enamel pin of an envelope", "an enamel pin of a crown", "an enamel pin of a bee",
]

SCENE = (
    "Style: a gentle hand-painted picture-book illustration in gouache, calm and quiet, painted by a skilled human illustrator, not a generated picture. "
    + PALETTE + " Believable soft daylight. Nothing random added for decoration: no swirls, no sparkles, no sun rays, not every surface decorated."
)

SEASON = {
    "spring": "a fresh spring day: pale new green grass, a blossoming apple tree",
    "summer": "a warm summer day: deep green leaves, tall grass at the fence",
    "autumn": "a mild autumn day: ochre and rust leaves on the tree and a few on the grass",
    "winter": "a quiet winter day: soft snow on the ground, on the fence and on the roof, the tree bare",
}


def garden(season):
    return HEAD + f"""Image: a background for a calm mobile app screen, portrait 9:16, filling the whole image edge to edge (no frame, no border).
Scene: {SEASON[season]}, seen from the front, slightly from above. At the top: the porch and the lower part of a small cosy cottage with a round green door, and an apple tree to the left. Below it a front garden enclosed by a low white picket fence that runs across the lower part of the picture, with a small open wooden gate at the RIGHT side of the fence. A narrow sandy path goes from the door straight down the middle. On the left and on the right of the path lie two long beds of dark soil that are completely EMPTY (flowers will be added later), from about 45% to 80% of the height. In the centre of the path, at about 62% of the height, a flat open sandy spot where a small animal will be drawn later. The sky at the top is calm and open.
{SCENE}
No flowers in the beds, no animals, no people, no text, no letters, no signature."""


AREAS = {
    "meadow": "a wide gentle meadow with clover and a few wildflowers, a single old oak on the left, soft hills far away",
    "brook": "a small clear brook winding through the grass with flat stones and a tiny wooden footbridge",
    "grove": "a light birch grove with ferns and moss, soft light between the white trunks",
    "hills": "rolling green hills with a winding path and a few round bushes, far blue hills on the horizon",
    "lake": "the reedy shore of a calm lake with lily pads and a small wooden jetty",
    "rocks": "mossy grey rocks and boulders with heather and small pines, a soft mountain view behind",
}


def area(k):
    return HEAD + f"""Image: a background for a calm mobile app screen, portrait 9:16, filling the whole image edge to edge (no frame, no border).
Scene: {AREAS[k]}, on a calm summer day, seen from the front. The lower 60% of the picture is fairly open ground where small animals and little houses will be placed later; keep it calm and simple. The sky at the top is calm.
{SCENE}
No animals, no people, no houses, no text, no letters, no signature."""


BGS = {
    "bg_book": HEAD + f"""Image: a background for a calm mobile app screen, portrait 9:16, filling the whole image edge to edge.
Scene: ONE single large page of warm cream paper, seen from straight above, filling almost the whole picture, with a faint deckled edge and gentle old-paper tone; NO fold, NO second page, NO spine; a thin strip of sage-green cloth binding shows only at the very edges; soft daylight. The page is EMPTY – no text, no pictures, no lines, no letters.
{SCENE}""",
    "icon": HEAD + """Image: an app icon, square 1:1, the picture fills the whole square edge to edge (no border, no rounded corners, no text, no letters).
Subject: a small cute hedgehog with a soft daisy tucked among its spines, sitting next to one small flower sprout in a mound of soil, in a gentle hand-painted picture-book style (gouache, soft muted colours); the figures are centred and fit inside the middle 60% of the square, big clear shapes that read at small size.
Background: a flat soft sage-green background with a very soft warm light behind the hedgehog.
Correct anatomy: four short legs, two small round ears, two eyes. No sparkles, no rays, nothing else in the picture.""",
}




def load(name):
    p = CAT / name
    return json.loads(p.read_text(encoding="utf-8")) if p.exists() else []


def species():
    out = []
    for f in sorted(CAT.glob("species_*.json")):
        out += json.loads(f.read_text(encoding="utf-8"))
    return out


def houses_jobs():
    hs = load("houses.json")
    jobs = {}
    for i in range(0, len(hs), 12):
        part = hs[i:i + 12]
        jobs[f"houses_{i // 12}"] = sheet(
            "a sheet of twelve tiny dwellings for little garden folk in a storybook valley, each a separate small object standing on its own patch of ground.",
            [h["desc"] for h in part] + ["a small round mossy stone"] * (12 - len(part)), 4, 3, "No animals and no people.")
    return jobs


JOBS = {}
for s in species():
    JOBS["sp_" + s["key"]] = creature(s)
for m in FLOWERS:
    JOBS["flowers_" + m] = flowers(m)
JOBS["stage_apathy"] = sheet("one small growth stage of a garden plant for a cosy mood-diary app.", ["a closed flower bud on a green stem, faded pale grey-beige tip, from a small mound of soil"], 1, 1)
JOBS["stage_love"] = sheet("one small growth stage of a garden plant for a cosy mood-diary app.", ["a closed flower bud on a green stem, soft blush-pink tip, from a small mound of soil"], 1, 1)
JOBS["stage_spark"] = sheet("one small growth stage of a garden plant for a cosy mood-diary app.", ["a closed flower bud on a green stem, deep fuchsia tip, from a small mound of soil"], 1, 1)
JOBS["stages"] = sheet("a sheet of eight small growth stages of garden plants for a cosy mood-diary app.", STAGES, 4, 2)
JOBS["treats"] = sheet("a sheet of twelve small treats for little garden folk.", [t for _, t in TREATS], 4, 3)
JOBS["hats"] = sheet("a sheet of sixteen tiny hats and head decorations for little garden folk, each shown alone, front view.", HATS, 4, 4)
JOBS["tags"] = sheet("a sheet of eight small things that stand for what a day had, for a cosy garden mood diary.", [t for _, t in TAGS], 4, 2)
WRAPS = [
    "an empty bouquet wrapping of soft crumpled kraft paper with wavy folded edges, open at the top like a wide cone, tied around the middle with a dusty-rose satin ribbon bow, front view, nothing inside",
    "an empty bouquet wrapping of two layers: cream tissue paper inside and kraft paper outside, gently ruffled, open at the top, tied with a twine bow, front view, nothing inside",
]
JOBS["tags2"] = sheet("a sheet of sixteen small everyday things that stand for what a day had, for a cosy garden mood diary. These are objects: no faces, no eyes, no animals.", [t for _, t in TAGS2], 4, 4)
JOBS["weather"] = sheet("a sheet of six small weather pictures for a cosy garden mood diary.", [t for _, t in WEATHER], 3, 2)
JOBS["wraps"] = sheet("a sheet of two empty bouquet wrappings for a cosy garden mood diary.", WRAPS, 2, 1)
JOBS["decor"] = sheet("a sheet of sixteen small things for a cosy front garden.", DECOR, 4, 4)
JOBS["badges1"] = sheet("a sheet of sixteen small round enamel pin badges with a thin gold rim, muted enamel colours.", BADGES, 4, 4)
JOBS["badges2"] = sheet("a sheet of sixteen small round enamel pin badges with a thin gold rim, muted enamel colours.", BADGES2, 4, 4)
JOBS["icons"] = HEAD + f"""Image: a sheet of small interface icons for a cosy garden mood-diary app, painted like tiny spot illustrations in an old picture book.
Style: bold, simple, instantly readable at a very small size (32 pixels): ONE object per icon, big clear silhouette, strong dark outline, flat soft gouache fill in a muted palette (sage, butter yellow, dusty rose, terracotta, cream, faded blue), very little inner detail, no background, no shadow, no ground.
These are objects: NO faces and NO eyes on any object. No text, no letters, no numbers anywhere except the single question mark on the first sign.
Layout: 4 columns x 4 rows of equal square cells on ONE flat, solid, perfectly uniform pure magenta (#FF00FF) background. One icon per cell, centred, about 70% of the cell, with clear margin; no grid lines.
Icons in order (left to right, top to bottom):
""" + "\n".join(f"{i + 1}) {t}" for i, (_, t) in enumerate(ICONS))
for s in SEASON:
    JOBS["garden_" + s] = garden(s)
for a in AREAS:
    JOBS["area_" + a] = area(a)
JOBS.update(houses_jobs())
JOBS.update(BGS)


def image_of(output):
    m = re.search(r"session id:\s*([0-9a-f-]+)", output)
    if not m:
        return None
    pngs = sorted((GEN / m.group(1)).glob("*.png"), key=lambda p: p.stat().st_mtime)
    return pngs[-1] if pngs else None


def run(name):
    dst = OUT / f"{name}.png"
    if dst.exists():
        print("skip", name, flush=True)
        return
    cmd = [shutil.which("codex.cmd") or shutil.which("codex") or "codex", "exec", "--skip-git-repo-check", "--sandbox", "read-only", "-"]
    r = None
    for _ in range(2):
        r = subprocess.run(cmd, input=JOBS[name], text=True, encoding="utf-8", errors="replace", capture_output=True, cwd=str(ROOT))
        p = image_of((r.stdout or "") + (r.stderr or ""))
        if p is not None:
            shutil.copy(p, dst)
            print("ok", name, flush=True)
            return
    print("FAIL", name, (r.stdout or "")[-300:], (r.stderr or "")[-300:], flush=True)


ICON_BASE = (
    "Image: an app icon, square 1:1, the picture fills the whole square edge to edge (no border, no rounded corners, no text, no letters).\n" + STYLE + "\n"
    "The figure is centred and fits inside the middle 60% of the square: one big clear shape that reads at a very small size, little fine detail, soft dark outline.\n"
    "Background: a flat soft sage-green background with a very soft warm glow behind the figure. No sparkles, no rays, nothing else.\n"
    "Correct anatomy: two eyes, a small smile, two tiny stubby arms resting on its body (holding nothing), two tiny feet.\n"
)
JOBS["icon_a"] = HEAD + ICON_BASE + "Subject: a round little garden-folk creature whose whole body is a big fluffy pink peony bloom of layered petals, a tiny crown of white daisies, little leaf feet; sitting, smiling, kind."
JOBS["icon_b"] = HEAD + ICON_BASE + "Subject: a little garden-folk creature whose body is a big white daisy flower head with a sunny yellow centre as its face, sitting snugly in a small terracotta flowerpot, two green leaves for arms."
JOBS["icon_c"] = HEAD + ICON_BASE + "Subject: a small round garden-folk creature made of a ripe strawberry with a leafy green cap, sitting on a little mound of soil next to one small blooming daisy sprout."


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    args = sys.argv[1:]
    if args == ["--list"]:
        print("\n".join(JOBS)); return
    names = [k for k in JOBS if k in args or any(a.endswith("*") and k.startswith(a[:-1]) for a in args)] if args else list(JOBS)
    with ThreadPoolExecutor(int(os.environ.get("JOBS", "4"))) as ex:
        list(ex.map(run, names))


if __name__ == "__main__":
    main()
