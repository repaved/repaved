// Makes app/map/regions.json: rough shapes of the countries whose
// road numbers and street words the map's style treats in their own
// way, and plain boxes that lie wholly inside each.
//
//     node app/map/make.regions.mjs path/to/countries.geojson
//
// The one input is Natural Earth's 1:10m countries as GeoJSON, which
// is in the public domain. It is 13 MB, so it is not in the repo.
// Take it from release v5.1.2, so that the shapes can be made again
// the same way:
//
//     https://github.com/nvkelso/natural-earth-vector
//     tag v5.1.2, geojson/ne_10m_admin_0_countries.geojson
//     sha256 239eec57ac17f100a11e2536cffc56752c318b50ae765b0918ff7aab4ce8f255
//
// It needs Node 22 or later and nothing else. After it, run the style
// tool, and then the unit tests: MapRegionsTest holds the towns that
// must land on the right side of each border.
//
// How a shape is made. Natural Earth draws two countries along one
// shared line, so every point that two countries share is land
// border. That line is thinned, then nudged a little, out or in.
// Coasts are not copied. A few points placed by hand, out at sea,
// stand in for them, since no road is there to get wrong.

import { readFileSync, writeFileSync } from "node:fs";

// ---- Constants --------------------------------------------------------

const OUT = new URL("regions.json", import.meta.url);

// How far a thinned border may stray from the real one, in degrees.
// One hundredth of a degree is about 1 kilometer.
const LOOSE = 0.04;

const TIGHT = 0.012;

// How far a border is nudged once it is thinned, in degrees. Out
// takes in the towns that sit on the line, and costs little where
// the neighbor's roads could not be mistaken for ours. In is for
// the two borders where they could. France and Luxembourg write
// "A 13" the way Germany writes "A 100". And a road in Ireland within
// reach of the border would get the United Kingdom's signs.
const OUT_A_LITTLE = 0.04;

const IN_A_LITTLE = -0.02;

// Where Germany meets France and Luxembourg: south of this latitude
// and west of this longitude.
const FRENCH_SIDE = { south: 50.2, west: 8.4 };

// How finely a box is checked against its shape, and how far it
// shrinks at each try, in degrees.
const BOX_STEPS = 60;

const BOX_SHRINK = 0.1;

const BOX_MARGIN = 0.05;

// Points at sea, as longitude and latitude, in the order that closes
// each shape. They run down the middle of each strait, so a neighbor's
// islands stay out.
const NORTH_SEA = [
  [7.0, 53.34],
  [6.9, 53.5],
  [6.6, 53.62],
  [6.6, 53.8],
  [7.6, 54.35],
  [8.0, 55.1],
  [8.25, 55.08],
  [8.5, 55.065],
];

const BALTIC = [
  [9.47, 54.835],
  [9.62, 54.875],
  [9.8, 54.815],
  [10.0, 54.78],
  [10.3, 54.75],
  [11.0, 54.6],
  [11.5, 54.58],
  [12.0, 54.5],
  [12.8, 54.6],
  [13.5, 54.75],
  [14.0, 54.4],
  [14.3, 54.1],
  [14.22, 53.93],
  [14.215, 53.85],
];

const AROUND_BRITAIN = [
  [-7.15, 55.09],
  [-7.05, 55.15],
  [-6.972, 55.196],
  [-6.9, 55.27],
  [-6.75, 55.45],
  [-8.5, 57.0],
  [-9.0, 58.0],
  [-7.5, 59.5],
  [-2.0, 61.1],
  [0.0, 61.0],
  [2.2, 53.0],
  [2.0, 52.5],
  [1.62, 51.2],
  [1.25, 50.8],
  [-0.5, 50.2],
  [-2.0, 49.95],
  [-5.0, 49.6],
  [-6.8, 49.7],
  [-7.0, 50.5],
  [-5.85, 52.0],
  [-5.35, 53.4],
  [-5.5, 54.0],
  [-5.9, 53.98],
  [-6.08, 54.01],
  [-6.17, 54.055],
];

const ATLANTIC_AND_GULF = [
  [-67.15, 45.15],
  [-67.05, 45.0],
  [-66.96, 44.92],
  [-66.965, 44.86],
  [-66.93, 44.8],
  [-67.05, 44.45],
  [-66.5, 43.0],
  [-66.0, 40.5],
  [-73.0, 33.0],
  [-79.75, 27.0],
  [-79.75, 24.2],
  [-81.0, 24.0],
  [-83.5, 24.0],
];

const PACIFIC = [
  [-117.5, 32.53],
  [-118.0, 32.5],
  [-122.0, 32.5],
  [-126.0, 40.0],
  [-125.5, 48.3],
  [-124.7, 48.5],
  [-124.0, 48.3],
  [-123.55, 48.22],
  [-123.2, 48.28],
  [-123.25, 48.55],
  [-123.27, 48.69],
  [-123.01, 48.83],
  [-123.32, 49.0],
];

const AROUND_ALASKA = [
  [-130.2, 55.3],
  [-130.6, 54.72],
  [-131.5, 54.5],
  [-134.5, 54.5],
  [-140.0, 54.5],
  [-170.0, 50.0],
  [-180.0, 50.0],
  [-180.0, 60.5],
  [-173.0, 63.9],
  [-169.0, 65.75],
  [-168.97, 68.0],
  [-165.0, 72.0],
  [-141.006, 72.0],
];

const HAWAII = [
  [-160.6, 18.7],
  [-154.5, 18.7],
  [-154.5, 22.5],
  [-160.6, 22.5],
];

// The island of Ireland, for street words only. English is a street
// language on both sides of its one border, so the whole island is
// one shape, and Northern Ireland is in this one and in the United
// Kingdom's.
const IRELAND = [
  [-11.0, 51.2],
  [-5.9, 51.2],
  [-5.85, 52.0],
  [-5.35, 53.4],
  [-5.2, 54.3],
  [-5.33, 54.85],
  [-5.9, 55.27],
  [-6.3, 55.45],
  [-7.0, 55.6],
  [-9.0, 55.6],
  [-11.0, 54.5],
];

// New Zealand, for street words only: the main islands, and the
// Chatham Islands, which lie past the line where east turns to west.
const NEW_ZEALAND = [
  [165.5, -48.0],
  [179.5, -48.0],
  [179.5, -33.5],
  [165.5, -33.5],
];

const CHATHAM_ISLANDS = [
  [-177.5, -44.7],
  [-175.5, -44.7],
  [-175.5, -43.4],
  [-177.5, -43.4],
];

// Australia and Japan have no land border, so each is sea points
// alone.
const AUSTRALIA = [
  [112.0, -44.5],
  [155.5, -44.5],
  [155.5, -12.0],
  [144.5, -12.0],
  [144.5, -9.5],
  [141.0, -9.5],
  [141.0, -10.9],
  [124.5, -10.9],
  [124.5, -11.5],
  [112.0, -11.5],
];

const JAPAN = [
  [122.5, 23.5],
  [146.0, 23.5],
  [146.0, 43.0],
  [145.84, 43.3],
  [145.84, 43.42],
  [145.55, 43.5],
  [145.38, 43.62],
  [145.42, 44.0],
  [145.6, 44.45],
  [145.6, 45.75],
  [143.0, 45.75],
  [140.5, 45.75],
  [139.0, 45.5],
  [137.5, 40.0],
  [132.5, 36.8],
  [130.5, 35.6],
  [129.6, 35.1],
  [129.25, 34.9],
  [128.95, 34.4],
  [127.9, 33.2],
  [127.5, 31.0],
  [124.0, 27.0],
  [122.5, 26.0],
];

// Boxes to try inside each country, as west, south, east, north.
// Each is shrunk until it fits its shape, so these only need to be
// near. A country with a small shape needs none.
const BOXES = {
  us: [
    [-122.1, 33.0, -84.0, 41.5],
    [-123.2, 36.5, -122.1, 41.5],
    [-124.8, 41.5, -96.0, 48.2],
    [-84.0, 33.0, -75.5, 41.2],
    [-91.0, 25.2, -80.0, 33.0],
    [-75.5, 39.0, -70.0, 44.5],
    [-99.0, 28.0, -91.0, 33.0],
    [-96.0, 41.5, -87.0, 46.5],
    [-87.0, 41.5, -83.5, 45.5],
  ],
  uk: [
    [-5.2, 51.4, 1.45, 58.6],
    [-5.2, 50.6, 0.5, 51.4],
  ],
  de: [
    [8.5, 48.0, 12.0, 53.8],
    [12.0, 51.2, 14.0, 53.8],
  ],
  ie: [],
  au: [],
  nz: [],
  jp: [],
};

// ---- Reading Natural Earth ----------------------------------------------

const COUNTRIES = JSON.parse(readFileSync(process.argv[2], "utf8")).features;

// A country's outlines, the longest first. The mainland is number 0.
function outlines(code) {
  const country = COUNTRIES.find((one) => one.properties.ADM0_A3 === code);
  const { type, coordinates } = country.geometry;
  const lands = type === "Polygon" ? [coordinates] : coordinates;

  return lands.map((land) => land[0]).sort((a, b) => b.length - a.length);
}

function pointKey([longitude, latitude]) {
  return `${longitude.toFixed(5)},${latitude.toFixed(5)}`;
}

// The longest run of an outline that is shared with a neighbor: the
// land border, in the order the outline is drawn.
function landBorder(code, neighbors, whichOutline = 0) {
  const outline = outlines(code)[whichOutline].slice(0, -1);
  const shared = new Set();

  for (const neighbor of neighbors) {
    for (const other of outlines(neighbor)) {
      other.forEach((point) => shared.add(pointKey(point)));
    }
  }

  const isBorder = outline.map((point) => shared.has(pointKey(point)));
  const start = isBorder.indexOf(false);
  const runs = [];
  let run = null;

  for (let step = 0; step < outline.length; step += 1) {
    const at = (start + step) % outline.length;

    if (!isBorder[at]) {
      run = null;
      continue;
    }

    if (run === null) {
      run = [];
      runs.push(run);
    }

    run.push(outline[at]);
  }

  return runs.sort((a, b) => b.length - a.length)[0];
}

// ---- Thinning a border --------------------------------------------------

function distanceToLine([x, y], [x1, y1], [x2, y2]) {
  const across = x2 - x1;
  const up = y2 - y1;
  const length = Math.hypot(across, up);

  if (length === 0) {
    return Math.hypot(x - x1, y - y1);
  }

  return Math.abs(up * (x - x1) - across * (y - y1)) / length;
}

// Drops every point that lies within the slack of a straight line
// between the points kept. This is the Douglas-Peucker method, with
// a list of spans still to do in place of a function that calls
// itself, because a border has thousands of points.
function thin(points, slack) {
  const keep = new Array(points.length).fill(false);
  const spans = [[0, points.length - 1]];

  keep[0] = true;
  keep[points.length - 1] = true;

  while (spans.length > 0) {
    const [first, last] = spans.pop();
    let farthest = 0;
    let at = -1;

    for (let index = first + 1; index < last; index += 1) {
      const far = distanceToLine(points[index], points[first], points[last]);

      if (far > farthest) {
        farthest = far;
        at = index;
      }
    }

    if (farthest > slack) {
      keep[at] = true;
      spans.push([first, at], [at, last]);
    }
  }

  return points.filter((_, index) => keep[index]);
}

// Thins a border in stretches, each with the slack that its points
// ask for.
function thinByStretch(points, slackAt) {
  const thinned = [];
  let stretch = [points[0]];
  let slack = slackAt(points[0]);

  for (const point of points.slice(1)) {
    stretch.push(point);

    if (slackAt(point) === slack) {
      continue;
    }

    thinned.push(...thin(stretch, slack).slice(0, -1));
    stretch = [point];
    slack = slackAt(point);
  }

  thinned.push(...thin(stretch, slack));

  return thinned;
}

// ---- Nudging a border ---------------------------------------------------

function isInOutline([x, y], outline) {
  let inside = false;

  for (let at = 0; at < outline.length - 1; at += 1) {
    const [x1, y1] = outline[at];
    const [x2, y2] = outline[at + 1];

    if (y1 > y === y2 > y) {
      continue;
    }

    if (x < ((x2 - x1) * (y - y1)) / (y2 - y1) + x1) {
      inside = !inside;
    }
  }

  return inside;
}

function isInCountry(point, code) {
  return outlines(code).some((outline) => isInOutline(point, outline));
}

// Moves each point of a border straight out of its country, or in
// when the distance is below zero. A point stays put when neither
// side of it is clearly in or out, as in a river's mouth.
function nudge(points, code, distanceAt) {
  return points.map((point, at) => {
    const distance = distanceAt(point);

    if (distance === 0) {
      return point;
    }

    // A degree of longitude is shorter than one of latitude, by the
    // cosine of the latitude.
    const squeeze = Math.cos((point[1] * Math.PI) / 180);
    const before = points[Math.max(at - 1, 0)];
    const after = points[Math.min(at + 1, points.length - 1)];
    const along = [(after[0] - before[0]) * squeeze, after[1] - before[1]];
    const length = Math.hypot(along[0], along[1]);
    const side = [-along[1] / length, along[0] / length];
    const step = Math.abs(distance);
    const moved = (sign) => [
      point[0] + (sign * side[0] * step) / squeeze,
      point[1] + sign * side[1] * step,
    ];
    const wantsIn = distance < 0;

    for (const sign of [1, -1]) {
      if (isInCountry(moved(sign), code) === wantsIn) {
        return moved(sign);
      }
    }

    return point;
  });
}

// ---- Putting a shape together -------------------------------------------

function closed(...parts) {
  const points = [];

  for (const [longitude, latitude] of parts.flat()) {
    const point = [
      Math.round(longitude * 1000) / 1000,
      Math.round(latitude * 1000) / 1000,
    ];
    const last = points.at(-1);

    if (!last || last[0] !== point[0] || last[1] !== point[1]) {
      points.push(point);
    }
  }

  points.push(points[0]);

  return points;
}

function germany() {
  const neighbors = ["FRA", "LUX", "BEL", "NLD", "POL", "CZE", "AUT", "CHE"];
  const isFrenchSide = ([longitude, latitude]) =>
    latitude < FRENCH_SIDE.south && longitude < FRENCH_SIDE.west;
  const slack = (point) => (isFrenchSide(point) ? TIGHT : LOOSE);
  const push = (point) => (isFrenchSide(point) ? IN_A_LITTLE : OUT_A_LITTLE);

  const south = landBorder("DEU", [...neighbors, "DNK"]);
  const north = landBorder("DEU", ["DNK"]);

  const shape = closed(
    nudge(thinByStretch(south, slack), "DEU", push),
    NORTH_SEA,
    thin(north, TIGHT),
    BALTIC,
  );

  return { type: "Polygon", coordinates: [shape] };
}

function unitedKingdom() {
  const border = landBorder("GBR", ["IRL"], 1);
  const shape = closed(
    nudge(thin(border, TIGHT), "GBR", () => IN_A_LITTLE),
    AROUND_BRITAIN,
  );

  return { type: "Polygon", coordinates: [shape] };
}

function unitedStates() {
  const out = () => OUT_A_LITTLE;
  const north = nudge(thin(landBorder("USA", ["CAN"]), LOOSE), "USA", out);
  const south = nudge(thin(landBorder("USA", ["MEX"]), LOOSE), "USA", out);
  const alaska = nudge(
    thin(landBorder("USA", ["CAN"], 1), LOOSE * 2),
    "USA",
    out,
  );

  return {
    type: "MultiPolygon",
    coordinates: [
      [closed(north, ATLANTIC_AND_GULF, south, PACIFIC)],
      [closed(alaska, AROUND_ALASKA)],
      [closed(HAWAII)],
    ],
  };
}

// ---- Boxes --------------------------------------------------------------

function isInShape(point, shape) {
  const lands =
    shape.type === "Polygon" ? [shape.coordinates] : shape.coordinates;

  return lands.some((land) => isInOutline(point, land[0]));
}

// How many checked points along each side of a box are outside.
function sidesOutside([west, south, east, north], shape) {
  const outside = { west: 0, south: 0, east: 0, north: 0 };

  for (let step = 0; step <= BOX_STEPS; step += 1) {
    const share = step / BOX_STEPS;
    const across = west + (east - west) * share;
    const up = south + (north - south) * share;

    outside.west += isInShape([west, up], shape) ? 0 : 1;
    outside.east += isInShape([east, up], shape) ? 0 : 1;
    outside.south += isInShape([across, south], shape) ? 0 : 1;
    outside.north += isInShape([across, north], shape) ? 0 : 1;
  }

  return outside;
}

// Pulls in whichever side of a box sticks out the most, until none
// does, then once more all round for a margin.
function fitted(box, shape) {
  let [west, south, east, north] = box;

  for (;;) {
    const outside = sidesOutside([west, south, east, north], shape);
    const worst = Object.keys(outside).sort(
      (a, b) => outside[b] - outside[a],
    )[0];

    if (outside[worst] === 0) {
      break;
    }

    west += worst === "west" ? BOX_SHRINK : 0;
    south += worst === "south" ? BOX_SHRINK : 0;
    east -= worst === "east" ? BOX_SHRINK : 0;
    north -= worst === "north" ? BOX_SHRINK : 0;
  }

  const tidy = (number) => Math.round(number * 100) / 100;

  return [
    tidy(west + BOX_MARGIN),
    tidy(south + BOX_MARGIN),
    tidy(east - BOX_MARGIN),
    tidy(north - BOX_MARGIN),
  ];
}

// ---- Writing ------------------------------------------------------------

// One border to a line, so the file can be read in a diff.
function asText(regions) {
  const entries = Object.entries(regions).map(([code, region]) => {
    const compact = (value) => JSON.stringify(value);

    return [
      `  "${code}": {`,
      `    "core": ${compact(region.core)},`,
      `    "shape": {`,
      `      "type": "${region.shape.type}",`,
      `      "coordinates": ${compact(region.shape.coordinates)}`,
      `    }`,
      `  }`,
    ].join("\n");
  });

  return `{\n${entries.join(",\n")}\n}\n`;
}

function main() {
  const shapes = {
    us: unitedStates(),
    uk: unitedKingdom(),
    ie: { type: "Polygon", coordinates: [closed(IRELAND)] },
    de: germany(),
    au: { type: "Polygon", coordinates: [closed(AUSTRALIA)] },
    nz: {
      type: "MultiPolygon",
      coordinates: [[closed(NEW_ZEALAND)], [closed(CHATHAM_ISLANDS)]],
    },
    jp: { type: "Polygon", coordinates: [closed(JAPAN)] },
  };
  const regions = {};

  for (const [code, shape] of Object.entries(shapes)) {
    const core = BOXES[code].map((box) => fitted(box, shape));
    const points = JSON.stringify(shape).split("],[").length;

    regions[code] = { core, shape };
    console.log(`${code}: about ${points} points, ${core.length} boxes`);
  }

  writeFileSync(OUT, asText(regions));
  console.log("Wrote regions.json");
}

main();
