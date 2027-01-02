// Makes the map's two style files, day.json and night.json, in
// app/src/main/assets/map/. The two differ only in color, so they are
// made from one description here instead of kept in step by hand.
//
//     node app/map/make.style.mjs           writes both files
//     node app/map/make.style.mjs --check   fails if a file is stale
//
// It needs Node 22 or later and nothing else. Change the look here,
// run it, and commit this file with both style files. Run it again
// after app/map/make.glyphs.sh, because the style gives the device's
// fonts every letter that our letter files lack.

import { readdirSync, readFileSync, writeFileSync } from "node:fs";

// ---- Constants --------------------------------------------------------

const OUT = new URL("../src/main/assets/map/", import.meta.url);

const TILES = "https://tiles.openfreemap.org/planet";

const CREDIT = "© OpenStreetMap contributors, OpenMapTiles, OpenFreeMap";

const SOURCE = "openmaptiles";

// The letter files, which app/map/make.glyphs.sh makes. The engine
// puts a name from "text-font" and a range of 256 letters in here.
const GLYPHS = "asset://map/glyphs/{fontstack}/{range}.pbf";

const GLYPH_FOLDER = new URL("glyphs/", OUT);

// The label font, and its two weights. Each pair is the name of a
// folder of letter files.
const FONT = "dinish";

const NAME_WEIGHT = "500";

const NUMBER_WEIGHT = "700";

// Where Android keeps its own fonts.
const DEVICE_FONTS = "file:///system/fonts/";

// Scripts that are drawn with the device's fonts, which costs the app
// no room. Each has the letters it covers, as first and last numbers,
// and every file name its font has gone by, oldest first. The app
// takes out the files a device lacks, and the engine uses the first
// one left. The names are for names on the map. The numbers are for
// road numbers, which need only the first row. The label font is a
// Medium, so a script's Medium comes first where Android 10 has one.
// Most scripts there have only Regular and Bold.
//
// Chinese, Japanese and Korean are not here. The engine draws those
// from the device by itself. Arabic and Hebrew are not here either.
// They run right to left, which the engine only gets right from our
// own letter files. Scripts that run right to left and have no letter
// files, such as Thaana, are left out and do not draw.
const DEVICE_SCRIPTS = [
  {
    // Latin, Greek and Cyrillic letters that the label font lacks,
    // such as most of Vietnamese and nearly all of Greek. Roboto on
    // Android 10 has every letter in these ranges. The gaps keep out
    // Coptic, which it lacks, and the marks that order right-to-left
    // text, which must stay with the letters around them.
    letters: [
      [0x00a0, 0x03e1],
      [0x03f0, 0x052f],
      [0x1e00, 0x1fff],
      [0x2010, 0x2027],
      [0x2030, 0x205e],
    ],
    names: ["Roboto-Medium.ttf", "Roboto-Regular.ttf"],
    numbers: ["Roboto-Bold.ttf", "Roboto-Regular.ttf"],
  },
  {
    // Armenian
    letters: [[0x0530, 0x058f]],
    names: ["NotoSansArmenian-Medium.otf",
      "NotoSansArmenian-Regular.otf", "NotoSansArmenian-VF.ttf"],
  },
  {
    // Devanagari, for Hindi, Marathi and Nepali
    letters: [
      [0x0900, 0x097f],
      [0xa8e0, 0xa8ff],
    ],
    names: [
      "NotoSansDevanagari-Medium.otf",
      "NotoSansDevanagari-Regular.otf",
      "NotoSansDevanagari-VF.ttf",
    ],
  },
  {
    // Bengali
    letters: [[0x0980, 0x09ff]],
    names: ["NotoSansBengali-Medium.otf",
      "NotoSansBengali-Regular.otf", "NotoSansBengali-VF.ttf"],
  },
  {
    // Gurmukhi, for Punjabi
    letters: [[0x0a00, 0x0a7f]],
    names: ["NotoSansGurmukhi-Regular.ttf", "NotoSansGurmukhi-VF.ttf"],
  },
  {
    // Gujarati
    letters: [[0x0a80, 0x0aff]],
    names: ["NotoSansGujarati-Regular.ttf"],
  },
  {
    // Odia
    letters: [[0x0b00, 0x0b7f]],
    names: ["NotoSansOriya-Regular.ttf"],
  },
  {
    // Tamil
    letters: [[0x0b80, 0x0bff]],
    names: ["NotoSansTamil-Medium.otf",
      "NotoSansTamil-Regular.otf", "NotoSansTamil-VF.ttf"],
  },
  {
    // Telugu
    letters: [[0x0c00, 0x0c7f]],
    names: ["NotoSansTelugu-Regular.ttf", "NotoSansTelugu-VF.ttf"],
  },
  {
    // Kannada
    letters: [[0x0c80, 0x0cff]],
    names: ["NotoSansKannada-Regular.ttf", "NotoSansKannada-VF.ttf"],
  },
  {
    // Malayalam
    letters: [[0x0d00, 0x0d7f]],
    names: ["NotoSansMalayalam-Medium.otf",
      "NotoSansMalayalam-Regular.otf", "NotoSansMalayalam-VF.ttf"],
  },
  {
    // Sinhala
    letters: [[0x0d80, 0x0dff]],
    names: ["NotoSansSinhala-Medium.otf",
      "NotoSansSinhala-Regular.otf", "NotoSansSinhala-VF.ttf"],
  },
  {
    // Thai
    letters: [[0x0e00, 0x0e7f]],
    names: ["NotoSansThai-Regular.ttf"],
  },
  {
    // Lao
    letters: [[0x0e80, 0x0eff]],
    names: ["NotoSansLao-Regular.ttf"],
  },
  {
    // Tibetan
    letters: [[0x0f00, 0x0fff]],
    names: ["NotoSansTibetan-Regular.ttf", "NotoSerifTibetan-VF.ttf"],
  },
  {
    // Burmese
    letters: [
      [0x1000, 0x109f],
      [0xa9e0, 0xa9ff],
      [0xaa60, 0xaa7f],
    ],
    names: [
      "NotoSansMyanmar-Regular-ZawDecode.ttf",
      "NotoSansMyanmar-Regular.otf",
    ],
  },
  {
    // Georgian
    letters: [
      [0x10a0, 0x10ff],
      [0x1c90, 0x1cbf],
      [0x2d00, 0x2d2f],
    ],
    names: ["NotoSansGeorgian-Medium.otf",
      "NotoSansGeorgian-Regular.otf", "NotoSansGeorgian-VF.ttf"],
  },
  {
    // Ethiopic, for Amharic and Tigrinya
    letters: [
      [0x1200, 0x139f],
      [0x2d80, 0x2ddf],
      [0xab00, 0xab2f],
    ],
    names: ["NotoSansEthiopic-Regular.ttf", "NotoSansEthiopic-VF.ttf"],
  },
  {
    // Cherokee
    letters: [
      [0x13a0, 0x13ff],
      [0xab70, 0xabbf],
    ],
    names: ["NotoSansCherokee-Regular.ttf"],
  },
  {
    // The syllabics of Inuktitut and Cree
    letters: [
      [0x1400, 0x167f],
      [0x18b0, 0x18ff],
    ],
    names: ["NotoSansCanadianAboriginal-Regular.ttf"],
  },
  {
    // Khmer
    letters: [
      [0x1780, 0x17ff],
      [0x19e0, 0x19ff],
    ],
    names: ["NotoSansKhmer-VF.ttf", "NotoSansKhmer-Regular.ttf"],
  },
  {
    // Tifinagh, for the Amazigh languages
    letters: [[0x2d30, 0x2d7f]],
    names: ["NotoSansTifinagh-Regular.ttf", "NotoSansTifinagh-Regular.otf"],
  },
];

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

// Rough shapes of the countries that the style treats in their own
// way, from app/map/regions.json. Land borders are good to about
// 2 kilometers (1 mile) where a neighbor writes road numbers the
// same way, and to about 5 kilometers (3 miles) elsewhere. Coasts are
// a few points out at sea. A country's "core" is a list of plain
// boxes, each west, south, east, north, that lie wholly inside it.
const REGIONS = JSON.parse(
  readFileSync(new URL("regions.json", import.meta.url), "utf8"),
);

// Street words and their short forms, by language. A word is only
// shortened as the last word of a name, or the last before a compass
// point. A language with no list here is left as it is written.
//
// English is shortened only where it is the language of the streets,
// because French and Spanish names end in some of the same words.
// The list is the countries with a shape so far. It leaves out
// others where English is on the street signs, such as Canada, whose
// shape would have to leave out Quebec.
const ENGLISH_REGIONS = ["us", "uk", "ie", "au", "nz"];

const ENGLISH_WORDS = [
  ["Avenue", "Ave"],
  ["Boulevard", "Blvd"],
  ["Circle", "Cir"],
  ["Court", "Ct"],
  ["Crescent", "Cres"],
  ["Drive", "Dr"],
  ["Expressway", "Expy"],
  ["Freeway", "Fwy"],
  ["Highway", "Hwy"],
  ["Lane", "Ln"],
  ["Parkway", "Pkwy"],
  ["Place", "Pl"],
  ["Road", "Rd"],
  ["Square", "Sq"],
  ["Street", "St"],
  ["Trail", "Trl"],
];

// A compass point after a street word, as in "1st Avenue South". The
// longer ones come first, so that "Northeast" is not read as "east".
const ENGLISH_POINTS = [
  ["Northeast", "NE"],
  ["Northwest", "NW"],
  ["Southeast", "SE"],
  ["Southwest", "SW"],
  ["North", "N"],
  ["South", "S"],
  ["East", "E"],
  ["West", "W"],
];

// German is shortened anywhere, because no other language ends a
// name in these words. They may be a word of their own or the end of
// a longer one, as in "Friedrichstraße".
const GERMAN_ENDINGS = [
  ["straße", "str."],
  ["Straße", "Str."],
  ["strasse", "str."],
  ["Strasse", "Str."],
];

// Road numbers outside the United States. A sign goes only on a road
// that is signed with its number on the road itself. The tiles also
// number footpaths, steps, platforms, rail lines, roads still being
// built and small local streets, and none of those get a sign. The
// list names the roads that do, because the tiles' list of everything
// else keeps growing.
const SIGNED_ROADS = ["motorway", "trunk", "primary", "secondary", "tertiary"];

// A number longer than this gets no sign. The widest plate is made
// for this many letters.
const LONGEST_NUMBER = 8;

// The longest number that fits a sign with a shape of its own.
const LONGEST_IN_SHAPE = 3;

// The narrowest plate is made for this many letters.
const SHORTEST_PLATE = 2;

// The first letter past Latin, Greek and Cyrillic. The plates are
// sized for those three. A number with a letter from here on, such as
// a Japanese one, would run off its plate, so it gets no sign.
const FIRST_WIDE_LETTER = "\u0530";

// How often a street name repeats along its road, in pixels.
const NAME_SPACING = 700;

// The zoom from which the names of main roads are drawn.
const MAIN_NAMES_FROM = 12;

// The biggest roads, where a driver follows a number: "take the
// A501". Outside the United States, such a road with a number and a
// name shows the two in turn. See SIGN_SPACINGS.
const MAIN_ROADS = ["motorway", "trunk", "primary"];

// The two ways a sign is spaced outside the United States. The lab's
// American signs keep their own spacing.
//
// The engine cuts a road into stretches: one name, inside one map
// tile, often only a block or two long. A name or a sign repeats at
// its layer's distance along a stretch. Where the first one falls
// depends on the length of the label, so a name and a sign do not
// line up. The engine places the style's top layer first, and
// whatever is placed keeps its room.
//
// "rest": every road but a named one of the biggest. A road with no
// name has only its signs. On a smaller road with a name, all the
// names go first and a sign goes where room is left.
//
// "turns": one of the biggest roads, with a name. If all its names
// went first, they would leave a sign no room: the gap between two
// names is too short for a sign to be sure to fall in it. So the
// name is placed first at twice the distance, which leaves a gap
// longer than the distance between two signs. The signs go next, and
// one always falls in the gap. Then the name goes once more at the
// single distance, and fills each place a sign left. The road reads
// name, sign, name, sign. This holds for a name of up to about 30
// letters, on a stretch long enough for two labels.
const SIGN_SPACINGS = [
  { id: "shield-world", road: "rest", spacing: 900 },
  { id: "shield-world-taking-turns", road: "turns", spacing: NAME_SPACING },
];

// The room kept clear around a sign, which is the lab's.
const SIGN_MARGIN = 30;

const SIGN_WHITE = "#ffffff";

const SIGN_BLACK = "#111111";

const SIGN_YELLOW = "#ffd200";

const DIGITS = ["0", "1", "2", "3", "4", "5", "6", "7", "8", "9"];

const EMPTY = { type: "FeatureCollection", features: [] };

// ---- Fonts ----------------------------------------------------------------

// Reads one number from a letter file. These files are protocol
// buffers, where a number runs on for as long as the top bit is set.
function readNumber(bytes, at) {
  let value = 0;
  let scale = 1;
  let byte;

  do {
    byte = bytes[at.index];
    at.index += 1;
    value += (byte & 0x7f) * scale;
    scale *= 128;
  } while (byte & 0x80);

  return value;
}

// Walks the fields of one message in a letter file. A field is a
// number, or a run of bytes that holds a message of its own.
function eachField(bytes, visit) {
  const at = { index: 0 };

  while (at.index < bytes.length) {
    const key = readNumber(bytes, at);
    const field = Math.floor(key / 8);
    const isNumber = key % 8 === 0;

    if (isNumber) {
      visit(field, readNumber(bytes, at));
      continue;
    }

    const length = readNumber(bytes, at);

    visit(field, bytes.subarray(at.index, at.index + length));
    at.index += length;
  }
}

// The letters that one folder of letter files holds. A file holds a
// font in field 1. A font holds letters in field 3. A letter holds
// its number in field 1.
function lettersInFolder(weight) {
  const folder = new URL(`${FONT}-${weight}/`, GLYPH_FOLDER);
  const letters = new Set();

  for (const file of readdirSync(folder)) {
    const bytes = readFileSync(new URL(file, folder));

    eachField(bytes, (fileField, font) => {
      if (fileField !== 1) {
        return;
      }

      eachField(font, (fontField, letter) => {
        if (fontField !== 3) {
          return;
        }

        eachField(letter, (letterField, number) => {
          if (letterField === 1) {
            letters.add(number);
          }
        });
      });
    });
  }

  return letters;
}

function asRange(first, last) {
  const hex = (number) => number.toString(16).toUpperCase().padStart(4, "0");

  return `U+${hex(first)}-${hex(last)}`;
}

// A script's letters, less the ones that our letter files hold, in
// the form that "font-faces" reads. The engine asks the font file for
// every letter in a range, so a letter we ship must not be in one.
function rangesFor(script, shipped) {
  const ranges = [];

  for (const [first, last] of script.letters) {
    let start = null;

    for (let letter = first; letter <= last + 1; letter += 1) {
      const isFree = letter <= last && !shipped.has(letter);

      if (isFree && start === null) {
        start = letter;
      }

      if (!isFree && start !== null) {
        ranges.push(asRange(start, letter - 1));
        start = null;
      }
    }
  }

  return ranges;
}

// The list of device fonts for one weight.
function deviceFaces(weight, pick) {
  const shipped = lettersInFolder(weight);
  const faces = [];

  for (const script of DEVICE_SCRIPTS) {
    const ranges = rangesFor(script, shipped);

    for (const file of pick(script) ?? []) {
      faces.push({ url: `${DEVICE_FONTS}${file}`, "unicode-range": ranges });
    }
  }

  return faces;
}

function fontFaces() {
  const names = deviceFaces(NAME_WEIGHT, (script) => script.names);
  const numbers = deviceFaces(NUMBER_WEIGHT, (script) => script.numbers);

  return {
    [`${FONT}-${NAME_WEIGHT}`]: names,
    [`${FONT}-${NUMBER_WEIGHT}`]: numbers,
  };
}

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

// A box as a shape: west, south, east and north become four corners.
function boxShape([west, south, east, north]) {
  const corners = [
    [west, south],
    [east, south],
    [east, north],
    [west, north],
    [west, south],
  ];

  return [corners];
}

// Whether a road lies in one of these countries. The engine walks
// every point of a shape each time it asks, so it is asked about each
// country's plain boxes first. Most roads are in one, and a box has
// five points where a border has hundreds.
function isIn(...regions) {
  const boxes = [];
  const shapes = [];

  for (const region of regions) {
    const { core, shape } = REGIONS[region];
    const isOne = shape.type === "Polygon";

    boxes.push(...core.map(boxShape));
    shapes.push(...(isOne ? [shape.coordinates] : shape.coordinates));
  }

  const inShape = ["within", { type: "MultiPolygon", coordinates: shapes }];

  if (boxes.length === 0) {
    return inShape;
  }

  const inBox = ["within", { type: "MultiPolygon", coordinates: boxes }];

  return ["any", inBox, inShape];
}

// The length of a piece of text, as the map engine counts it. Some
// versions of the engine count bytes and some count letters, and "ß"
// is one letter but two bytes. Asking the engine keeps the sums right
// on both.
function lengthOf(text) {
  return ["length", text];
}

function endsWith(text, ending) {
  const start = ["max", 0, ["-", ["length", text], lengthOf(ending)]];

  return ["==", ["slice", text, start], ending];
}

function startsWith(text, start) {
  return ["==", ["slice", text, 0, lengthOf(start)], start];
}

function without(text, ending) {
  return ["slice", text, 0, ["-", ["length", text], lengthOf(ending)]];
}

// A name in English with its street word shortened, or nothing when
// the name does not end in one. "1st Avenue South" is "1st Ave S".
function englishShort() {
  const name = ["var", "n"];
  const street = ["var", "street"];
  const point = ["var", "point"];
  const streets = [];
  const points = [];
  const words = [];

  // First set a compass point aside, then look at what is left.
  for (const [long, short] of ENGLISH_POINTS) {
    streets.push(endsWith(name, ` ${long}`), without(name, ` ${long}`));
    points.push(endsWith(name, ` ${long}`), ` ${short}`);
  }

  for (const [long, short] of ENGLISH_WORDS) {
    words.push(endsWith(street, ` ${long}`));
    words.push(["concat", without(street, long), short, point]);
  }

  return [
    "let",
    "street",
    ["case", ...streets, name],
    "point",
    ["case", ...points, ""],
    ["case", ...words, ""],
  ];
}

// A name in German with its last word shortened, or nothing.
function germanShort() {
  const name = ["var", "n"];
  const cases = [];

  for (const [long, short] of GERMAN_ENDINGS) {
    cases.push(endsWith(name, long));
    cases.push(["concat", without(name, long), short]);
  }

  return ["case", ...cases, ""];
}

// A road's name, shortened by the rules of its language. The place
// is only looked up when the words say it is worth it, because that
// is the slow part.
function shortName() {
  const name = ["var", "n"];
  const english = ["var", "english"];
  const german = ["var", "german"];
  const isEnglish = ["!=", english, ""];
  const isGerman = ["!=", german, ""];

  return [
    "let",
    "n",
    ["to-string", ["get", "name"]],
    [
      "let",
      "english",
      englishShort(),
      "german",
      germanShort(),
      [
        "case",
        ["all", isEnglish, isIn(...ENGLISH_REGIONS)],
        english,
        isGerman,
        german,
        name,
      ],
    ],
  ];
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

// ---- Road numbers -------------------------------------------------------

// The road's number. Where a road carries several, it is the first.
function firstNumber() {
  const all = ["to-string", ["get", "ref"]];
  const first = ["slice", all, 0, ["index-of", ";", all]];

  return ["case", ["in", ";", all], first, all];
}

function startsWithDigit(text) {
  return ["match", ["slice", text, 0, 1], DIGITS, true, false];
}

function fits(text, longest) {
  return ["<=", ["length", text], longest];
}

// Whether every letter is one that the plates are sized for. Text
// sorts by its letters, so a letter is before another when it sorts
// lower. Past the end of the text there is nothing, which sorts
// lowest of all.
function isPlateText(text) {
  const letters = [];

  for (let at = 0; at < LONGEST_NUMBER; at += 1) {
    letters.push(["<", ["slice", text, at, at + 1], FIRST_WIDE_LETTER]);
  }

  return ["all", ...letters];
}

// The picture of a plate in one color, wide enough for the number.
function plate(color, text) {
  const length = ["max", SHORTEST_PLATE, ["length", text]];

  return ["concat", `sh-${color}-`, ["to-string", length]];
}

// County roads in the United States are written "CR 510".
function isCountyRoad() {
  const number = ["to-string", ["get", "ref"]];

  return ["all", startsWith(number, "CR "), isIn("us")];
}

// A road that wears one of the lab's three American signs.
function hasAmericanSign() {
  const lab = ["us-interstate", "us-highway"];
  const isOnNetwork = ["match", ["get", "network"], lab, true, false];

  return ["any", isOnNetwork, isCountyRoad()];
}

// Germany writes "A 100" for an Autobahn and "B 96" for a federal
// road. France and Luxembourg write their motorways the same way, so
// the place has to be checked as well.
function isGermanNumber() {
  const number = ["var", "r"];
  const isKind = ["any", startsWith(number, "A "), startsWith(number, "B ")];

  return ["all", isKind, isIn("de")];
}

// Australia's lettered routes: "M1", "A8", "B23", "C101".
function isAustralianNumber() {
  const number = ["var", "r"];
  const letter = ["slice", number, 0, 1];
  const isLettered = ["match", letter, ["M", "A", "B", "C"], true, false];
  const rest = ["slice", number, 1];

  return ["all", isLettered, startsWithDigit(rest), isIn("au")];
}

// Runs a rule with the road's number at hand, as "r", and with what
// its sign would say, as "t". A German sign drops the letter.
function withSign(rule) {
  const number = ["var", "r"];
  const text = ["case", isGermanNumber(), ["slice", number, 2], number];

  return ["let", "r", firstNumber(), ["let", "t", text, rule]];
}

// Whether a road outside the lab's American signs can be signed at
// all: it is a kind of road that carries its number, and the number
// is short and in letters that fit a plate. The quick checks come
// first.
function canBeSigned() {
  const text = ["var", "t"];

  return [
    "all",
    ["has", "ref"],
    isClass(...SIGNED_ROADS),
    ["!", hasAmericanSign()],
    withSign(["all", fits(text, LONGEST_NUMBER), isPlateText(text)]),
  ];
}

// Whether a road's name and sign take turns: one of the biggest
// roads, with a name and a number, outside the lab's American roads.
// Those keep their names and signs as the lab had them, and so does a
// state road there.
//
// This is in the filter of the name layers, so it asks nothing slow:
// it takes a "CR" number for American without looking at the place,
// and does not ask whether the number fits a plate. A miss costs
// nothing. Where no sign is drawn, the second round of names fills
// every place the first round left.
function takesTurns() {
  const number = ["to-string", ["get", "ref"]];
  const american = ["us-interstate", "us-highway", "us-state"];

  return [
    "all",
    ["has", "ref"],
    ["has", "name"],
    isClass(...MAIN_ROADS),
    ["match", ["get", "network"], american, false, true],
    ["!", startsWith(number, "CR ")],
  ];
}

// ---- Street names -------------------------------------------------------

function roadNameLayer({ id, filter, size, minzoom, spacing }, colors) {
  return {
    id,
    type: "symbol",
    source: SOURCE,
    "source-layer": "transportation_name",
    minzoom,
    filter,
    layout: {
      "symbol-placement": "line",
      "symbol-spacing": spacing,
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

// The names of the bigger roads. They sit at the top of the names,
// so they are placed first, as the lab had them. The second layer is
// the first round for a road whose name and sign take turns.
function mainRoadNames(colors) {
  const big = isClass("secondary", "primary", "trunk", "motorway");

  return [
    roadNameLayer(
      {
        id: "main-road-name",
        filter: ["all", big, ["!", takesTurns()]],
        size: 29,
        minzoom: MAIN_NAMES_FROM,
        spacing: NAME_SPACING,
      },
      colors,
    ),
    roadNameLayer(
      {
        id: "main-road-name-first",
        filter: takesTurns(),
        size: 29,
        minzoom: MAIN_NAMES_FROM,
        spacing: NAME_SPACING * 2,
      },
      colors,
    ),
  ];
}

// The second round of names for a road that takes turns. It is
// placed after that road's signs, and fills each place a sign left.
function mainRoadNamesAgain(colors) {
  return roadNameLayer(
    {
      id: "main-road-name-again",
      filter: takesTurns(),
      size: 29,
      minzoom: MAIN_NAMES_FROM,
      spacing: NAME_SPACING,
    },
    colors,
  );
}

function streetNames(colors) {
  return roadNameLayer(
    {
      id: "street-name",
      filter: isClass("minor", "tertiary"),
      size: 23,
      minzoom: 16.2,
      spacing: NAME_SPACING,
    },
    colors,
  );
}

// ---- Road signs ---------------------------------------------------------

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
      "text-padding": SIGN_MARGIN,
      "icon-padding": SIGN_MARGIN,
    },
    paint: { "text-color": color },
  };
}

// The United States. Its tiles say which roads are interstates and
// U.S. highways, so those two need no place check. These are the
// lab's signs, on exactly the roads the lab gave them, whatever the
// kind of road: many county roads are small ones. They are drawn
// above street names, as the lab had them, so they are placed first
// and may take a name's room.
function americanShields() {
  const ref = ["get", "ref"];
  const isNetwork = (network) => ["==", ["get", "network"], network];

  return [
    shieldLayer({
      id: "shield-county",
      filter: isCountyRoad(),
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

// Japan's three kinds of numbered road. Mappers there mark national
// routes as trunk roads and prefectural routes as primary or
// secondary roads. Expressways have a letter, as in "E20" and "C2",
// or are motorways.
function japaneseKinds() {
  const number = ["var", "r"];
  const kind = ["get", "class"];
  const fitsShape = fits(number, LONGEST_IN_SHAPE);
  const isPlain = ["all", startsWithDigit(number), ["!=", kind, "motorway"]];

  return {
    isPlain,
    isNational: ["all", isPlain, fitsShape, ["==", kind, "trunk"]],
    isLocal: ["all", isPlain, fitsShape, isClass("primary", "secondary")],
  };
}

// The picture for a road's sign, by country.
//
// Germany: a blue sign for the Autobahn and a yellow plate for
// federal roads. A number too long for the Autobahn's own shape goes
// on a blue plate.
// Australia: green for lettered routes. Routes with only a number
// wear several signs there, and the tiles do not say which, so those
// get the plain plate.
// The United Kingdom: blue for motorways, green for main roads and
// the plain plate for the rest.
// Japan: a blue triangle for national routes, a blue hexagon for
// prefectural routes, and green for expressways.
// Everywhere else: the plain plate.
function signPicture() {
  const number = ["var", "r"];
  const text = ["var", "t"];
  const kind = ["get", "class"];
  const isAutobahn = startsWith(number, "A ");
  const fitsShape = fits(text, LONGEST_IN_SHAPE);
  const japanese = japaneseKinds();

  const german = [
    "case",
    ["all", isAutobahn, fitsShape],
    "sh-de-a",
    isAutobahn,
    plate("blue", text),
    plate("yellow", text),
  ];
  const british = [
    "match",
    kind,
    "motorway",
    plate("blue", text),
    "trunk",
    plate("green", text),
    plate("plain", text),
  ];
  const inJapan = [
    "case",
    japanese.isNational,
    "sh-jp-n",
    japanese.isLocal,
    "sh-jp-p",
    japanese.isPlain,
    plate("plain", text),
    plate("green", text),
  ];

  return withSign([
    "case",
    isGermanNumber(),
    german,
    isAustralianNumber(),
    plate("green", text),
    isIn("uk"),
    british,
    isIn("jp"),
    inJapan,
    plate("plain", text),
  ]);
}

// The color of the number on a road's sign, by country.
function signColor() {
  const number = ["var", "r"];
  const kind = ["get", "class"];
  const isAutobahn = startsWith(number, "A ");
  const japanese = japaneseKinds();

  const british = [
    "match",
    kind,
    "motorway",
    SIGN_WHITE,
    "trunk",
    SIGN_YELLOW,
    SIGN_BLACK,
  ];
  const inJapan = [
    "case",
    japanese.isNational,
    SIGN_WHITE,
    japanese.isLocal,
    SIGN_WHITE,
    japanese.isPlain,
    SIGN_BLACK,
    SIGN_WHITE,
  ];

  return withSign([
    "case",
    isGermanNumber(),
    ["case", isAutobahn, SIGN_WHITE, SIGN_BLACK],
    isAustralianNumber(),
    SIGN_YELLOW,
    isIn("uk"),
    british,
    isIn("jp"),
    inJapan,
    SIGN_BLACK,
  ]);
}

// One layer of signs for everywhere but the United States. See
// SIGN_SPACINGS.
function worldShield({ id, road, spacing }) {
  const roads = {
    rest: ["!", takesTurns()],
    turns: takesTurns(),
  };

  return shieldLayer({
    id,
    filter: ["all", canBeSigned(), roads[road]],
    text: withSign(["var", "t"]),
    icon: signPicture(),
    color: signColor(),
    spacing,
  });
}

// Every name and sign along a road, from the one placed last to the
// one placed first. The engine places the style's top layer first.
//
// A main road's name comes before a small street's, in both of its
// rounds. So the signs that take turns with a main road's name are
// placed before the small streets' names too. Every other sign is
// placed last, and so never takes a name's room.
function roadLabels(colors) {
  const [rest, turns] = SIGN_SPACINGS;

  return [
    worldShield(rest),
    streetNames(colors),
    mainRoadNamesAgain(colors),
    worldShield(turns),
    ...mainRoadNames(colors),
    ...americanShields(),
  ];
}

// ---- The whole style ------------------------------------------------------

// The same for day and night, so it is worked out once.
const FONT_FACES = fontFaces();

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
      ...roadLabels(colors),
    ],
    name: `Repaved ${time}`,
    glyphs: GLYPHS,
    "font-faces": FONT_FACES,
  };
}

// ---- Writing --------------------------------------------------------------

// How wide a line of a style file may get before it is broken up.
const LINE_WIDTH = 80;

// A value on one line, with a space after each comma.
function onOneLine(value) {
  if (Array.isArray(value)) {
    return `[${value.map(onOneLine).join(", ")}]`;
  }

  if (value !== null && typeof value === "object") {
    const entries = Object.entries(value).map(
      ([key, inner]) => `${JSON.stringify(key)}: ${onOneLine(inner)}`,
    );

    return `{${entries.join(", ")}}`;
  }

  return JSON.stringify(value);
}

// A border: a list of points, each a list of plain numbers.
function isBorder(value) {
  const isPoint = (point) =>
    Array.isArray(point) && point.every((part) => typeof part === "number");

  return Array.isArray(value) && value.length > 0 && value.every(isPoint);
}

// A value as text. Whatever fits on a line stays on one, and so does
// a border, however long. Otherwise each of a border's hundreds of
// points would take four lines, and each small rule a dozen.
function asLines(value, indent) {
  const flat = onOneLine(value);
  const isPlain = value === null || typeof value !== "object";

  if (isPlain || isBorder(value)) {
    return flat;
  }

  if (indent.length + flat.length < LINE_WIDTH) {
    return flat;
  }

  const inner = `${indent}  `;

  if (Array.isArray(value)) {
    const items = value.map((item) => `${inner}${asLines(item, inner)}`);

    return `[\n${items.join(",\n")}\n${indent}]`;
  }

  const entries = Object.entries(value).map(
    ([key, item]) => `${inner}${JSON.stringify(key)}: ${asLines(item, inner)}`,
  );

  return `{\n${entries.join(",\n")}\n${indent}}`;
}

function asText(style) {
  return `${asLines(style, "")}\n`;
}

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
    const text = asText(makeStyle(time));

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
