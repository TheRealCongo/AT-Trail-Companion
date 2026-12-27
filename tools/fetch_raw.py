"""Download the official A.T. centerline and facilities (NPS APPA / ATC) as GeoJSON."""
import json, sys, time, urllib.request, urllib.parse, pathlib
RAW = pathlib.Path(__file__).resolve().parent.parent / "data" / "raw"
B = "https://services1.arcgis.com/fBc8EJBxQRMcHlei/ArcGIS/rest/services"
LAYERS = {
    "centerline": (f"{B}/ANST_Centerline/FeatureServer/0", "OBJECTID,Length_Ft,Trail_Club"),
    "campsites": (f"{B}/ANST_Facilities/FeatureServer/1", "OBJECTID,Name,Status,Tents,Food_Boxe,Food_Cabl,Food_Pole,County"),
    "parking": (f"{B}/ANST_Facilities/FeatureServer/2", "OBJECTID,Name,Status,Parking_S,RIP_Name,County"),
    "privies": (f"{B}/ANST_Facilities/FeatureServer/3", "OBJECTID,Name,Status"),
    "shelters": (f"{B}/ANST_Facilities/FeatureServer/4", "OBJECTID,Name,Status,Floor_Spac,Food_Boxe,Food_Cabl,Food_Pole,County"),
}
def get(url, params):
    q = url + "/query?" + urllib.parse.urlencode(params)
    for attempt in range(5):
        try:
            with urllib.request.urlopen(urllib.request.Request(q, headers={"User-Agent": "at-trail-companion-build"}), timeout=120) as r:
                return json.load(r)
        except Exception as e:
            print("retry", e, file=sys.stderr); time.sleep(3 * (attempt + 1))
    raise SystemExit("failed " + q)
for name, (url, fields) in LAYERS.items():
    feats, off = [], 0
    while True:
        d = get(url, {"where": "1=1", "outFields": fields, "outSR": 4326, "f": "geojson",
                      "orderByFields": "OBJECTID", "resultOffset": off, "resultRecordCount": 500})
        fs = d.get("features", [])
        feats += fs; off += len(fs)
        if not fs or not d.get("properties", {}).get("exceededTransferLimit"): break
    json.dump({"type": "FeatureCollection", "features": feats}, open(RAW / f"{name}.geojson", "w"))
    print(name, len(feats))
