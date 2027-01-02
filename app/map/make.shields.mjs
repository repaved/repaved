// Draws the road-number signs that the map's style names, and puts
// them in app/src/main/assets/map/icons/.
//
//     node app/map/make.shields.mjs
//
// It needs Node 22 or later, and rsvg-convert from librsvg to turn
// each drawing into a picture. Run it again only when a sign here
// changes. Then commit the pictures.
//
// Every sign is drawn at twice its size, like the place icons, and
// the style halves it. The number is not in the picture. The style
// draws it on top, so a sign holds no words.
//
// The three signs for the United States came from the map lab, and
// are not drawn here: sh-us, sh-i and sh-cr.

import { execFileSync } from "node:child_process";

// ---- Constants --------------------------------------------------------

const OUT = new URL("../src/main/assets/map/icons/", import.meta.url);

// The box that every shaped sign is drawn in, to match the lab's.
const SHAPE_WIDTH = 104;

const SHAPE_HEIGHT = 88;

// The edge around a sign, which sets it off from the road under it.
const EDGE = 8;

// Plates: plain rectangles with round corners, in one width for each
// length of number from 2 to 8 letters. A shorter number uses the
// narrowest. The style leaves out a number that is longer.
const PLATE_HEIGHT = 72;

const PLATE_CORNER = 14;

const PLATE_LENGTHS = [2, 3, 4, 5, 6, 7, 8];

// Room for one letter, and for the two ends of a plate.
const LETTER_WIDTH = 22;

const PLATE_ENDS = 40;

// Each plate's face and edge. The style picks the number's color.
const PLATES = {
  // Everywhere that has no sign of its own here, and the white signs
  // of the United Kingdom's smaller roads.
  plain: { face: "#ffffff", edge: "#2a3242" },
  // Motorways in the United Kingdom.
  blue: { face: "#0079c1", edge: "#ffffff" },
  // Main roads in the United Kingdom, lettered routes in Australia
  // and expressways in Japan.
  green: { face: "#00703c", edge: "#ffffff" },
  // Federal roads in Germany.
  yellow: { face: "#ffd500", edge: "#111111" },
};

// Signs with a shape of their own. Each fits a number of up to three
// letters.
const SHAPES = {
  // Germany's Autobahn: a blue sign with a point at each side.
  "de-a": {
    face: "#0e518d",
    edge: "#ffffff",
    path: "M8 44L22 14H82L96 44L82 74H22Z",
  },
  // Japan's national routes: a blue triangle with round corners,
  // point down.
  "jp-n": {
    face: "#004c9a",
    edge: "#ffffff",
    path: "M18 12H86Q100 12 93 25L61 76Q52 88 43 76L11 25Q4 12 18 12Z",
  },
  // Japan's prefectural routes: a blue hexagon.
  "jp-p": {
    face: "#004c9a",
    edge: "#ffffff",
    path: "M8 44L30 8H74L96 44L74 80H30Z",
  },
};

// ---- Drawing ----------------------------------------------------------

function plateDrawing(plate, length) {
  const width = LETTER_WIDTH * length + PLATE_ENDS;
  const inset = EDGE / 2;

  return [
    `<svg xmlns="http://www.w3.org/2000/svg"`,
    ` width="${width}" height="${PLATE_HEIGHT}">`,
    `<rect x="${inset}" y="${inset}"`,
    ` width="${width - EDGE}" height="${PLATE_HEIGHT - EDGE}"`,
    ` rx="${PLATE_CORNER}" fill="${plate.face}"`,
    ` stroke="${plate.edge}" stroke-width="${EDGE}"/>`,
    `</svg>`,
  ].join("");
}

function shapeDrawing(shape) {
  return [
    `<svg xmlns="http://www.w3.org/2000/svg"`,
    ` width="${SHAPE_WIDTH}" height="${SHAPE_HEIGHT}">`,
    `<path d="${shape.path}" fill="${shape.face}"`,
    ` stroke="${shape.edge}" stroke-width="${EDGE}"`,
    ` stroke-linejoin="round"/>`,
    `</svg>`,
  ].join("");
}

function save(name, drawing) {
  const file = new URL(`${name}.png`, OUT).pathname;

  execFileSync("rsvg-convert", ["--output", file], { input: drawing });
  console.log(`Wrote ${name}.png`);
}

function main() {
  for (const [name, plate] of Object.entries(PLATES)) {
    for (const length of PLATE_LENGTHS) {
      save(`sh-${name}-${length}`, plateDrawing(plate, length));
    }
  }

  for (const [name, shape] of Object.entries(SHAPES)) {
    save(`sh-${name}`, shapeDrawing(shape));
  }
}

main();
