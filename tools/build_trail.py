"""Stitch the official centerline into one south-to-north line, measure it, simplify it,
and write the app's trail.bin plus a coarse line for later steps."""
import json, math, struct, pathlib
import numpy as np
ROOT = pathlib.Path(__file__).resolve().parent.parent
RAW, OUT, ASSETS = ROOT / "data" / "raw", ROOT / "data" / "build", ROOT / "app" / "src" / "main" / "assets"
OUT.mkdir(parents=True, exist_ok=True); ASSETS.mkdir(parents=True, exist_ok=True)
SPRINGER = (34.62670, -84.19383)   # southern terminus (lat, lon)
R = 6371008.8

def hav(a, b):
    """metres between (lat,lon) arrays/tuples"""
    la1, lo1, la2, lo2 = map(np.radians, (a[..., 0], a[..., 1], b[..., 0], b[..., 1]))
    h = np.sin((la2 - la1) / 2) ** 2 + np.cos(la1) * np.cos(la2) * np.sin((lo2 - lo1) / 2) ** 2
    return 2 * R * np.arcsin(np.sqrt(h))

segs = []
for f in json.load(open(RAW / "centerline.geojson"))["features"]:
    g = f["geometry"]
    parts = [g["coordinates"]] if g["type"] == "LineString" else g["coordinates"]
    for p in parts:
        a = np.array(p, dtype=np.float64)[:, :2][:, ::-1]   # -> lat, lon
        if len(a) >= 2: segs.append(a)
print("parts", len(segs), "raw points", sum(len(s) for s in segs))

ends = np.array([[s[0], s[-1]] for s in segs])            # (n, 2, 2)
used = np.zeros(len(segs), bool)
sp = np.array(SPRINGER)
d0 = hav(ends.reshape(-1, 2), sp[None, :]).reshape(-1, 2)
i, e = np.unravel_index(np.argmin(d0), d0.shape)
print("start part is %.0f m from Springer" % d0[i, e])
chain, gaps = [], []
cur = None
while True:
    s = segs[i] if e == 0 else segs[i][::-1]
    chain.append(s); used[i] = True; cur = s[-1]
    if used.all(): break
    d = hav(ends.reshape(-1, 2), cur[None, :]).reshape(-1, 2)
    d[used] = np.inf
    i, e = np.unravel_index(np.argmin(d), d.shape)
    if d[i, e] > 30: gaps.append((len(chain), float(d[i, e]), cur.tolist()))
    if d[i, e] > 20000:
        print("stopping: nearest unused part is %.0f m away, %d parts unused" % (d[i, e], (~used).sum())); break
pts = np.concatenate(chain)
keep = np.ones(len(pts), bool); keep[1:] = hav(pts[1:], pts[:-1]) > 0.01
pts = pts[keep]
step = hav(pts[1:], pts[:-1])
cum = np.concatenate([[0], np.cumsum(step)])
print("stitched points", len(pts), "length %.1f mi" % (cum[-1] / 1609.344), "end", pts[-1].tolist())
print("gaps > 30 m:", len(gaps)); [print("  after part %d: %.0f m at %s" % g) for g in gaps[:40]]
print("unused parts", int((~used).sum()), "unused length %.1f mi" % (sum(hav(s[1:], s[:-1]).sum() for k, s in enumerate(segs) if not used[k]) / 1609.344))

def simplify(p, tol):
    """Douglas-Peucker, metres, local flat projection per call"""
    lat0 = math.radians(p[:, 0].mean())
    xy = np.column_stack([np.radians(p[:, 1]) * R * math.cos(lat0), np.radians(p[:, 0]) * R])
    keep = np.zeros(len(p), bool); keep[0] = keep[-1] = True
    stack = [(0, len(p) - 1)]
    while stack:
        a, b = stack.pop()
        if b - a < 2: continue
        seg = xy[b] - xy[a]; L = np.hypot(*seg)
        rel = xy[a + 1:b] - xy[a]
        dist = np.abs(rel[:, 0] * seg[1] - rel[:, 1] * seg[0]) / L if L > 0 else np.hypot(rel[:, 0], rel[:, 1])
        k = int(np.argmax(dist))
        if dist[k] > tol:
            m = a + 1 + k; keep[m] = True; stack += [(a, m), (m, b)]
    return keep

def simplify_chunked(p, tol, chunk=20000):
    keep = np.zeros(len(p), bool)
    for a in range(0, len(p) - 1, chunk):
        b = min(a + chunk, len(p) - 1)
        keep[a:b + 1] |= simplify(p[a:b + 1], tol)
    return keep

k = simplify_chunked(pts, 3.0)
fine, fine_mi = pts[k], cum[k] / 1609.344            # keeps the true measured mileage
print("app line points", len(fine))
with open(ASSETS / "trail.bin", "wb") as f:
    f.write(struct.pack("<i", len(fine)))
    f.write(np.round(fine * 1e6).astype("<i4").tobytes())   # lat,lon pairs in 1e-6 degrees
    f.write(fine_mi.astype("<f4").tobytes())
kc = simplify_chunked(pts, 60.0)
np.save(OUT / "coarse.npy", np.column_stack([pts[kc], cum[kc] / 1609.344]))
np.save(OUT / "fine.npy", np.column_stack([fine, fine_mi]))
print("coarse points", int(kc.sum()), "total miles %.1f" % fine_mi[-1])
