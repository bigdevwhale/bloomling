"""Where a hat sits on each resident picture: app/src/main/assets/hats.json.

For every sp_<key>_<pose> sprite: [ax, ay, hw] - the hat's centre (fractions of the picture's width and height)
and its width (fraction of the picture's width). The hat goes just above the eyes, found as the two dark round
blobs of the face; a pose with closed eyes borrows the place from another pose of the same resident, measured
from the top of the silhouette; without eyes at all the hat sits on the top of the silhouette.
"""
import json, os, sys
import numpy as np
from PIL import Image
from scipy import ndimage

RES = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res", "drawable-nodpi")
OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets", "hats.json")


def eyes(a):
    h, w = a.shape[:2]
    dark = ndimage.binary_fill_holes((a[:, :, 3] > 200) & (a[:, :, :3].max(2) < 90))
    lab, _ = ndimage.label(dark)
    blobs = []
    for j, sl in enumerate(ndimage.find_objects(lab), 1):
        m = lab[sl] == j
        s = m.sum(); bh, bw = m.shape
        if s >= w * h * 0.00015 and 0.5 < bw / bh < 2.0 and s > 0.45 * bw * bh:
            ys, xs = np.nonzero(m)
            blobs.append((s, xs.mean() + sl[1].start, ys.mean() + sl[0].start))
    blobs.sort(reverse=True)
    for i in range(min(6, len(blobs))):
        for k in range(i + 1, min(6, len(blobs))):
            A, B = blobs[i], blobs[k]
            if abs(A[2] - B[2]) < h * 0.04 and 0.04 * w < abs(A[1] - B[1]) < 0.45 * w and 0.4 < A[0] / B[0] < 2.5:
                return (A[1] + B[1]) / 2, (A[2] + B[2]) / 2, abs(A[1] - B[1])
    return None


def top(a):
    """The top of the body: the first row at least 45% as wide as the widest, and the middle of that row."""
    m = a[:, :, 3] > 120
    widths = m.sum(1)
    for y in np.nonzero(widths >= widths.max() * 0.45)[0][:1]:
        xs = np.nonzero(m[y])[0]
        return (xs[0] + xs[-1]) / 2, y
    return a.shape[1] / 2, 0


def main():
    sprites = {}
    for f in sorted(os.listdir(RES)):
        if f.startswith("sp_") and f.endswith(".webp"):
            sprites[f[:-5]] = np.array(Image.open(os.path.join(RES, f)).convert("RGBA")).astype(int)
    out, by_species = {}, {}
    for name, a in sprites.items():
        e = eyes(a)
        if e:
            h, w = a.shape[:2]
            ex, ey, d = e
            hw = max(d * 2.6, w * 0.2)
            out[name] = [ex / w, (ey - d * 1.5) / h, hw / w]
            tx, ty = top(a)
            by_species.setdefault(name.rsplit("_", 1)[0], ((ex - tx) / w, (ey - d * 1.5 - ty) / h, hw / w))
    for name, a in sprites.items():
        if name in out:
            continue
        h, w = a.shape[:2]
        tx, ty = top(a)
        rel = by_species.get(name.rsplit("_", 1)[0])
        if rel:
            out[name] = [tx / w + rel[0], ty / h + rel[1], rel[2]]
        else:
            out[name] = [tx / w, ty / h, 0.36 * max(w, h) / w]
    out = {k: [round(x, 4) for x in v] for k, v in sorted(out.items())}
    with open(OUT, "w", encoding="utf-8") as f:
        json.dump(out, f, separators=(",", ":"))
    print(len(out), "sprites,", len(by_species), "residents with eyes found")


if __name__ == "__main__":
    main()
