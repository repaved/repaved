// Checks every file in signs/. These files are the only place that
// holds a country's colors, shapes, units and time zones, and both
// the site and the app read them, so a mistake in one goes far.

import assert from "node:assert/strict";
import { readdirSync, readFileSync } from "node:fs";
import { test } from "node:test";

import { hasWords } from "./components/screens.js";
import { contrast, zoneMap } from "./themes.js";

// ---- Constants --------------------------------------------------------

const SIGNS_DIR = new URL("../signs/", import.meta.url);

// The lowest contrast that small text may have, from WCAG AA.
const MIN_CONTRAST = 4.5;

// The page's own ground. The stylesheet calls it --paper.
const PAPER = "#FFFFFF";

const HEX = /^#[0-9A-F]{6}$/i;

const FIELDS = ["id", "name", "shape", "country", "colors", "art"];

// What only a country has. The test builds' diamond has no units.
const COUNTRY_FIELDS = ["speedLimit", "distance", "timeZones"];

const COLORS = [
  "sign",
  "sign-ink",
  "tile",
  "tile-shade",
  "plate",
  "plate-ink",
  "link",
  "tint",
  "paint",
];

const ART_PATHS = ["plate", "edge", "shadow", "road", "paint"];

const ART_WIDTHS = ["roadWidth", "paintWidth"];

const SPEED_LIMITS = ["box", "ring"];

const DISTANCES = ["mi", "km"];

// Each pair of colors that text is set in, as [text, ground].
const TEXT_PAIRS = [
  ["sign-ink", "sign"],
  ["link", "paper"],
  ["link", "tint"],
];

// ---- Reading ----------------------------------------------------------

const files = readdirSync(SIGNS_DIR).filter((file) => {
  return file.endsWith(".json");
});

const signs = files.map((file) => {
  const sign = JSON.parse(readFileSync(new URL(file, SIGNS_DIR), "utf8"));

  return { file, sign };
});

const countries = signs
  .map((entry) => entry.sign)
  .filter((sign) => sign.country !== false);

function colorOf(sign, name) {
  if (name === "paper") {
    return PAPER;
  }

  return sign.colors[name];
}

// ---- Tests ------------------------------------------------------------

test("there are sign files", () => {
  assert.ok(signs.length > 1);
  assert.ok(countries.length > 0);
});

test("every sign file has every field", () => {
  for (const { file, sign } of signs) {
    for (const field of FIELDS) {
      assert.ok(Object.hasOwn(sign, field), `${file} lacks "${field}"`);
    }

    assert.equal(`${sign.id}.json`, file, `${file}: "id" is not its name`);
    assert.equal(typeof sign.country, "boolean", `${file}: "country"`);

    for (const name of COLORS) {
      assert.match(sign.colors[name] ?? "", HEX,
        `${file}: the color "${name}"`);
    }

    assert.deepEqual(Object.keys(sign.colors).sort(), [...COLORS].sort(),
      `${file}: its colors`);

    for (const name of ART_PATHS) {
      assert.match(sign.art[name] ?? "", /^M/, `${file}: art "${name}"`);
    }

    for (const name of ART_WIDTHS) {
      assert.equal(typeof sign.art[name], "number", `${file}: "${name}"`);
    }
  }
});

test("every country has its units and time zones", () => {
  for (const sign of countries) {
    for (const field of COUNTRY_FIELDS) {
      assert.ok(Object.hasOwn(sign, field),
        `${sign.id}.json lacks "${field}"`);
    }

    assert.ok(SPEED_LIMITS.includes(sign.speedLimit),
      `${sign.id}.json: "speedLimit" is "${sign.speedLimit}"`);
    assert.ok(DISTANCES.includes(sign.distance),
      `${sign.id}.json: "distance" is "${sign.distance}"`);
    assert.ok(Array.isArray(sign.timeZones),
      `${sign.id}.json: "timeZones" is not a list`);
    assert.ok(sign.timeZones.length > 0,
      `${sign.id}.json: "timeZones" is empty`);
  }
});

test("no two sign files claim one time zone", () => {
  const claimed = countries.flatMap((sign) => {
    return sign.timeZones.map((zone) => `${zone} (${sign.id})`);
  });
  const zones = countries.flatMap((sign) => sign.timeZones);
  const twice = claimed.filter((entry, index) => {
    return zones.indexOf(zones[index]) !== zones.lastIndexOf(zones[index]);
  });

  assert.deepEqual(twice, []);
  assert.equal(Object.keys(zoneMap(countries)).length, zones.length);
});

test("text reaches 4.5 to 1 on its ground in every sign file", () => {
  for (const { file, sign } of signs) {
    for (const [text, ground] of TEXT_PAIRS) {
      const ratio = contrast(colorOf(sign, text), colorOf(sign, ground));

      assert.ok(
        ratio >= MIN_CONTRAST,
        `${file}: ${text} on ${ground} is ${ratio.toFixed(2)} to 1`,
      );
    }
  }
});

test("the contrast of black on white is 21 to 1", () => {
  assert.equal(Math.round(contrast("#000000", "#FFFFFF")), 21);
  assert.equal(contrast("#777777", "#777777"), 1);
});

test("every country has words for the driving screen", () => {
  for (const sign of countries) {
    assert.ok(
      hasWords(sign),
      `site/components/screens/drive-words.json has no "${sign.id}"`,
    );
  }
});
