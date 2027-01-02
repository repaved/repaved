// A live sample of one part of the design system, for the design
// page. `of` names the part:
//
// - "sign": the guide sign. It wraps a bold line, and one more line
//   if there is one.
// - "buttons": it wraps a list of links. The first is the main
//   button and the rest are quiet ones.
// - "road": the painted center line on asphalt. It wraps nothing.
// - "loader": the loading icon. It wraps nothing.
//
//   <!-- repaved:sample {"of": "sign"} -->
//
//   **Home screen**
//
//   Your apps, A to Z
//
//   <!-- /repaved:sample -->
//
// On GitHub the reader sees the words alone. The parts with comment
// blocks of their own, such as `advice` and `keys`, need no sample.

import { allSigns, DEFAULT_SIGN } from "../themes.js";
import { words } from "../words.js";

import { fail } from "./shared.js";

// ---- Constants --------------------------------------------------------

const PARTS = ["sign", "buttons", "road", "loader"];

const LINK = /<a href="([^"]*)">([\s\S]*?)<\/a>/g;

const SIZE = 512;

const TILE_RADIUS = 154;

// How long after one dash of paint the next one starts.
const DASH_STEP_MS = 80;

const ROUND = 'stroke-linecap="round" stroke-linejoin="round"';

// ---- Loader -----------------------------------------------------------

// The icon with each dash of its center line as a path of its own, so
// the stylesheet can paint them one after another. The drawing
// follows `iconSvg` in site/icons.js.
function loaderSvg(sign) {
  const { art, colors } = sign;
  const tile = `width="${SIZE}" height="${SIZE}" rx="${TILE_RADIUS}"`;

  const dashes = art.paint.split("M").filter(Boolean).map((dash, index) => {
    return (
      `<path class="loader__dash" d="M${dash}" fill="none" ` +
      `stroke="${colors.plate}" stroke-width="${art.paintWidth}" ` +
      `style="animation-delay: ${index * DASH_STEP_MS}ms" ${ROUND}/>`
    );
  });

  return [
    `<svg class="loader" viewBox="0 0 ${SIZE} ${SIZE}" role="img"`,
    `  aria-label="${words.loader}">`,
    `<clipPath id="loader-tile"><rect ${tile}/></clipPath>`,
    `<g clip-path="url(#loader-tile)">`,
    `<rect ${tile} fill="${colors.tile}"/>`,
    `<path d="${art.shadow}" fill="${colors["tile-shade"]}"/>`,
    `<path d="${art.plate}" fill="${colors.plate}"/>`,
    `<path d="${art.edge}" fill="none" stroke="${colors["plate-ink"]}"`,
    `  stroke-width="13" stroke-linejoin="round"/>`,
    `<path d="${art.road}" fill="none" stroke="${colors["plate-ink"]}"`,
    `  stroke-width="${art.roadWidth}" ${ROUND}/>`,
    ...dashes,
    `</g>`,
    `</svg>`,
  ].join("\n");
}

// ---- Sample -----------------------------------------------------------

function buttonsOf(block) {
  const links = [...block.html.matchAll(LINK)];

  if (links.length === 0) {
    fail(block, "a sample of buttons needs a list of links");
  }

  return links.map((link) => ({ href: link[1], label: link[2] }));
}

export default function sample(block) {
  const part = block.options.of;

  if (!PARTS.includes(part)) {
    fail(block, `"of" must be one of: ${PARTS.join(", ")}`);
  }

  const data = { part, html: block.html, buttons: [], loader: "" };

  if (part === "buttons") {
    data.buttons = buttonsOf(block);
  }

  if (part === "loader") {
    const sign = allSigns().find((one) => one.id === DEFAULT_SIGN);

    data.loader = loaderSvg(sign);
  }

  return data;
}
