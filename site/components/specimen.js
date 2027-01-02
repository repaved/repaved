// Type specimens, from a table, for the design page. Each row's
// sample is set in the type class the row names, so the page shows
// the real styles and cannot drift from the stylesheet.
//
//   <!-- repaved:specimen -->
//
//   | Class | Sample |
//   | --- | --- |
//   | `type-display` | Next exit, your dashboard |
//
//   <!-- /repaved:specimen -->
//
// The table needs the columns "Class" and "Sample". On the site the
// specimens take the table's place. Adapted from the component of the
// same name in hermes-onsite, at commit 9e305ce.

import { fail, needColumns, plainCell } from "./shared.js";

// ---- Constants --------------------------------------------------------

const COLUMNS = ["Class", "Sample"];

const CLASS_NAME = /^type-[a-z0-9-]+$/;

// ---- Specimen ---------------------------------------------------------

export default function specimen(block) {
  needColumns(block, COLUMNS);

  const rows = block.table.rows.map((row, index) => {
    const name = plainCell(row.Class);

    if (!CLASS_NAME.test(name)) {
      fail(block, `"${name}" is not a type class such as type-body`);
    }

    return { name, sample: block.table.htmlRows[index].Sample };
  });

  return { rows };
}
