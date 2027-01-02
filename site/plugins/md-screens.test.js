// Tests for the plugin that draws the driving screen live.

import assert from "node:assert/strict";
import { test } from "node:test";

import MarkdownIt from "markdown-it";

import mdScreens from "./md-screens.js";

// ---- Constants --------------------------------------------------------

const OPTIONS = {
  signs: [{ id: "us" }, { id: "uk" }, { id: "de" }],
  follow: "us",
  draw: (sign, root) => `<div class="screen">${sign.id} ${root}</div>\n`,
};

// ---- Helpers ----------------------------------------------------------

function render(markdown, inputPath = "./README.md") {
  const md = new MarkdownIt().use(mdScreens, OPTIONS);

  return md.render(markdown, { page: { inputPath } });
}

// ---- Tests ------------------------------------------------------------

test("the default country's picture follows the visitor", () => {
  const html = render("![Directions](docs/screens/drive-us.webp)");

  assert.match(html, /^<figure class="live" data-live="follow">/);
  assert.match(html, /<div class="screen">us \.\/<\/div>/);
  assert.doesNotMatch(html, /<img|<p>/);
});

test("another country's picture stays in that country", () => {
  const html = render("![Germany](docs/screens/drive-de.webp)");

  assert.match(html, /data-live="away"/);
  assert.match(html, /data-live-country="de" data-live-else="uk"/);
});

test("a visitor who is already there sees another country", () => {
  const html = render("![Britain](docs/screens/drive-uk.webp)");

  assert.match(html, /data-live-country="uk" data-live-else="de"/);
});

test("the screen is drawn from the page's own folder", () => {
  const html = render("![Directions](screens/drive-us.webp)",
    "./docs/guide.md");

  assert.match(html, /<div class="screen">us \.\.\/\.\.\/<\/div>/);
});

test("other pictures are left alone", () => {
  const html = render("![Night](docs/screens/cruising.webp)");

  assert.match(html, /<p><img src="docs\/screens\/cruising.webp"/);
});

test("a driving picture inside a sentence is left alone", () => {
  const html = render("See ![it](docs/screens/drive-us.webp) here.");

  assert.match(html, /<img/);
  assert.doesNotMatch(html, /figure/);
});

test("a picture of a country with no sign file stops the build", () => {
  assert.throws(() => render("![x](docs/screens/drive-nl.webp)"),
    /drive-nl\.webp names no file in signs/);
});
