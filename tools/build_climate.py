"""Build app/src/main/assets/climate.json: weekly climate normals every 30 trail miles,
from 8 years of daily reanalysis history (Open-Meteo archive API, CC BY 4.0).
Slow on purpose: the free API is rate limited. Safe to re-run; each point is cached."""
import json, sys, time, datetime, urllib.request, urllib.parse, pathlib
import numpy as np
ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT, ASSETS = ROOT / "data" / "build", ROOT / "app" / "src" / "main" / "assets"
CACHE = OUT / "climate_raw"; CACHE.mkdir(parents=True, exist_ok=True)
fine = np.load(OUT / "fine.npy")
SPACING = 30.0
miles = list(np.arange(0, fine[-1, 2], SPACING)) + [float(fine[-1, 2])]
def at(mi):
    j = int(np.searchsorted(fine[:, 2], mi)); j = min(j, len(fine) - 1)
    return float(fine[j, 0]), float(fine[j, 1])
VARS = "temperature_2m_max,temperature_2m_min,precipitation_sum,snowfall_sum"
def fetch(lat, lon):
    q = "https://archive-api.open-meteo.com/v1/archive?" + urllib.parse.urlencode({
        "latitude": round(lat, 4), "longitude": round(lon, 4), "start_date": "2018-01-01", "end_date": "2025-12-31",
        "daily": VARS, "temperature_unit": "fahrenheit", "precipitation_unit": "inch", "timezone": "auto"})
    for attempt in range(12):
        try:
            with urllib.request.urlopen(urllib.request.Request(q, headers={"User-Agent": "at-trail-companion-build"}), timeout=120) as r:
                return json.load(r)
        except Exception as e:
            wait = 90 * (attempt + 1)
            print("  retry in %ds: %s" % (wait, e), flush=True); time.sleep(wait)
    raise SystemExit("archive fetch failed")
points = []
for n, mi in enumerate(miles):
    lat, lon = at(mi)
    c = CACHE / ("%04d.json" % round(mi))
    if c.exists(): d = json.load(open(c))
    elif "--partial" in sys.argv: continue      # test build from what is cached so far
    else:
        d = fetch(lat, lon); json.dump(d, open(c, "w")); time.sleep(65)
    dd = d["daily"]
    week = np.array([min((datetime.date.fromisoformat(t).timetuple().tm_yday - 1) // 7, 51) for t in dd["time"]])
    hi, lo, pr, sn = (np.array([np.nan if v is None else v for v in dd[k]], float) for k in VARS.split(","))
    w = []
    for k in range(52):
        m = week == k
        w.append([int(round(np.nanmean(hi[m]))), int(round(np.nanmean(lo[m]))),
                  int(round(np.nanpercentile(hi[m], 90))), int(round(np.nanpercentile(lo[m], 10))),
                  int(round(100 * np.nanmean(pr[m] >= 0.04))),      # share of days with real rain (1 mm+)
                  int(round(100 * np.nanmean(sn[m] > 0)))])          # share of days with any snow
    points.append({"mi": round(float(mi), 1), "la": round(lat, 4), "lo": round(lon, 4), "el": int(round(d.get("elevation", 0) * 3.28084)), "w": w})
    print("%d/%d mile %.0f  wk14 %s" % (n + 1, len(miles), mi, w[13]), flush=True)
json.dump({"fields": ["avgHighF", "avgLowF", "warmHighF", "coldLowF", "rainDayPct", "snowDayPct"], "years": "2018-2025", "points": points},
          open(ASSETS / "climate.json", "w"), separators=(",", ":"))
print("done", len(points))
