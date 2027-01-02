// Checks that the icons in docs/brand/icons/ are the ones icons.js
// draws from signs/ today. The README and the docs show those files
// on GitHub, so a sign that changes without `npm run icons` would
// leave an old icon there.

import assert from "node:assert/strict";
import { readdirSync, readFileSync } from "node:fs";
import { test } from "node:test";

import { iconSvg, readSigns } from "./icons.js";

// ---- Constants --------------------------------------------------------

const ICONS_DIR = new URL("../docs/brand/icons/", import.meta.url);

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
