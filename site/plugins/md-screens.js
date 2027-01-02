// A markdown-it plugin that draws the driving screen live.
//
// The Markdown shows a picture such as `docs/screens/drive-us.webp`,
// which is what GitHub shows. On the site, a paragraph that holds
// only a picture whose file name starts with `drive-` is drawn from
// site/components/screens/drive.ejs instead, so its turn sign can
// follow the visitor's country.
//
// - `drive-us.webp`, the default country's picture, follows the
//   visitor.
// - Any other, such as `drive-de.webp`, stays in its own country to
//   show a border being crossed. A visitor who is in that country
//   sees another one instead.
//
// With the script off, each screen stays in its picture's country.

import { posix } from "node:path";

import { rootOf } from "./md-links.js";

// ---- Constants --------------------------------------------------------

const DRIVE_FILE = /^drive-([a-z]+)\.webp$/;

// What an away screen shows to a visitor who is already there.
const AWAY_ELSE = "uk";

const AWAY_ELSE_SPARE = "de";

// ---- Finding ----------------------------------------------------------

// The country of a paragraph that holds one driving picture and
// nothing else, or null.
function countryOf(inline) {
  const children = inline.children.filter((child) => {
    return child.type !== "softbreak";
  });

  if (children.length !== 1) {
    return null;
  }

  if (children[0].type !== "image") {
    return null;
  }

  const file = posix.basename(children[0].attrGet("src") ?? "");
  const match = file.match(DRIVE_FILE);

  if (!match) {
    return null;
  }

  return match[1];
}

// ---- Drawing ----------------------------------------------------------

function elseOf(country) {
  if (country === AWAY_ELSE) {
    return AWAY_ELSE_SPARE;
  }

  return AWAY_ELSE;
}

function liveAttrs(country, options) {
  if (country === options.follow) {
    return 'data-live="follow"';
  }

  return (
    `data-live="away" data-live-country="${country}" ` +
    `data-live-else="${elseOf(country)}"`
  );
}

function figureOf(country, pagePath, options) {
  const sign = options.signs.find((one) => one.id === country);

  if (!sign) {
    throw new Error(
      `${pagePath}: drive-${country}.webp names no file in signs/`,
    );
  }

  const screen = options.draw(sign, rootOf(pagePath));

  return `<figure class="live" ${liveAttrs(country, options)}>\n` +
    `${screen}</figure>\n`;
}

// Swaps each paragraph that is only a driving picture for the live
// screen. Comment blocks keep their content in `meta.children`, so
// look there too.
function drawScreens(tokens, state, options) {
  const pagePath = state.env?.page?.inputPath ?? "./README.md";

  for (let index = 0; index < tokens.length; index += 1) {
    const token = tokens[index];

    if (Array.isArray(token.meta?.children)) {
      drawScreens(token.meta.children, state, options);
    }

    if (token.type !== "paragraph_open") {
      continue;
    }

    const country = countryOf(tokens[index + 1]);

    if (country === null) {
      continue;
    }

    const figure = new state.Token("html_block", "", 0);

    figure.content = figureOf(country, pagePath, options);
    tokens.splice(index, 3, figure);
  }
}

// ---- Plugin -----------------------------------------------------------

// `signs` is every country's sign file, `follow` is the id of the
// country whose picture follows the visitor, and `draw` turns a sign
// and the way to the site's root into a screen.
export default function mdScreens(md, options) {
  md.core.ruler.push("md_screens", (state) => {
    drawScreens(state.tokens, state, options);
  });
}
