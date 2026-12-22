"""Where a hat sits on each resident picture: app/src/main/assets/hats.json.

For every sp_<key>_<pose> sprite: [ax, ay, hw] - the hat's centre (fractions of the picture's width and height)
and its width (fraction of the picture's width). The hat goes just above the eyes, found as the two dark round
blobs of the face and checked against the other poses of the same resident; it never floats above the head.
A pose with closed eyes borrows the place from the other poses; without eyes at all the hat sits on the top
of the silhouette.
"""
import itertools, json, os
from multiprocessing import Pool
import numpy as np
from PIL import Image
from scipy import ndimage

RES = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res", "drawable-nodpi")
OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets", "hats.json")


# Faces the search can't tell from spots, seeds or feet: the eyes of each pose, read off the picture by hand –
# the middle between them (fractions of the width and height) and their distance (fraction of the width).
FACES = {
    "sp_ligularia_bather": [(.71, .42, .21), (.68, .37, .20), (.68, .40, .19), (.71, .52, .21)],
    "sp_tomato_solace": [(.67, .52, .33), (.615, .43, .32), (.65, .45, .33), (.71, .66, .30)],
    "sp_chamomile_tea": [(.64, .41, .23), (.61, .39, .21), (.63, .40, .23), (.62, .51, .21)],
    "sp_sycamore_dancer": [(.53, .66, .185), (.53, .63, .185), (.54, .64, .185), (.485, .75, .18)],
    "sp_gomphrena_sunny": [(.70, .40, .24), (.65, .34, .26), (.66, .40, .24), (.68, .61, .24)],
    "sp_heliotrope_scribe": [(.70, .35, .21), (.685, .28, .20), (.67, .35, .20), (.73, .47, .22)],
    "sp_nasturtium_whirl": [(.73, .37, .16), (.66, .35, .15), (.78, .31, .17), (.68, .53, .15)],
}


def eyes(a):
    """Pairs that may be the eyes, best first: (score, x, y, distance). Level, like-sized, dark and round. A painted
    eye has a small light in it, a seed or a spot has none, so lit pairs win; then the more alike and the larger ones."""
    h, w = a.shape[:2]
    out = []
    for limit in (90, 60, 40):  # a dark body swallows its eyes at the higher limits
        dark = ndimage.binary_fill_holes((a[:, :, 3] > 200) & (a[:, :, :3].max(2) < limit))
        lab, _ = ndimage.label(dark)
        blobs = []
        for j, sl in enumerate(ndimage.find_objects(lab), 1):
            m = lab[sl] == j
            s = m.sum(); bh, bw = m.shape
            if w * h * 0.00015 <= s < w * h * 0.02 and 0.5 < bw / bh < 2.0 and s > 0.45 * bw * bh:
                ys, xs = np.nonzero(m)
                lit = (a[sl][:, :, :3].min(2)[m] > 130).sum() / s
                blobs.append((s, xs.mean() + sl[1].start, ys.mean() + sl[0].start, 0.01 < lit < 0.4))
        blobs.sort(reverse=True)
        for A, B in itertools.combinations(blobs[:14], 2):
            d = abs(A[1] - B[1]); dy = abs(A[2] - B[2])
            size = ((A[0] + B[0]) / 2) ** 0.5
            if dy < min(h * 0.05, d * 0.45) and 0.04 * w < d < 0.45 * w and 0.4 < A[0] / B[0] < 2.5 and 1.5 < d / size < 9:
                score = 3 * (A[3] + B[3]) + min(A[0], B[0]) / max(A[0], B[0]) + min(size / (0.05 * w), 1.5) - dy / d
                out.append((float(score), float((A[1] + B[1]) / 2 / w), float((A[2] + B[2]) / 2 / h), float(d / w)))
    return sorted(out, reverse=True)[:8]


def head(a, x, hw):
    """The top of the head under a hat: the first row well filled below it (a stem or a tuft is not a head)."""
    m = a[:, :, 3] > 120
    l, r = max(0, int(x - hw / 3)), min(a.shape[1], int(x + hw / 3) + 1)
    if r <= l:
        return 0
    ys = np.nonzero(m[:, l:r].mean(1) >= 0.7)[0]
    return ys[0] if len(ys) else 0


def top(a):
    """The top of the body: the first row at least 45% as wide as the widest, and the middle of that row."""
    m = a[:, :, 3] > 120
    widths = m.sum(1)
    for y in np.nonzero(widths >= widths.max() * 0.45)[0][:1]:
        xs = np.nonzero(m[y])[0]
        return (xs[0] + xs[-1]) / 2, y
    return a.shape[1] / 2, 0


def resident(key):
    """One resident's four pictures."""
    pics = {p: np.array(Image.open(os.path.join(RES, f"{key}_{p}.webp")).convert("RGBA")).astype(int) for p in range(4)}
    # the pairs that agree between the poses: a face keeps its place and size, a chance pair does not
    face = FACES.get(key)
    options = [[None]] * 3 if face else [eyes(pics[p]) + [None] for p in range(3)]
    best, pick = -1e9, None
    for combo in itertools.product(*options):
        got = [c for c in combo if c]
        apart = sum(abs(p[1] - q[1]) + abs(p[2] - q[2]) + 2 * abs(p[3] - q[3]) for p, q in itertools.combinations(got, 2))
        score = sum(c[0] for c in got) - 12 * apart
        if score > best:
            best, pick = score, combo
    if face:
        pick = [(0.0, *f) for f in face]
    known = [c for c in pick if c]
    out = {}
    for p, a in pics.items():
        h, w = a.shape[:2]
        e = pick[p] if p < len(pick) else None
        if e is None and known:
            e = tuple(float(np.median([c[i] for c in known])) for i in range(4))
        if e:
            d = e[3] * w
            hw = max(d * 2.6, w * 0.2)
            x, y = e[1] * w, e[2] * h - d * 1.5
            y = max(y, min(head(a, x, hw) - hw * 0.05, e[2] * h - d))
        else:
            x, y = top(a)
            hw = 0.36 * max(w, h)
        out[f"{key}_{p}"] = [round(float(v), 4) for v in (x / w, y / h, hw / w)]
    return out, bool(known)


def main():
    keys = sorted({f[:-7] for f in os.listdir(RES) if f.startswith("sp_") and f.endswith("_0.webp")})
    out, seen = {}, 0
    with Pool(6) as pool:
        for got, known in pool.map(resident, keys, chunksize=8):
            out.update(got); seen += known
    with open(OUT, "w", encoding="utf-8") as f:
        json.dump(dict(sorted(out.items())), f, separators=(",", ":"))
    print(len(out), "sprites,", seen, "of", len(keys), "residents with eyes found")


if __name__ == "__main__":
    main()
