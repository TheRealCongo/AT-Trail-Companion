"""Build app/src/main/assets/stops.json: official A.T. facilities (NPS APPA / ATC) plus
water sources and towns from OpenStreetMap, each with its trail mile and distance off trail."""
import json, math, re, sys, time, urllib.request, urllib.parse, pathlib
import numpy as np
ROOT = pathlib.Path(__file__).resolve().parent.parent
RAW, OUT, ASSETS = ROOT / "data" / "raw", ROOT / "data" / "build", ROOT / "app" / "src" / "main" / "assets"
R = 6371008.8
fine = np.load(OUT / "fine.npy"); coarse = np.load(OUT / "coarse.npy")
lat0 = math.radians(40.0)
def xy(lat, lon):            # flat metres, good enough for nearest-point search
    return np.radians(lon) * R * np.cos(np.radians(lat)), np.radians(lat) * R
FX, FY = xy(fine[:, 0], fine[:, 1])

def project(lat, lon):
    """-> (trail mile, metres off trail) using the nearest point on the nearest segments"""
    coslat = math.cos(math.radians(lat))
    px, py = math.radians(lon) * R * coslat, math.radians(lat) * R
    fx = np.radians(fine[:, 1]) * R * coslat
    d2 = (fx - px) ** 2 + (FY - py) ** 2
    j = int(np.argmin(d2))
    best = (math.sqrt(d2[j]), fine[j, 2])
    for a in (j - 1, j):
        if a < 0 or a + 1 >= len(fine): continue
        ax, ay, bx, by = fx[a], FY[a], fx[a + 1], FY[a + 1]
        L2 = (bx - ax) ** 2 + (by - ay) ** 2
        if L2 == 0: continue
        t = max(0.0, min(1.0, ((px - ax) * (bx - ax) + (py - ay) * (by - ay)) / L2))
        d = math.hypot(px - (ax + t * (bx - ax)), py - (ay + t * (by - ay)))
        if d < best[0]: best = (d, fine[a, 2] + t * (fine[a + 1, 2] - fine[a, 2]))
    return float(best[1]), float(best[0])

stops = []
def add(t, name, lat, lon, max_off, extra=None):
    mi, off = project(lat, lon)
    if off > max_off: return None
    s = {"t": t, "n": name, "la": round(lat, 6), "lo": round(lon, 6), "mi": round(mi, 2), "off": int(round(off))}
    if extra: s["x"] = extra
    stops.append(s); return s

def feats(name):
    for f in json.load(open(RAW / f"{name}.geojson"))["features"]:
        if f.get("geometry"):
            lon, lat = f["geometry"]["coordinates"][:2]
            yield f["properties"], lat, lon
def clean(n): return re.sub(r"\s+", " ", (n or "").strip())
def bear(p):
    b = [w for k, w in (("Food_Boxe", "bear box"), ("Food_Cabl", "bear cables"), ("Food_Pole", "bear pole")) if (p.get(k) or 0) > 0]
    return b

for p, lat, lon in feats("shelters"):
    add("shelter", clean(p["Name"]) or "Shelter", lat, lon, 1500, bear(p))
for p, lat, lon in feats("campsites"):
    x = bear(p)
    if (p.get("Tents") or 0) > 0: x.insert(0, "%d tent site%s" % (p["Tents"], "" if p["Tents"] == 1 else "s"))
    add("camp", clean(p["Name"]) or "Campsite", lat, lon, 1500, x)
for p, lat, lon in feats("parking"):
    x = []
    if (p.get("Parking_S") or 0) > 0: x.append("%d parking spaces" % p["Parking_S"])
    add("road", clean(p["Name"]) or "Trailhead parking", lat, lon, 1500, x)
# a privy becomes a note on the shelter or campsite it belongs to
sc = [s for s in stops if s["t"] in ("shelter", "camp")]
for p, lat, lon in feats("privies"):
    best, bd = None, 250.0
    for s in sc:
        d = math.hypot((s["lo"] - lon) * 111320 * math.cos(math.radians(lat)), (s["la"] - lat) * 110540)
        if d < bd: best, bd = s, d
    if best is not None and "privy" not in best.setdefault("x", []): best["x"].append("privy")
print("official:", {t: sum(1 for s in stops if s["t"] == t) for t in ("shelter", "camp", "road")})

def overpass(q):
    data = urllib.parse.urlencode({"data": q}).encode()
    for attempt in range(8):
        try:
            req = urllib.request.Request("https://overpass-api.de/api/interpreter", data=data, headers={"User-Agent": "at-trail-companion-build"})
            with urllib.request.urlopen(req, timeout=240) as r: return json.load(r)["elements"]
        except Exception as e:
            print("  overpass retry:", e, file=sys.stderr); time.sleep(10 * (attempt + 1))
    raise SystemExit("overpass failed")
def chunks(line, n):
    for a in range(0, len(line) - 1, n - 1): yield line[a:a + n]
def poly(c): return ",".join("%.5f,%.5f" % (la, lo) for la, lo in c[:, :2])

cache = OUT / "osm_water.json"
if cache.exists(): water = json.load(open(cache))
else:
    water = {}
    cs = list(chunks(coarse, 150))
    for i, c in enumerate(cs):
        p = poly(c)
        els = overpass(f'[out:json][timeout:180];(node(around:300,{p})[amenity=drinking_water];node(around:300,{p})[natural=spring];node(around:300,{p})[man_made=water_tap];);out;')
        for e in els: water[str(e["id"])] = e
        print("  water chunk %d/%d -> %d" % (i + 1, len(cs), len(water)), flush=True); time.sleep(1.5)
    json.dump(water, open(cache, "w"))
seen = []
for e in water.values():
    tg = e.get("tags", {})
    if tg.get("drinking_water") == "no" and tg.get("natural") != "spring": continue
    if tg.get("access") in ("private", "no"): continue
    kind = "Spring" if tg.get("natural") == "spring" else "Drinking water"
    if any(abs(e["lat"] - a) < 0.0003 and abs(e["lon"] - b) < 0.0003 for a, b in seen): continue
    seen.append((e["lat"], e["lon"]))
    x = [kind.lower()] if tg.get("name") else []
    if tg.get("seasonal") in ("yes", "summer", "winter", "spring", "autumn"): x.append("seasonal")
    add("water", clean(tg.get("name")) or kind, e["lat"], e["lon"], 300, x)

# stream and river crossings: most trail water is a creek the trail steps over
cache = OUT / "osm_streams.json"
if cache.exists(): streams = json.load(open(cache))
else:
    streams = {}
    cs = list(chunks(coarse, 150))
    for i, c in enumerate(cs):
        els = overpass(f'[out:json][timeout:180];way(around:90,{poly(c)})[waterway~"^(stream|river)$"];out tags geom;')
        for e in els: streams[str(e["id"])] = e
        print("  stream chunk %d/%d -> %d" % (i + 1, len(cs), len(streams)), flush=True); time.sleep(1.5)
    json.dump(streams, open(cache, "w"))
have = sorted(s["mi"] for s in stops if s["t"] == "water")
cross = []
for e in streams.values():
    tg = e.get("tags", {})
    if tg.get("tunnel") in ("yes", "culvert") and tg.get("waterway") == "river": continue
    best = None
    for g in e.get("geometry", []):
        mi, off = project(g["lat"], g["lon"])
        if best is None or off < best[1]: best = (mi, off, g["lat"], g["lon"])
    if best is None or best[1] > 40: continue
    cross.append((best[0], best[2], best[3], clean(tg.get("name")), tg))
cross.sort(key=lambda c: c[0])
last = {}
for mi, lat, lon, name, tg in cross:
    key = name or "?"
    if key in last and mi - last[key] < (0.25 if name else 0.08): continue      # the same creek met again, or split ways
    last[key] = mi
    if any(abs(mi - h) < 0.03 for h in have): continue
    x = ["river" if tg.get("waterway") == "river" else "stream"]
    if tg.get("intermittent") == "yes" or tg.get("seasonal") in ("yes", "summer", "winter", "spring", "autumn"): x.append("seasonal")
    add("water", name or "Stream crossing", lat, lon, 60, x)
print("stream crossings added:", sum(1 for s in stops if s["t"] == "water") - len(have))

cache = OUT / "osm_towns.json"
if cache.exists(): towns = json.load(open(cache))
else:
    towns = {}
    thin = coarse[::25]; thin = np.vstack([thin, coarse[-1:]])
    cs = list(chunks(thin, 120))
    for i, c in enumerate(cs):
        els = overpass(f'[out:json][timeout:180];node(around:8000,{poly(c)})[place~"^(city|town|village)$"];out;')
        for e in els: towns[str(e["id"])] = e
        print("  town chunk %d/%d -> %d" % (i + 1, len(cs), len(towns)), flush=True); time.sleep(1.5)
    json.dump(towns, open(cache, "w"))
for e in towns.values():
    tg = e.get("tags", {})
    if not tg.get("name"): continue
    x = [tg["place"]]
    if tg.get("population", "").isdigit(): x.append("pop. {:,}".format(int(tg["population"])))
    add("town", clean(tg["name"]), e["lat"], e["lon"], 8000, x)

stops.sort(key=lambda s: s["mi"])
json.dump(stops, open(ASSETS / "stops.json", "w"), separators=(",", ":"))
print("total", len(stops), {t: sum(1 for s in stops if s["t"] == t) for t in ("shelter", "camp", "road", "water", "town")})
print("first 12:"); [print("  %7.2f mi  %-7s %-45s %5d m off %s" % (s["mi"], s["t"], s["n"][:45], s["off"], s.get("x", ""))) for s in stops[:12]]
