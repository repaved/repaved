// A markdown-it plugin for the few things the site draws from plain
// Markdown with no comment block. Each one keys on how the repo's
// pages are already written, so the Markdown needs no change:
//
// - Every heading gets the anchor GitHub gives it, so
//   `#the-road-ahead` works in both places.
// - A paragraph that opens with a bold "Status:" becomes the status
//   box.
// - A table is wrapped so it can scroll sideways on a phone. The
//   wrapper is a region a keyboard can reach, and its label names the
//   heading the table sits under and its columns, so two tables on a
//   page do not sound alike.
// - A fenced code block gets a frame. Shell blocks are marked so the
//   script can add a Copy button, and carry the button's words.
//
// The words it writes come in as `options.words`, from
// site/words.json.
//
// Adapted from the plugin of the same name in hermes-onsite, at
// commit 9e305ce. Its status chips are left out.

import { fill } from "../words.js";

// ---- Constants --------------------------------------------------------

// Where a table keeps what its label needs: the names of its columns
// and the heading it sits under.
const COLUMNS_ATTR = "data-columns";

const HEADING_ATTR = "data-heading";

// The kinds of token that hold a heading's own words.
const TEXT_KINDS = ["text", "code_inline"];

const STATUS_LEAD = /^Status:/;

const COPY_LANGUAGES = ["bash", "sh", "shell"];

const TABLE_CLOSE = "</table>\n</div>\n";

// ---- Walking ----------------------------------------------------------

// Comment blocks keep their content in `meta.children`, so every rule
// here has to look there too.
function eachList(tokens, visit) {
  visit(tokens);

  for (const token of tokens) {
    if (Array.isArray(token.meta?.children)) {
      eachList(token.meta.children, visit);
    }
  }
}

function plainText(inline) {
  return inline.children
    .filter((child) => TEXT_KINDS.includes(child.type))
    .map((child) => child.content)
    .join("");
}

// ---- Headings ---------------------------------------------------------

// GitHub's rule: lower case, drop punctuation, spaces to hyphens.
export function slugOf(text) {
  return text
    .toLowerCase()
    .replace(/[^\p{L}\p{N} _-]/gu, "")
    .trim()
    .replace(/ /g, "-");
}

function anchorHeadings(tokens) {
  for (let index = 0; index < tokens.length; index += 1) {
    if (tokens[index].type !== "heading_open") {
      continue;
    }

    tokens[index].attrSet("id", slugOf(plainText(tokens[index + 1])));
  }
}

// ---- Status -----------------------------------------------------------

function isEmptyText(child) {
  if (child.type !== "text") {
    return false;
  }

  return child.content === "";
}

// markdown-it can leave an empty text token ahead of the bold.
function opensWithStatus(inline) {
  const [first, second] = inline.children.filter((child) => {
    return !isEmptyText(child);
  });

  if (first?.type !== "strong_open") {
    return false;
  }

  return STATUS_LEAD.test(second?.content ?? "");
}

function markStatus(tokens) {
  for (let index = 0; index < tokens.length; index += 1) {
    if (tokens[index].type !== "paragraph_open") {
      continue;
    }

    if (!opensWithStatus(tokens[index + 1])) {
      continue;
    }

    tokens[index].attrJoin("class", "status");
  }
}

// ---- Tables -----------------------------------------------------------

// The header cells of the table that opens at `start`, as plain text.
function columnsOf(tokens, start) {
  const columns = [];

  for (let index = start; tokens[index].type !== "thead_close"; index += 1) {
    if (tokens[index].type === "th_open") {
      columns.push(plainText(tokens[index + 1]).trim());
    }
  }

  return columns;
}

// Notes on each table its columns and the heading before it, for the
// renderer. It reads the page in order, into comment blocks too, so
// `page.heading` is always the last heading a reader passed.
function nameTables(tokens, page) {
  for (let index = 0; index < tokens.length; index += 1) {
    const token = tokens[index];

    if (token.type === "heading_open") {
      page.heading = plainText(tokens[index + 1]).trim();
    }

    if (Array.isArray(token.meta?.children)) {
      nameTables(token.meta.children, page);
    }

    if (token.type !== "table_open") {
      continue;
    }

    token.attrSet(COLUMNS_ATTR, columnsOf(tokens, index).join(", "));
    token.attrSet(HEADING_ATTR, page.heading);
  }
}

function labelOf(token, words) {
  const columns = token.attrGet(COLUMNS_ATTR) ?? "";
  const heading = token.attrGet(HEADING_ATTR) ?? "";

  if (heading === "") {
    return fill(words.table, { columns });
  }

  return fill(words.tableUnder, { heading, columns });
}

function renderTableOpen(md, token, words) {
  const label = labelOf(token, words);

  return (
    '<div class="table-wrap" tabindex="0" role="region" ' +
    `aria-label="${md.utils.escapeHtml(label)}">\n` +
    '<table class="table">\n'
  );
}

// ---- Code blocks ------------------------------------------------------

// The mark that asks the script for a Copy button, with the words
// the button shows.
function copyMark(md, words) {
  const escape = md.utils.escapeHtml;

  return (
    ` data-copy data-copy-label="${escape(words.copy.ready)}"` +
    ` data-copied-label="${escape(words.copy.done)}"` +
    ` data-failed-label="${escape(words.copy.failed)}"`
  );
}

function renderFence(md, token, words) {
  const language = token.info.trim().split(/\s+/)[0];
  const code = md.utils.escapeHtml(token.content);
  const copy = COPY_LANGUAGES.includes(language) ? copyMark(md, words) : "";

  return (
    `<div class="code"${copy}>\n` +
    `<pre class="code__body" tabindex="0"><code>${code}</code></pre>\n` +
    `</div>\n`
  );
}

// ---- Plugin -----------------------------------------------------------

export default function mdMarks(md, options) {
  const { words } = options;

  md.core.ruler.push("md_marks", (state) => {
    eachList(state.tokens, (tokens) => {
      anchorHeadings(tokens);
      markStatus(tokens);
    });

    nameTables(state.tokens, { heading: "" });
  });

  md.renderer.rules.table_open = (tokens, index) => {
    return renderTableOpen(md, tokens[index], words);
  };
  md.renderer.rules.table_close = () => TABLE_CLOSE;
  md.renderer.rules.fence = (tokens, index) => {
    return renderFence(md, tokens[index], words);
  };
}
