// A scale of sizes as bars, from a table, for the design page. Each
// bar is as wide as the token it names, read from the stylesheet, so
// the page cannot drift from it.
//
//   <!-- repaved:scale -->
//
//   | Token | Value |
//   | --- | --- |
//   | `--space-3` | 12px |
//
//   <!-- /repaved:scale -->
//
// The table needs the columns "Token" and "Value". With
// `{"shows": "corners"}` each token is drawn as a corner instead of a
// width. On the site the bars take the table's place. Adapted from
// the component of the same name in hermes-onsite, at commit 9e305ce.

import { fail, needColumns, plainCell } from "./shared.js";

// ---- Constants --------------------------------------------------------

const COLUMNS = ["Token", "Value"];

const SHOWS = ["widths", "corners"];

const TOKEN = /^--[a-z0-9-]+$/;

// ---- Scale ------------------------------------------------------------

export default function scale(block) {
  const shows = block.options.shows ?? "widths";

  if (!SHOWS.includes(shows)) {
    fail(block, `"shows" must be widths or corners, not "${shows}"`);
  }

  needColumns(block, COLUMNS);

  const steps = block.table.rows.map((row, index) => {
    const token = plainCell(row.Token);

    if (!TOKEN.test(token)) {
      fail(block, `"${token}" is not a token such as --space-3`);
    }

    return {
      token,
      value: plainCell(row.Value),
      use: block.table.htmlRows[index]["Used for"] ?? "",
    };
  });

  return { shows, steps };
}
