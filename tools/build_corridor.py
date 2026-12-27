"""Write data/build/corridor_<km>.geojson: the trail buffered by <km> each side, for the map extract."""
import json, math, sys, pathlib
import numpy as np
from shapely.geometry import LineString, mapping
from shapely.ops import transform
ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = ROOT / "data" / "build"
km = float(sys.argv[1])
c = np.load(OUT / "coarse.npy")
kx, ky = 111.32 * math.cos(math.radians(40.0)), 110.57
line = LineString([(lo * kx, la * ky) for la, lo, _ in c])
poly = line.buffer(km, resolution=4).simplify(km / 20)
poly = transform(lambda x, y: (x / kx, y / ky), poly)
json.dump({"type": "Feature", "properties": {}, "geometry": mapping(poly)}, open(OUT / ("corridor_%g.geojson" % km), "w"))
print("corridor %g km, %d vertices" % (km, len(poly.exterior.coords)))
