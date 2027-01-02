// Color swatches above a table of color tokens, for the design page.
// The table stays, because it says what each color is for.
//
// The colors that are the same in every country come from the table
// itself, and `npm test` checks them against the stylesheet:
//
//   <!-- repaved:swatches -->
//
//   | Token | Value | Used for |
//   | --- | --- | --- |
//   | `--paper` | `#FFFFFF` | The page |
//
//   <!-- /repaved:swatches -->
//
// The colors that follow the country are never written in Markdown.
// With `{"from": "signs"}` each token is drawn once per file in
// signs/, which is the only place that holds them:
//
//   <!-- repaved:swatches {"from": "signs"} -->
//
//   | Token | Used for |
//   | --- | --- |
//   | `--sign` | The turn sign |
//
//   <!-- /repaved:swatches -->
//
// Adapted from the component of the same name in hermes-onsite, at
// commit 9e305ce.

import { allSigns } from "../themes.js";

import { fail, needColumns, plainCell } from "./shared.js";

// ---- Constants --------------------------------------------------------

const FIXED_COLUMNS = ["Token", "Value"];

const SIGN_COLUMNS = ["Token"];

const SOURCES = ["table", "signs"];

const HEX = /^#[0-9a-f]{6}$/i;

const TOKEN = /^--[a-z0-9-]+$/;

// ---- Swatches ---------------------------------------------------------

function tokenOf(block, row) {
  const token = plainCell(row.Token);

  if (!TOKEN.test(token)) {
    fail(block, `"${token}" is not a token such as --paper`);
  }

  return token;
}

function fixedSwatches(block) {
  needColumns(block, FIXED_COLUMNS);

  return block.table.rows.map((row) => {
    const value = plainCell(row.Value);

    if (!HEX.test(value)) {
      fail(block, `"${value}" is not a six-digit hex color`);
    }

    return { token: tokenOf(block, row), value };
  });
}

function signSwatches(block, signs) {
  needColumns(block, SIGN_COLUMNS);

  return block.table.rows.map((row) => {
    const token = tokenOf(block, row);
    const name = token.replace(/^--/, "");

    for (const sign of signs) {
      if (!Object.hasOwn(sign.colors, name)) {
        fail(block, `signs/${sign.id}.json has no "${name}" color`);
      }
    }

    return {
      token,
      values: signs.map((sign) => sign.colors[name]),
    };
  });
}

export default function swatches(block) {
  const from = block.options.from ?? "table";

  if (!SOURCES.includes(from)) {
    fail(block, `"from" must be table or signs, not "${from}"`);
  }

  if (from === "signs") {
    const signs = allSigns();

    return {
      html: block.html,
      fixed: [],
      signs: signs.map((sign) => sign.name),
      bySign: signSwatches(block, signs),
    };
  }

  return {
    html: block.html,
    fixed: fixedSwatches(block),
    signs: [],
    bySign: [],
  };
}
