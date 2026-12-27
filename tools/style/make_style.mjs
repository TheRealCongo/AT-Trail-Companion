// Emit the offline map style: Protomaps "light" basemap layers, fonts and icons read from app assets.
import { layers, namedFlavor } from "@protomaps/basemaps";
import fs from "node:fs";
// "Classic Trail" tint: parchment ground, woodland greens, soft blue water
const base = namedFlavor("light");
const flavor = { ...base, background: "#d9cfb2", earth: "#ece3c9", water: "#8fc4d6",
  wood_a: "#d3dfbc", wood_b: "#c6d7ac", park_a: "#d6e0be", park_b: "#c8d8ae", scrub_a: "#d6ddb9", scrub_b: "#c2d1a3",
  landcover: { ...base.landcover, forest: "rgba(204, 220, 178, 1)", grassland: "rgba(216, 226, 180, 1)", farmland: "rgba(226, 226, 186, 1)",
    scrub: "rgba(214, 221, 185, 1)", barren: "rgba(236, 224, 196, 1)", urban_area: "rgba(226, 218, 200, 1)" } };
const ls = layers("protomaps", flavor, { lang: "en" });
const style = {
  version: 8,
  glyphs: "asset://fonts/{fontstack}/{range}.pbf",
  sprite: "asset://sprites/light",
  sources: { protomaps: { type: "vector", url: "__PMTILES_URL__", attribution: "© OpenStreetMap" } },
  layers: ls,
};
// font names lose their spaces so each maps to a plain asset folder
const fonts = new Set();
const out = JSON.stringify(style).replace(/"(Noto Sans[^"]*)"/g, (m, n) => { fonts.add(n); return '"' + n.replace(/ /g, "") + '"'; });
fs.writeFileSync(process.argv[2], out);
console.log("layers", ls.length, "fonts", [...fonts].join(" | "));
