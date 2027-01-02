// Tests for the plugin that draws site features from plain Markdown.
// Adapted from the test of the same name in hermes-onsite, at commit
// 9e305ce.

import assert from "node:assert/strict";
import { test } from "node:test";

import MarkdownIt from "markdown-it";

import mdMarks, { slugOf } from "./md-marks.js";

// ---- Constants --------------------------------------------------------

const WORDS = {
  table: "Table",
  copy: { ready: "Copy", done: "Copied", failed: "Select and copy" },
};

// ---- Helpers ----------------------------------------------------------

function render(markdown) {
  return new MarkdownIt().use(mdMarks, { words: WORDS }).render(markdown);
}

// ---- Tests ------------------------------------------------------------

test("a heading gets the anchor GitHub gives it", () => {
  assert.equal(slugOf("The road ahead"), "the-road-ahead");
  assert.equal(slugOf("Learn the keys, if you have them"),
    "learn-the-keys-if-you-have-them");
  assert.equal(slugOf("Run `npm test` first"), "run-npm-test-first");
  assert.match(render("## The road ahead"), /<h2 id="the-road-ahead">/);
});

test("a paragraph that opens with a bold Status is boxed", () => {
  const html = render("**Status: in design.** Nothing to install yet.");

  assert.match(html, /<p class="status">/);
});

test("other bold openings are left alone", () => {
  assert.doesNotMatch(render("**Do this parked.** Keep it on."), /status/);
});

test("a table is wrapped so it can scroll sideways", () => {
  const html = render(
    "| Version | Brings |\n| --- | --- |\n| 0.1 | Map |\n",
  );

  assert.match(html, /<div class="table-wrap"/);
  assert.match(html, /<table class="table">/);
});

test("a shell block is framed and marked for copying", () => {
  const html = render("```bash\nnpm test\n```\n");

  assert.match(html, /<div class="code" data-copy /);
  assert.match(html, /data-copy-label="Copy"/);
  assert.match(html, /data-copied-label="Copied"/);
  assert.match(html, /data-failed-label="Select and copy"/);
  assert.match(html, /<code>npm test\n<\/code>/);
});

test("a block in another language is framed but not marked", () => {
  const html = render('```json\n{ "id": "nl" }\n```\n');

  assert.match(html, /<div class="code">/);
  assert.match(html, /&quot;id&quot;/);
});
