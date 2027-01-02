// Key caps, each with what the key does.
//
//   <!-- repaved:keys -->
//
//   | Key | What it does |
//   | --- | --- |
//   | ← → | Move the ring |
//   | Enter | Open what is inside the ring |
//
//   <!-- /repaved:keys -->
//
// The table needs the columns "Key" and "What it does". Keys that
// share a row are split by a space, and each gets its own cap.

import { escapeHtml, needColumns, plainCell } from "./shared.js";

// ---- Constants --------------------------------------------------------

const COLUMNS = ["Key", "What it does"];

// ---- Keys -------------------------------------------------------------

export default function keys(block) {
  needColumns(block, COLUMNS);

  const rows = block.table.rows.map((row, index) => {
    const caps = plainCell(row.Key).split(/\s+/).map(escapeHtml);

    return {
      caps,
      does: block.table.htmlRows[index]["What it does"],
    };
  });

  return { rows };
}
