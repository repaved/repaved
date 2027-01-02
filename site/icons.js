// Draws the Repaved icon from a file in signs/, and writes the copies
// that the README and the docs show on GitHub.
//
// The shapes and colors live only in signs/. Nothing here holds a
// color, so a new country needs no change to this file. Run
// `npm run icons` after changing a sign; icons.test.js fails if a
// written copy is out of date.

import { mkdirSync, readdirSync, readFileSync, writeFileSync } from "node:fs";
import { fileURLToPath } from "node:url";

// ---- Constants --------------------------------------------------------

const SIGNS_DIR = new URL("../signs/", import.meta.url);

const ICONS_DIR = new URL("../docs/brand/icons/", import.meta.url);

const SIZE = 512;

const TILE_RADIUS = 154;

const ROUND = 'stroke-linecap="round" stroke-linejoin="round"';

// ---- Reading ----------------------------------------------------------

export function readSigns() {
  return readdirSync(SIGNS_DIR)
    .filter((file) => file.endsWith(".json"))
    .map((file) => {
      return JSON.parse(readFileSync(new URL(file, SIGNS_DIR), "utf8"));
    });
}

// ---- Drawing ----------------------------------------------------------

export function iconSvg(sign) {
  const { art, colors } = sign;
  const clip = `tile-${sign.id}`;
  const tile = `width="${SIZE}" height="${SIZE}" rx="${TILE_RADIUS}"`;

  return [
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${SIZE} ${SIZE}"`,
    `  role="img" aria-label="Repaved, ${sign.name}">`,
    `<clipPath id="${clip}"><rect ${tile}/></clipPath>`,
    `<g clip-path="url(#${clip})">`,
    `<rect ${tile} fill="${colors.tile}"/>`,
    `<path d="${art.shadow}" fill="${colors["tile-shade"]}"/>`,
    `<path d="${art.plate}" fill="${colors.plate}"/>`,
    `<path d="${art.edge}" fill="none" stroke="${colors["plate-ink"]}"`,
    `  stroke-width="13" stroke-linejoin="round"/>`,
    `<path d="${art.road}" fill="none" stroke="${colors["plate-ink"]}"`,
    `  stroke-width="${art.roadWidth}" ${ROUND}/>`,
    `<path d="${art.paint}" fill="none" stroke="${colors.plate}"`,
    `  stroke-width="${art.paintWidth}" ${ROUND}/>`,
    `</g>`,
    `</svg>`,
    ``,
  ].join("\n");
}

// ---- Writing ----------------------------------------------------------

function writeIcons() {
  mkdirSync(ICONS_DIR, { recursive: true });

  for (const sign of readSigns()) {
    writeFileSync(new URL(`${sign.id}.svg`, ICONS_DIR), iconSvg(sign));
  }
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  writeIcons();
}
