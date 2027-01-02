// The versions to come, as stops along a dashed road.
//
//   <!-- repaved:milestones -->
//
//   | Version | Brings |
//   | --- | --- |
//   | 0.1 | Map |
//
//   <!-- /repaved:milestones -->
//
// The table needs the columns "Version" and "Brings". On the site the
// road takes the table's place.

import { needColumns } from "./shared.js";

// ---- Constants --------------------------------------------------------

const COLUMNS = ["Version", "Brings"];

// ---- Milestones -------------------------------------------------------

export default function milestones(block) {
  needColumns(block, COLUMNS);

  const stops = block.table.htmlRows.map((row) => {
    return { version: row.Version, brings: row.Brings };
  });

  return { stops };
}
