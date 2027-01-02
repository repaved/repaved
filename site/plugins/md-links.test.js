// Tests for the link plugin: Markdown links become page links, links
// and pictures in kept folders point at the copies, and everything
// else points at GitHub. A page is served from a folder of its own,
// so its links are one folder deeper than its Markdown file's.
// Adapted from the test of the same name in hermes-onsite, at commit
// 9e305ce.

import assert from "node:assert/strict";
import { test } from "node:test";

import MarkdownIt from "markdown-it";

import mdLinks, { folderOf, rootOf } from "./md-links.js";

// ---- Constants --------------------------------------------------------

const SOURCE_URL = "https://example.test/repo/blob/main/";

const OPTIONS = {
  sourceUrl: SOURCE_URL,
  keep: ["docs/brand"],
  skip: ["site", "DECISIONS.md"],
  skipNames: ["AGENTS.md"],
};

// ---- Helpers ----------------------------------------------------------

function render(markdown, inputPath) {
  const md = new MarkdownIt().use(mdLinks, OPTIONS);

  return md.render(markdown, { page: { inputPath } });
}

function hrefOf(markdown, inputPath) {
  return render(markdown, inputPath).match(/href="([^"]*)"/)[1];
}

function srcOf(markdown, inputPath) {
  return render(markdown, inputPath).match(/src="([^"]*)"/)[1];
}

// ---- Tests ------------------------------------------------------------

test("a Markdown link points at the built page's folder", () => {
  const href = hrefOf("[s](docs/signs.md#add-a-country)", "./README.md");

  assert.equal(href, "docs/signs/#add-a-country");
});

test("a link between two pages climbs out of the page's own folder", () => {
  const href = hrefOf("[g](guide.md)", "./docs/design.md");

  assert.equal(href, "../guide/");
});

test("a file that is not a page points at GitHub", () => {
  const href = hrefOf("[l](LICENSE)", "./README.md");

  assert.equal(href, `${SOURCE_URL}LICENSE`);
});

test("a folder points at GitHub's tree view", () => {
  const href = hrefOf("[s](signs/)", "./README.md");

  assert.equal(href, "https://example.test/repo/tree/main/signs/");
});

test("a link from a subfolder is resolved from the repo's root", () => {
  const href = hrefOf("[s](../signs/us.json)", "./docs/signs.md");

  assert.equal(href, `${SOURCE_URL}signs/us.json`);
});

test("the repo's README points at the site's root", () => {
  assert.equal(hrefOf("[h](../README.md)", "./docs/design.md"), "../../");
  assert.equal(hrefOf("[h](../README.md#use)", "./docs/README.md"),
    "../#use");
  assert.equal(hrefOf("[h](README.md)", "./README.md"), "./");
});

test("a folder's README is that folder's front page", () => {
  assert.equal(hrefOf("[d](docs/README.md)", "./README.md"), "docs/");
  assert.equal(hrefOf("[d](README.md)", "./docs/guide.md"), "../");
  assert.equal(hrefOf("[g](guide.md)", "./docs/README.md"), "guide/");
});

test("Markdown that is not a page points at GitHub", () => {
  assert.equal(hrefOf("[s](../site/AGENTS.md)", "./docs/design.md"),
    `${SOURCE_URL}site/AGENTS.md`);
  assert.equal(hrefOf("[d](DECISIONS.md)", "./README.md"),
    `${SOURCE_URL}DECISIONS.md`);
});

test("a skipped file name points at GitHub from any folder", () => {
  assert.equal(hrefOf("[a](AGENTS.md)", "./README.md"),
    `${SOURCE_URL}AGENTS.md`);
  assert.equal(hrefOf("[a](AGENTS.md)", "./docs/design.md"),
    `${SOURCE_URL}docs/AGENTS.md`);
});

test("a kept folder is reached from the page's own folder", () => {
  assert.equal(hrefOf("[m](docs/brand/icons/us.svg)", "./README.md"),
    "docs/brand/icons/us.svg");
  assert.equal(hrefOf("[m](brand/icons/us.svg)", "./docs/design.md"),
    "../brand/icons/us.svg");
  assert.equal(hrefOf("[b](brand/)", "./docs/design.md"), "../brand/");
  assert.equal(hrefOf("[b](brand/banner.png)", "./docs/README.md"),
    "brand/banner.png");
});

test("a picture in a kept folder is reached the same way", () => {
  assert.equal(srcOf("![m](docs/brand/banner.png)", "./README.md"),
    "docs/brand/banner.png");
  assert.equal(srcOf("![m](brand/banner.png)", "./docs/design.md"),
    "../brand/banner.png");
});

test("absolute links and fragments are left alone", () => {
  assert.equal(hrefOf("[a](https://a.test/x)", "./README.md"),
    "https://a.test/x");
  assert.equal(hrefOf("[a](#limits)", "./README.md"), "#limits");
});

test("a page's folder and the way back to the root agree", () => {
  assert.equal(folderOf("README.md"), "");
  assert.equal(folderOf("docs/README.md"), "docs");
  assert.equal(folderOf("docs/guide.md"), "docs/guide");
  assert.equal(rootOf("./README.md"), "./");
  assert.equal(rootOf("./docs/README.md"), "../");
  assert.equal(rootOf("./docs/guide.md"), "../../");
});
