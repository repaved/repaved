// Checks that the icons in docs/brand/icons/ are the ones icons.js
// draws from signs/ today. The README and the docs show those files
// on GitHub, so a sign that changes without `npm run icons` would
// leave an old icon there.
//
// It also checks the PNG icons in static/, which app-icons.sh makes
// from the United States icon. Nothing here can draw a PNG, so the
// test compares fingerprints: the script records the icon it drew
// from, and that must be the icon as it is today.

import assert from "node:assert/strict";
import { createHash } from "node:crypto";
import { readdirSync, readFileSync } from "node:fs";
import { test } from "node:test";

import { iconSvg, readSigns } from "./icons.js";

// ---- Constants --------------------------------------------------------

const ICONS_DIR = new URL("../docs/brand/icons/", import.meta.url);

const STATIC_DIR = new URL("./static/", import.meta.url);

// The icon that app-icons.sh draws the PNG icons from, and where it
// records that icon's fingerprint.
const APP_ICON_SOURCE = new URL("us.svg", ICONS_DIR);

const APP_ICON_SUM = new URL("./app-icons.sha256", import.meta.url);

// Each PNG icon and the size it must be, in pixels, wide and tall.
const APP_ICONS = {
  "apple-touch-icon.png": 180,
  "icon-192.png": 192,
  "icon-512.png": 512,
};

// Where a PNG file keeps its width and its height.
const PNG_WIDTH_AT = 16;

const PNG_HEIGHT_AT = 20;

// ---- Tests ------------------------------------------------------------

const signs = readSigns();

test("every sign file has its icon, drawn from the file as it is", () => {
  for (const sign of signs) {
    const written = readFileSync(
      new URL(`${sign.id}.svg`, ICONS_DIR),
      "utf8",
    );

    assert.equal(written, iconSvg(sign),
      `docs/brand/icons/${sign.id}.svg is out of date: npm run icons`);
  }
});

test("there is no icon without a sign file", () => {
  const expected = signs.map((sign) => `${sign.id}.svg`).sort();

  assert.deepEqual(readdirSync(ICONS_DIR).sort(), expected);
});

test("the PNG icons were made from the icon as it is today", () => {
  const today = createHash("sha256")
    .update(readFileSync(APP_ICON_SOURCE))
    .digest("hex");
  const drawnFrom = readFileSync(APP_ICON_SUM, "utf8").trim();

  assert.equal(drawnFrom, today,
    "docs/brand/icons/us.svg has changed: run ./app-icons.sh in site/");
});

test("each PNG icon is the size its name says", () => {
  for (const [file, size] of Object.entries(APP_ICONS)) {
    const png = readFileSync(new URL(file, STATIC_DIR));

    assert.equal(png.readUInt32BE(PNG_WIDTH_AT), size, `${file}: width`);
    assert.equal(png.readUInt32BE(PNG_HEIGHT_AT), size, `${file}: height`);
  }
});
