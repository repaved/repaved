// Helpers the components share.
//
// Adapted from the file of the same name in hermes-onsite, at commit
// 9e305ce.

// ---- Constants --------------------------------------------------------

const NAMESPACE = "repaved";

const HEADING = /<h3 id="([^"]*)">([\s\S]*?)<\/h3>/;

const ITEM = /<li>([\s\S]*?)<\/li>/g;

// An item that opens with bold: the bold part, then the rest.
const LEAD =
  /^\s*(?:<p>)?\s*<strong>([\s\S]*?)<\/strong>([\s\S]*?)(?:<\/p>)?\s*$/;

// ---- Errors -----------------------------------------------------------

// Stops the build and names the block, the file and the line.
export function fail(block, message) {
  const file = block.env?.page?.inputPath ?? "a page";

  throw new Error(
    `${NAMESPACE}:${block.name} in ${file}, line ${block.line}: ${message}`,
  );
}

// ---- Text -------------------------------------------------------------

export function escapeHtml(text) {
  return text
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

// A table cell as plain text: no backticks, no emphasis marks.
export function plainCell(cell) {
  return cell.replace(/[`*_]/g, "").trim();
}

export function stripTags(html) {
  return html.replace(/<[^>]+>/g, "").trim();
}

// ---- Tables -----------------------------------------------------------

// Stops the build unless the block wraps a table with these columns.
export function needColumns(block, columns) {
  if (!block.table) {
    fail(block, "needs a table inside the block");
  }

  for (const column of columns) {
    if (!block.table.columns.includes(column)) {
      fail(block, `the table needs a "${column}" column`);
    }
  }
}

// ---- Headings ---------------------------------------------------------

// The block's content, cut at each `###` heading. Each part holds the
// heading's anchor, its words and the HTML under it.
export function partsOf(block) {
  const parts = block.html.split(/(?=<h3[\s>])/).filter((part) => {
    return part.trim() !== "";
  });

  if (parts.length === 0) {
    fail(block, "needs `###` headings inside the block");
  }

  return parts.map((part) => {
    const heading = part.match(HEADING);

    if (!heading) {
      fail(block, "everything inside must sit under a `###` heading");
    }

    return {
      id: heading[1],
      title: heading[2],
      body: part.replace(heading[0], "").trim(),
    };
  });
}

// ---- Lists ------------------------------------------------------------

// The items of the lists in a piece of HTML, each as its inner HTML.
export function itemsOf(html) {
  return [...html.matchAll(ITEM)].map((match) => match[1].trim());
}

// Splits "<strong>Lead.</strong> The rest." into its two halves. The
// lead loses the period that ends it. Returns null when the item
// does not open with bold.
export function leadOf(item) {
  const match = item.match(LEAD);

  if (!match) {
    return null;
  }

  return {
    lead: match[1].trim().replace(/\.$/, ""),
    rest: match[2].trim(),
  };
}
