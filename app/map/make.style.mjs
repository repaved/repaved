// Makes the map's two style files, day.json and night.json, in
// app/src/main/assets/map/. The two differ only in color, so they are
// made from one description here instead of kept in step by hand.
//
//     node app/map/make.style.mjs           writes both files
//     node app/map/make.style.mjs --check   fails if a file is stale
//
// It needs Node 22 or later and nothing else. Change the look here,
// run it, and commit this file with both style files.

import { readFileSync, writeFileSync } from "node:fs";

// ---- Constants --------------------------------------------------------

const OUT = new URL("../src/main/assets/map/", import.meta.url);

const TILES = "https://tiles.openfreemap.org/planet";

const CREDIT = "© OpenStreetMap contributors, OpenMapTiles, OpenFreeMap";

const SOURCE = "openmaptiles";

// The label font, and its two weights. These are the names of the
// folders of letter files, and of the lists in "font-faces".
const FONT = "dinish";

const NAME_WEIGHT = "500";

const NUMBER_WEIGHT = "700";

// Labels are 15% larger than the first draft. Icons grow with them.
const SIZE = 1.15;

// Icons are drawn at twice their size, so the style halves them.
const ICON_SCALE = 0.5;

// The colors. Day is the set called "Brighter" in the map lab.
const PALETTES = {
  day: {
    land: "#f4f3f5",
    commercial: "#ffead2",
    school: "#fbf0bf",
    hospital: "#ffdfe0",
    park: "#a6e89c",
    pitch: "#8ddf86",
    wood: "#8fdb8a",
    water: "#74d0ff",
    building: "#ebe4e0",
    buildingSide: "#e2d9d3",
    service: "#d8dcec",
    minor: "#b7c1e0",
    secondary: "#9aa9d6",
    primary: "#7c90cb",
    motorway: "#566fb8",
    casing: "#ffffff",
    text: "#17213a",
    halo: "#ffffff",
    waterText: "#0b6fae",
    route: "#0a5cff",
    routeCasing: "#0a37a8",
    otherRoute: "#77839c",
  },
  night: {
    land: "#152030",
    commercial: "#1f2b40",
    school: "#1f2f3d",
    hospital: "#2b2a40",
    park: "#18483d",
    pitch: "#1b5344",
    wood: "#174a3c",
    water: "#0d4a74",
    building: "#26344c",
    buildingSide: "#2c3b56",
    service: "#2a3a54",
    minor: "#4a5e7f",
    secondary: "#5a7196",
    primary: "#7089b0",
    motorway: "#8fa9d3",
    casing: "#0f1722",
    text: "#f4f7fb",
    halo: "#0f1722",
    waterText: "#8fd0f2",
    route: "#4b9bff",
    routeCasing: "#dcebff",
    otherRoute: "#8b97ad",
  },
};

// Each kind of place: the classes of map data it covers, the color of
// its name by day and by night, and how many it may show. A lower rank
// is a better-known place.
const PLACES = [
  {
    id: "park",
    classes: ["park", "golf"],
    text: { day: "#1d6b2d", night: "#a6e8b4" },
    lowestRank: 12,
  },
  {
    id: "food",
    classes: ["restaurant", "fast_food", "cafe", "bar", "ice_cream"],
    text: { day: "#a84b00", night: "#ffc07d" },
    lowestRank: 26,
  },
  {
    id: "hotel",
    classes: ["lodging"],
    text: { day: "#a01b62", night: "#ffb7da" },
    lowestRank: 30,
  },
  {
    id: "health",
    classes: ["pharmacy", "hospital"],
    text: { day: "#b01a2b", night: "#ffb1b8" },
    lowestRank: 40,
  },
  {
    id: "grocery",
    classes: ["grocery"],
    text: { day: "#5a2bb8", night: "#d3c0ff" },
    lowestRank: 20,
  },
  {
    id: "fuel",
    classes: ["fuel"],
    text: { day: "#07626c", night: "#8fe8f2" },
    lowestRank: 60,
  },
];

// Each kind of road: its classes, and its width at zoom 12, 15 and
// 18.5. The order here is the order they are drawn in.
const ROADS = [
  { id: "service", classes: ["service"], widths: [0, 0.8, 11] },
  { id: "minor", classes: ["minor"], widths: [0.5, 3.4, 40] },
  {
    id: "secondary",
    classes: ["secondary", "tertiary"],
    widths: [1.2, 6, 64],
  },
  { id: "primary", classes: ["primary", "trunk"], widths: [2, 8, 74] },
  { id: "motorway", classes: ["motorway"], widths: [2.6, 9, 92] },
];

// How much wider a road's edge is than the road, at the same zooms.
const CASING = [0.8, 2, 9];

// English street words and their short forms. A word is shortened
// only at the very end of a name.
const SHORT_WORDS = [
  ["Avenue", "Ave"],
  ["Street", "St"],
  ["Boulevard", "Blvd"],
  ["Highway", "Hwy"],
  ["Road", "Rd"],
  ["Drive", "Dr"],
  ["Lane", "Ln"],
  ["Court", "Ct"],
  ["Place", "Pl"],
  ["Parkway", "Pkwy"],
  ["Circle", "Cir"],
  ["Trail North", "Trl N"],
  ["Trail", "Trl"],
  ["Road North", "Rd N"],
  ["Avenue North", "Ave N"],
  ["Street North", "St N"],
];

const EMPTY = { type: "FeatureCollection", features: [] };

// ---- Small parts of a style ---------------------------------------------

function isClass(...classes) {
  return ["match", ["get", "class"], classes, true, false];
}

function isLine() {
  const lines = ["LineString", "MultiLineString"];

  return ["match", ["geometry-type"], lines, true, false];
}

// A width that grows with the zoom, faster as the map gets close.
function widthByZoom([far, middle, near]) {
  const curve = ["interpolate", ["exponential", 1.7], ["zoom"]];
  const flat = [4, far * 0.7, 11, far * 0.7];

  return [...curve, ...flat, 12, far, 15, middle, 18.5, near];
}

// A name with its last word shortened, when that word is on the list.
function shortName() {
  const name = ["var", "n"];
  const cases = [];

  for (const [long, short] of SHORT_WORDS) {
    const start = ["max", 0, ["-", ["length", name], long.length + 1]];
    const keep = ["-", ["length", name], long.length];

    cases.push(["==", ["slice", name, start], ` ${long}`]);
    cases.push(["concat", ["slice", name, 0, keep], short]);
  }

  return ["let", "n", ["to-string", ["get", "name"]], ["case", ...cases, name]];
}

// ---- Layers -------------------------------------------------------------

function fill(id, layer, filter, color) {
  return {
    id,
    type: "fill",
    source: SOURCE,
    "source-layer": layer,
    ...(filter ? { filter } : {}),
    paint: { "fill-color": color },
  };
}

// The map from far away: water, borders and the biggest roads.
function farLayers(colors) {
  const round = { "line-cap": "round", "line-join": "round" };
  const inland = ["!=", ["get", "maritime"], 1];
  const bigRoads = ["all", isLine(), isClass("trunk", "primary")];
  const motorways = ["all", isLine(), isClass("motorway")];
  const zoom = ["interpolate", ["linear"], ["zoom"]];

  return [
    {
      id: "w-water",
      type: "fill",
      source: SOURCE,
      "source-layer": "water",
      maxzoom: 11,
      paint: { "fill-color": colors.water },
    },
    {
      id: "w-state",
      type: "line",
      source: SOURCE,
      "source-layer": "boundary",
      maxzoom: 11,
      filter: ["all", ["<=", ["get", "admin_level"], 4], inland],
      paint: {
        "line-color": colors.secondary,
        "line-width": ["match", ["get", "admin_level"], 2, 3, 1.6],
        "line-dasharray": [3, 2],
      },
    },
    {
      id: "w-road2",
      type: "line",
      source: SOURCE,
      "source-layer": "transportation",
      minzoom: 6,
      maxzoom: 11,
      filter: bigRoads,
      paint: { "line-color": colors.minor, "line-width": 1.6 },
    },
    {
      id: "w-road",
      type: "line",
      source: SOURCE,
      "source-layer": "transportation",
      maxzoom: 11,
      filter: motorways,
      layout: round,
      paint: {
        "line-color": colors.primary,
        "line-width": [...zoom, 4, 1.2, 8, 3.4, 11, 5],
      },
    },
  ];
}

function groundLayers(colors) {
  return [
    fill(
      "commercial",
      "landuse",
      isClass("commercial", "retail", "industrial"),
      colors.commercial,
    ),
    fill("school", "landuse", isClass("school", "university"), colors.school),
    fill("hospital", "landuse", isClass("hospital"), colors.hospital),
    fill("grass", "landcover", isClass("grass"), colors.park),
    fill("wood", "landcover", isClass("wood"), colors.wood),
    fill("park", "park", null, colors.park),
    fill(
      "pitch",
      "landuse",
      isClass("pitch", "cemetery", "playground"),
      colors.pitch,
    ),
    fill("water", "water", null, colors.water),
    fill("building-flat", "building", null, colors.building),
  ];
}

function roadLayer(road, colors, isCasing) {
  const widths = isCasing
    ? road.widths.map((width, at) => width + CASING[at])
    : road.widths;

  return {
    id: `road-${road.id}${isCasing ? "-casing" : ""}`,
    type: "line",
    source: SOURCE,
    "source-layer": "transportation",
    filter: ["all", isLine(), isClass(...road.classes)],
    layout: { "line-cap": "round", "line-join": "round" },
    paint: {
      "line-color": isCasing ? colors.casing : colors[road.id],
      "line-width": widthByZoom(widths),
    },
  };
}

// The route and the other routes on offer. Empty until 0.6.
function routeLayers(colors) {
  const round = { "line-cap": "round", "line-join": "round" };
  const isKind = (kind) => ["==", ["get", "k"], kind];

  return [
    {
      id: "alt",
      type: "line",
      source: "route",
      filter: isKind("alt"),
      layout: round,
      paint: {
        "line-color": colors.otherRoute,
        "line-width": widthByZoom([4, 9, 18]),
      },
    },
    {
      id: "route-case",
      type: "line",
      source: "route",
      filter: isKind("main"),
      layout: round,
      paint: {
        "line-color": colors.routeCasing,
        "line-width": widthByZoom([7, 13, 34]),
      },
    },
    {
      id: "route",
      type: "line",
      source: "route",
      filter: isKind("main"),
      layout: round,
      paint: {
        "line-color": colors.route,
        "line-width": widthByZoom([4.5, 9, 25]),
      },
    },
  ];
}

function buildingLayer(colors) {
  const height = ["coalesce", ["get", "render_height"], 4];

  return {
    id: "building-low-3d",
    type: "fill-extrusion",
    source: SOURCE,
    "source-layer": "building",
    minzoom: 15,
    paint: {
      "fill-extrusion-color": colors.buildingSide,
      "fill-extrusion-height": ["min", height, 5],
      "fill-extrusion-opacity": 0.85,
    },
  };
}

function waterNameLayer(colors) {
  return {
    id: "water-name",
    type: "symbol",
    source: SOURCE,
    "source-layer": "water_name",
    layout: {
      "text-field": ["get", "name"],
      "text-font": [`${FONT}-${NAME_WEIGHT}`],
      "text-size": 20 * SIZE,
    },
    paint: {
      "text-color": colors.waterText,
      "text-halo-color": colors.halo,
      "text-halo-width": 2,
    },
  };
}

// Names of states and towns, for the map from far away. Their source
// is empty until the route preview in 0.6 fills it.
function townLayers(colors) {
  const isState = ["==", ["get", "c"], "state"];
  const showsByNow = ["<=", ["get", "z"], ["+", ["zoom"], 1]];

  return [
    {
      id: "w-stname",
      type: "symbol",
      source: "towns",
      maxzoom: 8,
      filter: isState,
      layout: {
        "text-field": ["get", "n"],
        "text-font": [`${FONT}-${NAME_WEIGHT}`],
        "text-size": 19 * SIZE,
        "text-transform": "uppercase",
        "text-letter-spacing": 0.12,
        "text-padding": 10,
      },
      paint: {
        "text-color": colors.motorway,
        "text-halo-color": colors.halo,
        "text-halo-width": 2,
      },
    },
    {
      id: "w-town",
      type: "symbol",
      source: "towns",
      maxzoom: 11,
      filter: ["all", ["!=", ["get", "c"], "state"], showsByNow],
      layout: {
        "text-field": ["get", "n"],
        "text-font": [`${FONT}-${NAME_WEIGHT}`],
        "text-size": 24 * SIZE,
        "symbol-sort-key": ["get", "r"],
        "text-padding": 12,
      },
      paint: {
        "text-color": colors.text,
        "text-halo-color": colors.halo,
        "text-halo-width": 3,
      },
    },
  ];
}

function placeLayer(place, colors, time) {
  const isKnown = ["<=", ["get", "rank"], place.lowestRank];

  return {
    id: `poi-${place.id}`,
    type: "symbol",
    source: SOURCE,
    "source-layer": "poi",
    minzoom: 15.2,
    filter: ["all", isClass(...place.classes), ["has", "name"], isKnown],
    layout: {
      "icon-image": `poi-${place.id}-${time[0]}`,
      "icon-size": ICON_SCALE * SIZE,
      "text-field": ["get", "name"],
      "text-font": [`${FONT}-${NAME_WEIGHT}`],
      "text-size": 20 * SIZE,
      "text-max-width": 8,
      "text-anchor": "top",
      "text-offset": [0, 0.95],
      "text-padding": 14,
      "icon-padding": 14,
      "symbol-sort-key": ["get", "rank"],
      "text-optional": false,
    },
    paint: {
      "text-color": place.text[time],
      "text-halo-color": colors.halo,
      "text-halo-width": 2.4,
    },
  };
}

function roadNameLayer(id, classes, size, minzoom, colors) {
  return {
    id,
    type: "symbol",
    source: SOURCE,
    "source-layer": "transportation_name",
    minzoom,
    filter: isClass(...classes),
    layout: {
      "symbol-placement": "line",
      "symbol-spacing": 700,
      "text-field": shortName(),
      "text-font": [`${FONT}-${NAME_WEIGHT}`],
      "text-size": size * SIZE,
      "text-pitch-alignment": "viewport",
      "text-rotation-alignment": "map",
      "text-max-angle": 18,
      "text-padding": 24,
    },
    paint: {
      "text-color": colors.text,
      "text-halo-color": colors.halo,
      "text-halo-width": 3,
    },
  };
}

function roadNameLayers(colors) {
  const small = ["minor", "tertiary"];
  const big = ["secondary", "primary", "trunk", "motorway"];

  return [
    roadNameLayer("street-name", small, 23, 16.2, colors),
    roadNameLayer("main-road-name", big, 29, 12, colors),
  ];
}

// A road number on its sign. The sign stays upright and faces the
// driver, however the map is turned.
function shieldLayer({ id, filter, text, icon, color, spacing }) {
  return {
    id,
    type: "symbol",
    source: SOURCE,
    "source-layer": "transportation_name",
    minzoom: 11,
    filter,
    layout: {
      "symbol-placement": "line",
      "symbol-spacing": spacing,
      "icon-image": icon,
      "icon-size": ICON_SCALE * SIZE,
      "icon-rotation-alignment": "viewport",
      "text-rotation-alignment": "viewport",
      "text-pitch-alignment": "viewport",
      "icon-pitch-alignment": "viewport",
      "text-field": text,
      "text-font": [`${FONT}-${NUMBER_WEIGHT}`],
      "text-size": 19 * SIZE,
      "text-padding": 30,
      "icon-padding": 30,
    },
    paint: { "text-color": color },
  };
}

function shieldLayers() {
  const ref = ["get", "ref"];
  const isNetwork = (network) => ["==", ["get", "network"], network];

  return [
    shieldLayer({
      id: "shield-county",
      filter: ["==", ["slice", ["to-string", ref], 0, 3], "CR "],
      text: ["slice", ref, 3],
      icon: "sh-cr",
      color: "#ffd84a",
      spacing: 620,
    }),
    shieldLayer({
      id: "shield-us",
      filter: isNetwork("us-highway"),
      text: ref,
      icon: "sh-us",
      color: "#111111",
      spacing: 430,
    }),
    shieldLayer({
      id: "shield-i",
      filter: isNetwork("us-interstate"),
      text: ref,
      icon: "sh-i",
      color: "#ffffff",
      spacing: 620,
    }),
  ];
}

// ---- The whole style ------------------------------------------------------

function makeStyle(time) {
  const colors = PALETTES[time];

  return {
    version: 8,
    sources: {
      [SOURCE]: { type: "vector", url: TILES, attribution: CREDIT },
      towns: { type: "geojson", data: EMPTY },
      route: { type: "geojson", data: EMPTY },
    },
    light: { anchor: "viewport", color: "#ffffff", intensity: 0.12 },
    sky: {
      "sky-color": colors.land,
      "horizon-color": colors.land,
      "fog-color": colors.land,
      "fog-ground-blend": 0.7,
      "horizon-fog-blend": 0.5,
      "sky-horizon-blend": 0.5,
    },
    layers: [
      {
        id: "land",
        type: "background",
        paint: { "background-color": colors.land },
      },
      ...farLayers(colors),
      ...groundLayers(colors),
      ...ROADS.map((road) => roadLayer(road, colors, true)),
      ...ROADS.map((road) => roadLayer(road, colors, false)),
      ...routeLayers(colors),
      buildingLayer(colors),
      waterNameLayer(colors),
      ...townLayers(colors),
      ...PLACES.map((place) => placeLayer(place, colors, time)),
      ...roadNameLayers(colors),
      ...shieldLayers(),
    ],
    name: `Repaved ${time}`,
    glyphs: "asset://fonts/{fontstack}/{range}.pbf",
    "font-faces": {
      [`${FONT}-${NAME_WEIGHT}`]: "asset://map/fonts/DINish-Medium.ttf",
      [`${FONT}-${NUMBER_WEIGHT}`]: "asset://map/fonts/DINish-Bold.ttf",
    },
  };
}

// ---- Writing --------------------------------------------------------------

function isStale(file, text) {
  try {
    return readFileSync(file, "utf8") !== text;
  } catch {
    return true;
  }
}

function main() {
  const checkOnly = process.argv.includes("--check");
  let stale = 0;

  for (const time of Object.keys(PALETTES)) {
    const file = new URL(`${time}.json`, OUT);
    const text = `${JSON.stringify(makeStyle(time), null, 2)}\n`;

    if (!isStale(file, text)) {
      continue;
    }

    stale += 1;

    if (checkOnly) {
      console.error(`${time}.json is not what this tool makes.`);
      continue;
    }

    writeFileSync(file, text);
    console.log(`Wrote ${time}.json`);
  }

  if (checkOnly && stale > 0) {
    console.error("Run: node app/map/make.style.mjs");
    process.exit(1);
  }
}

main();
