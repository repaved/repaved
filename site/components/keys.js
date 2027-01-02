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
//
// An arrow key is drawn, not typed. The site's font has no left or
// right arrow, so a typed one would come from whatever font the
// reader's device falls back to, thin on one and heavy on the next.
// The drawing's spoken name is under "keys" in site/words.json.

import { escapeHtml, needColumns, plainCell } from "./shared.js";

// ---- Constants --------------------------------------------------------

const COLUMNS = ["Key", "What it does"];

// The way each arrow points. The stylesheet turns one drawing to
// face it.
const ARROWS = {
  "←": "left",
  "→": "right",
  "↑": "up",
  "↓": "down",
};

// ---- Keys -------------------------------------------------------------

function capOf(key) {
  return { text: escapeHtml(key), arrow: ARROWS[key] ?? null };
}

export default function keys(block) {
  needColumns(block, COLUMNS);

  const rows = block.table.rows.map((row, index) => {
    const caps = plainCell(row.Key).split(/\s+/).map(capOf);

    return {
      caps,
      does: block.table.htmlRows[index]["What it does"],
    };
  });

  return { rows };
}
