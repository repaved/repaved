// Turns the files in signs/ into what every page's head needs: one
// rule of colors per country, and the list of time zones that the
// page uses to guess where a visitor is.
//
// The colors, shapes and zones live only in signs/. Nothing here
// holds one, so a new country needs no change to this file or to the
// stylesheet.

import { readSigns } from "./icons.js";

// ---- Constants --------------------------------------------------------

// The country a page wears with the script off, and the one a
// visitor gets when their time zone is in no sign file.
export const DEFAULT_SIGN = "us";

const ICONS_PATH = "docs/brand/icons/";

// The class in site/static/repaved.css that shows the icon.
const ICON_CLASS = ".app-icon";

// The marker is the sign's plate and border, cut close to the plate.
const MARKER_BOX = "44 44 424 424";

const MARKER_EDGE_WIDTH = 18;

// What a data address must not hold as it is.
const ESCAPES = [
  [/%/g, "%25"],
  [/#/g, "%23"],
  [/</g, "%3C"],
  [/>/g, "%3E"],
  [/"/g, "'"],
];

// ---- Reading ----------------------------------------------------------

function byName(one, other) {
  return one.name.localeCompare(other.name, "en");
}

// Every sign file, the test builds' diamond included.
export function allSigns() {
  return readSigns().sort(byName);
}

// Only the countries. These are the ones a visitor can pick.
export function countrySigns() {
  return allSigns().filter((sign) => sign.country !== false);
}

// ---- Time zones -------------------------------------------------------

// Each time zone and the country that claims it.
export function zoneMap(signs) {
  const zones = {};

  for (const sign of signs) {
    for (const zone of sign.timeZones ?? []) {
      zones[zone] = sign.id;
    }
  }

  return zones;
}

// ---- Colors -----------------------------------------------------------

function dataAddress(svg) {
  let address = svg;

  for (const [from, to] of ESCAPES) {
    address = address.replace(from, to);
  }

  return `url("data:image/svg+xml,${address}")`;
}

// The route marker behind a step's number: the country's own plate
// in its sign color, with the border in the sign's ink.
function markerOf(sign) {
  const { art, colors } = sign;

  return dataAddress(
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="${MARKER_BOX}">` +
    `<path d="${art.plate}" fill="${colors.sign}"/>` +
    `<path d="${art.edge}" fill="none" stroke="${colors["sign-ink"]}" ` +
    `stroke-width="${MARKER_EDGE_WIDTH}" stroke-linejoin="round"/>` +
    `</svg>`,
  );
}

function selectorOf(sign) {
  const own = `[data-theme="${sign.id}"]`;

  if (sign.id === DEFAULT_SIGN) {
    return `:root,${own}`;
  }

  return own;
}

function colorsOf(sign) {
  const colors = Object.entries(sign.colors).map(([name, value]) => {
    return `--${name}:${value}`;
  });

  colors.push(`--marker:${markerOf(sign)}`);

  return `${selectorOf(sign)}{${colors.join(";")}}`;
}

// The icon is a file, and a page reads a file's address from where
// the page is. A custom property would not do: browsers disagree on
// where an address inside one is read from. So the icon gets a rule
// of its own, for the stylesheet's `.app-icon`.
function iconOf(sign, root) {
  const own = `[data-theme="${sign.id}"] ${ICON_CLASS}`;
  const picture = `url("${root}${ICONS_PATH}${sign.id}.svg")`;

  if (sign.id === DEFAULT_SIGN) {
    return `${ICON_CLASS},${own}{background-image:${picture}}`;
  }

  return `${own}{background-image:${picture}}`;
}

function byDefaultFirst(one, other) {
  return (other.id === DEFAULT_SIGN) - (one.id === DEFAULT_SIGN);
}

// One rule of colors per sign file, then one rule per icon. `root`
// is the way from the page to the site's root. The default country
// goes first, so every other rule can win over it.
export function themeCss(signs, root) {
  const ordered = [...signs].sort(byDefaultFirst);

  return [
    ...ordered.map(colorsOf),
    ...ordered.map((sign) => iconOf(sign, root)),
  ].join("\n");
}

// ---- Contrast ---------------------------------------------------------

function channel(value) {
  const share = value / 255;

  if (share <= 0.04045) {
    return share / 12.92;
  }

  return ((share + 0.055) / 1.055) ** 2.4;
}

function luminance(hex) {
  const red = parseInt(hex.slice(1, 3), 16);
  const green = parseInt(hex.slice(3, 5), 16);
  const blue = parseInt(hex.slice(5, 7), 16);

  return (
    0.2126 * channel(red) +
    0.7152 * channel(green) +
    0.0722 * channel(blue)
  );
}

// The WCAG contrast ratio of two six-digit hex colors.
export function contrast(one, other) {
  const lights = [luminance(one), luminance(other)];
  const lighter = Math.max(...lights);
  const darker = Math.min(...lights);

  return (lighter + 0.05) / (darker + 0.05);
}
