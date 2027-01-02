// Checks that docs/design.md and the stylesheet agree. The design
// page promises to show every token, so a token added to one and not
// the other fails here, and so does a color whose value has drifted.
//
// The colors that follow the country are not in the stylesheet. They
// come from signs/, so the design page may name those too.
//
// Adapted from the test of the same name in hermes-onsite, at commit
// 9e305ce.

import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { test } from "node:test";

import { allSigns } from "./themes.js";

// ---- Constants --------------------------------------------------------

const CSS_PATH = new URL("./static/repaved.css", import.meta.url);

const PAGE_PATH = new URL("../docs/design.md", import.meta.url);

const DECLARED = /^\s*(--[a-z0-9-]+):\s*([^;]+);/gm;

const NAMED = /`(--[a-z0-9-]+)`/g;

const COLOR_ROW = /^\| `(--[a-z0-9-]+)` \| `(#[0-9A-Fa-f]{6})` \|/gm;

const TYPE_CLASS = /`(type-[a-z0-9-]+)`/g;

// What site/themes.js writes into each page beside the sign colors.
const DRAWN_TOKENS = ["--marker"];

// ---- Reading ----------------------------------------------------------

const css = readFileSync(CSS_PATH, "utf8");

const page = readFileSync(PAGE_PATH, "utf8");

function tokensIn(text) {
  const tokens = new Map();

  for (const [, name, value] of text.matchAll(DECLARED)) {
    tokens.set(name, value.replace(/\s+/g, " ").trim());
  }

  return tokens;
}

// The tokens are the custom properties in the first `:root` rule.
function declaredTokens() {
  return tokensIn(css.slice(css.indexOf(":root {"), css.indexOf("}\n")));
}

// The tokens that follow the country, from the sign files.
function signTokens() {
  const names = allSigns().flatMap((sign) => Object.keys(sign.colors));

  return new Set(names.map((name) => `--${name}`));
}

// ---- Tests ------------------------------------------------------------

const tokens = declaredTokens();

const everywhere = tokensIn(css);

const fromSigns = signTokens();

test("the stylesheet declares tokens", () => {
  assert.ok(tokens.size > 30);
});

test("every token in the stylesheet is on the design page", () => {
  const named = new Set([...page.matchAll(NAMED)].map((match) => match[1]));
  const missing = [...tokens.keys()].filter((name) => !named.has(name));

  assert.deepEqual(missing, []);
});

test("every token on the design page exists", () => {
  const named = [...page.matchAll(NAMED)].map((match) => match[1]);

  const unknown = named.filter((name) => {
    if (everywhere.has(name)) {
      return false;
    }

    if (fromSigns.has(name)) {
      return false;
    }

    return !DRAWN_TOKENS.includes(name);
  });

  assert.deepEqual(unknown, []);
});

test("every color on the design page matches the stylesheet", () => {
  const rows = [...page.matchAll(COLOR_ROW)];

  assert.ok(rows.length > 10);

  for (const [, name, value] of rows) {
    assert.equal(tokens.get(name), value, name);
  }
});

test("no country's color is repeated in the stylesheet's tokens", () => {
  const repeated = [...tokens.keys()].filter((name) => fromSigns.has(name));

  assert.deepEqual(repeated, []);
});

test("every type class on the design page is in the stylesheet", () => {
  const classes = [...page.matchAll(TYPE_CLASS)].map((match) => match[1]);

  assert.ok(classes.length > 0);

  for (const name of classes) {
    assert.ok(css.includes(`.${name} {`), `.${name} is not a class`);
  }
});
