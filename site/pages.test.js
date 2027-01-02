// Checks the pages themselves: the Markdown as GitHub shows it, and
// the site that Eleventy builds from it.
//
// - Every relative link and picture in the Markdown points at a file
//   that exists, and every #fragment at a heading that exists.
// - Every table of countries matches the files in signs/, and the
//   README has one. A table of countries is any table with the
//   columns "Sign" and "Country", inside a comment block or not.
// - The built site holds only pages that came from README.md and
//   docs/. No AGENTS.md and no notes for builders.
// - No built page, stylesheet or script loads anything from another
//   site, and every link inside the site lands on a page or a file
//   that is there.
//
// The build runs in memory. Nothing is written to site/_site/.

import assert from "node:assert/strict";
import { existsSync, readdirSync, readFileSync, statSync } from "node:fs";
import { dirname, join, posix } from "node:path";
import { test } from "node:test";
import { fileURLToPath } from "node:url";

import Eleventy from "@11ty/eleventy";
import MarkdownIt from "markdown-it";

import { slugOf } from "./plugins/md-marks.js";
import { countrySigns } from "./themes.js";

// ---- Constants --------------------------------------------------------

const REPO_DIR = fileURLToPath(new URL("../", import.meta.url));

const HOME_PAGE = "README.md";

const DOCS_DIR = "docs";

const STATIC_DIR = "site/static";

// Folders that are copied to the site as they are.
const COPIED = ["docs/brand/", "docs/screens/"];

const NOT_A_PAGE = "AGENTS.md";

// The columns that make a table a table of countries.
const COUNTRY_COLUMNS = ["Sign", "Country"];

const SCHEME = /^[a-z][a-z0-9+.-]*:/i;

const HEADING = /^#{1,6}\s+(.+)$/gm;

const FENCE = /^```[\s\S]*?^```/gm;

const ICON = /!\[([^\]]*)\]\([^)]*?([a-z]+)\.svg\)/;

// What a table of countries says, for each value in a sign file.
const SPEED_LIMIT_WORDS = { box: "White box", ring: "Red ring" };

const DISTANCE_WORDS = { mi: "Miles", km: "Kilometers" };

// Every way a page can load a file. Each pattern captures the
// address. `src`, `poster` and `data` load on any element. `href`
// loads on a <link>, unless it is the canonical link, and inside an
// SVG. `url(` loads in a style.
const LOADS = [
  /\s(?:src|poster|data)="([^"]*)"/g,
  /<link\b(?![^>]*rel="canonical")[^>]*?\shref="([^"]*)"/g,
  /<(?:use|image)\b[^>]*?\s(?:xlink:)?href="([^"]*)"/g,
  /url\(\s*["']?([^"')\s]+)/g,
];

// A `srcset` holds several addresses, each with a size after it.
const SRCSET = /\ssrcset="([^"]*)"/g;

// A script that sits in the page itself, with no file of its own.
const INLINE_SCRIPT = /<script\b(?![^>]*\ssrc=)[^>]*>([\s\S]*?)<\/script>/g;

// An address that loads nothing: a picture written out in place, or
// a spot in the same page.
const LOADS_NOTHING = /^(data:|#)/;

// What a script would need in order to reach another site: a way to
// send a request, or an address with a host in a string.
const SCRIPT_REACHES_OUT = [
  /\bfetch\s*\(/,
  /XMLHttpRequest/,
  /sendBeacon/,
  /WebSocket/,
  /EventSource/,
  /\bimport\s*\(/,
  /new Image\b/,
  /["'`](?:[a-z][a-z0-9+.-]*:)?\/\/[^"'`\s]/i,
];

const LINK = /<a\b[^>]*?\shref="([^"]*)"/g;

// ---- Reading ----------------------------------------------------------

process.chdir(REPO_DIR);

// The Markdown files that are pages, as paths from the repo's root.
function pagePaths() {
  const docs = readdirSync(DOCS_DIR)
    .filter((file) => file.endsWith(".md"))
    .filter((file) => file !== NOT_A_PAGE)
    .map((file) => posix.join(DOCS_DIR, file));

  return [HOME_PAGE, ...docs];
}

function headingsOf(path) {
  const text = readFileSync(path, "utf8").replace(FENCE, "");

  return [...text.matchAll(HEADING)].map((match) => {
    return slugOf(match[1].replace(/[`*_]/g, ""));
  });
}

// Every link and picture in a Markdown file, as written.
function addressesOf(path) {
  const md = new MarkdownIt({ html: true });
  const found = [];

  const walk = (tokens) => {
    for (const token of tokens) {
      if (token.children) {
        walk(token.children);
      }

      if (token.type === "link_open") {
        found.push(token.attrGet("href"));
      }

      if (token.type === "image") {
        found.push(token.attrGet("src"));
      }
    }
  };

  walk(md.parse(readFileSync(path, "utf8"), {}));

  return found;
}

// Every table in a Markdown file: its columns, its rows as objects
// keyed by column, and the line it starts on. Each cell is the
// Markdown as written.
function tablesOf(path) {
  const md = new MarkdownIt({ html: true });
  const tokens = md.parse(readFileSync(path, "utf8"), {});
  const tables = [];
  let table = null;
  let row = null;

  tokens.forEach((token, index) => {
    if (token.type === "table_open") {
      table = { line: token.map[0] + 1, columns: [], rows: [] };
      tables.push(table);
    }

    if (token.type === "tr_open") {
      row = [];
    }

    if (token.type === "th_open") {
      table.columns.push(tokens[index + 1].content.trim());
    }

    if (token.type === "td_open") {
      row.push(tokens[index + 1].content.trim());
    }

    if (token.type !== "tr_close") {
      return;
    }

    // The header's own row holds no cells of this kind.
    if (row.length === 0) {
      return;
    }

    const cells = row;

    table.rows.push(Object.fromEntries(
      table.columns.map((column, at) => [column, cells[at] ?? ""]),
    ));
  });

  return tables;
}

function isCountryTable(table) {
  return COUNTRY_COLUMNS.every((column) => table.columns.includes(column));
}

function isFile(path) {
  if (!existsSync(path)) {
    return false;
  }

  return statSync(path).isFile();
}

// ---- Markdown ---------------------------------------------------------

const pages = pagePaths();

function problemWith(address, path) {
  if (SCHEME.test(address)) {
    return null;
  }

  const [file, fragment] = address.split("#");
  const target = file === ""
    ? path
    : posix.normalize(posix.join(dirname(path), file));

  if (!existsSync(target)) {
    return `${path}: "${address}" points at nothing`;
  }

  if (fragment === undefined) {
    return null;
  }

  if (!target.endsWith(".md")) {
    return null;
  }

  if (!headingsOf(target).includes(fragment)) {
    return `${path}: "${address}" names no heading in ${target}`;
  }

  return null;
}

test("every relative link and picture points at something", () => {
  const problems = pages.flatMap((path) => {
    return addressesOf(path)
      .map((address) => problemWith(address, path))
      .filter((problem) => problem !== null);
  });

  assert.deepEqual(problems, []);
});

test("the README is a page, and so is the list of docs", () => {
  assert.ok(pages.includes(HOME_PAGE));
  assert.ok(pages.includes("docs/README.md"));
});

test("every page the list of docs names is there, and the reverse", () => {
  const listed = addressesOf("docs/README.md")
    .filter((address) => address.endsWith(".md"))
    .map((address) => posix.join(DOCS_DIR, address))
    .sort();
  const present = pages
    .filter((path) => path.startsWith(`${DOCS_DIR}/`))
    .filter((path) => path !== "docs/README.md")
    .sort();

  assert.deepEqual(listed, present);
});

// ---- Countries --------------------------------------------------------

// A table of countries, as the rows it should hold for signs/.
function rowsFor(signs) {
  return signs.map((sign) => {
    return {
      id: sign.id,
      shape: sign.shape,
      country: sign.name,
      speedLimit: SPEED_LIMIT_WORDS[sign.speedLimit],
      distance: DISTANCE_WORDS[sign.distance],
    };
  });
}

// The rows a table of countries does hold. The icon's words end with
// the shape's name, such as "Green rounded square".
function rowsIn(table, signs) {
  return table.rows.map((row) => {
    const icon = row.Sign.match(ICON) ?? [];
    const sign = signs.find((one) => one.id === icon[2]);
    const shape = sign?.shape ?? "";
    const words = (icon[1] ?? "").toLowerCase();

    return {
      id: icon[2],
      shape: words.endsWith(shape) ? shape : words,
      country: row.Country,
      speedLimit: row["Speed limit"],
      distance: row.Distance,
    };
  });
}

function byId(one, other) {
  return one.id.localeCompare(other.id);
}

const expectedRows = rowsFor(countrySigns()).sort(byId);

function countryTablesOf(path) {
  return tablesOf(path).filter(isCountryTable);
}

test("the README has a table of countries", () => {
  assert.ok(
    countryTablesOf(HOME_PAGE).length > 0,
    `${HOME_PAGE} has no table with the columns Sign and Country`,
  );
});

test("every table of countries matches the files in signs/", () => {
  const signs = countrySigns();

  for (const path of pages) {
    for (const table of countryTablesOf(path)) {
      assert.deepEqual(rowsIn(table, signs).sort(byId), expectedRows,
        `${path}, line ${table.line}`);
    }
  }
});

// ---- The built site ---------------------------------------------------

async function buildSite() {
  const eleventy = new Eleventy(".", "site/_site", {
    configPath: "site/eleventy.config.js",
    quietMode: true,
  });

  return eleventy.toJSON();
}

// A page's own folder in the site, such as "docs/guide/".
function folderOf(url) {
  return url.replace(/^\//, "").replace(/index\.html$/, "");
}

// Where an address on a page leads, from the site's root. The root
// itself is "".
function targetOf(page, address) {
  const path = posix.normalize(
    posix.join(folderOf(page.url), address.split(/[?#]/)[0]),
  );

  if (path === ".") {
    return "";
  }

  if (path === "./") {
    return "";
  }

  return path;
}

// Where a file of the built site comes from in the repo.
function sourceOf(sitePath) {
  if (COPIED.some((folder) => sitePath.startsWith(folder))) {
    return sitePath;
  }

  return join(STATIC_DIR, sitePath);
}

function addressesIn(html, patterns) {
  return patterns.flatMap((pattern) => {
    return [...html.matchAll(pattern)].map((match) => match[1]);
  });
}

function srcsetAddressesIn(html) {
  return addressesIn(html, [SRCSET]).flatMap((list) => {
    return list.split(",").map((entry) => entry.trim().split(/\s+/)[0]);
  });
}

// Every address a piece of HTML or CSS loads a file from.
function loadsIn(text) {
  const addresses = [
    ...addressesIn(text, LOADS),
    ...srcsetAddressesIn(text),
  ];

  return addresses.filter((address) => !LOADS_NOTHING.test(address));
}

function isOffSite(address) {
  if (SCHEME.test(address)) {
    return true;
  }

  return address.startsWith("//");
}

function inlineScriptsIn(html) {
  return addressesIn(html, [INLINE_SCRIPT]);
}

function reachesOut(script) {
  return SCRIPT_REACHES_OUT.some((pattern) => pattern.test(script));
}

const built = await buildSite();

const folders = built.map((page) => folderOf(page.url));

test("the site is built", () => {
  assert.ok(built.length > 0);
  assert.ok(folders.includes(""), "there is no front page");
});

test("every built page came from README.md or docs/", () => {
  const expected = pages.map((path) => `./${path}`).sort();
  const sources = built.map((page) => page.inputPath).sort();

  assert.deepEqual(sources, expected);
});

test("every page has a folder address", () => {
  for (const page of built) {
    assert.match(page.url, /\/$/, `${page.inputPath} is at ${page.url}`);
  }

  assert.ok(folders.includes("docs/"));
  assert.ok(folders.includes("docs/guide/"));
});

test("no comment block is left in a built page", () => {
  for (const page of built) {
    assert.doesNotMatch(page.content, /<!--\s*\/?repaved:/,
      `${page.inputPath} still shows a block`);
  }
});

test("no built page loads anything from another site", () => {
  const problems = [];

  for (const page of built) {
    for (const address of loadsIn(page.content)) {
      if (isOffSite(address)) {
        problems.push(`${page.inputPath} loads ${address}`);
      }
    }
  }

  assert.deepEqual(problems, []);
});

test("the stylesheet loads nothing from another site", () => {
  const css = readFileSync(join(STATIC_DIR, "repaved.css"), "utf8");

  assert.doesNotMatch(css, /@import/);

  for (const address of loadsIn(css)) {
    assert.ok(!isOffSite(address), `repaved.css loads ${address}`);
    assert.ok(isFile(join(STATIC_DIR, address)),
      `repaved.css loads ${address}, which is not there`);
  }
});

test("no script can reach another site", () => {
  const script = readFileSync(join(STATIC_DIR, "repaved.js"), "utf8");

  assert.ok(!reachesOut(script), "repaved.js can reach another site");

  for (const page of built) {
    for (const inline of inlineScriptsIn(page.content)) {
      assert.ok(!reachesOut(inline),
        `a script in ${page.inputPath} can reach another site`);
    }
  }
});

test("the check for reaching out catches what it should", () => {
  assert.deepEqual(
    loadsIn('<img srcset="a.png 1x, https://a.test/b.png 2x">'),
    ["a.png", "https://a.test/b.png"],
  );
  assert.deepEqual(loadsIn('<object data="//a.test/x.svg">'),
    ["//a.test/x.svg"]);
  assert.deepEqual(loadsIn("a{background:url(https://a.test/x.png)}"),
    ["https://a.test/x.png"]);
  assert.deepEqual(loadsIn('<p style="clip-path: url(#spot)">'), []);
  assert.ok(isOffSite("//a.test/x.svg"));
  assert.ok(!isOffSite("../fonts/figtree.woff2"));
  assert.ok(reachesOut('new Image().src = "//a.test/p.gif"'));
  assert.ok(reachesOut("navigator.sendBeacon(where)"));
  assert.ok(!reachesOut("// A comment is not an address."));
});

test("every file a built page loads is there", () => {
  const problems = [];

  for (const page of built) {
    for (const address of loadsIn(page.content)) {
      const path = targetOf(page, address);

      if (!isFile(sourceOf(path))) {
        problems.push(`${page.inputPath} loads ${address}`);
      }
    }
  }

  assert.deepEqual(problems, []);
});

test("every link inside the site lands on something", () => {
  const problems = [];

  for (const page of built) {
    for (const address of addressesIn(page.content, [LINK])) {
      if (SCHEME.test(address)) {
        continue;
      }

      if (address.startsWith("#")) {
        continue;
      }

      const path = targetOf(page, address);

      if (folders.includes(path)) {
        continue;
      }

      if (isFile(sourceOf(path))) {
        continue;
      }

      problems.push(`${page.inputPath} links to ${address}`);
    }
  }

  assert.deepEqual(problems, []);
});

test("every #link on a built page has its anchor", () => {
  const problems = [];

  for (const page of built) {
    for (const address of addressesIn(page.content, [LINK])) {
      if (!address.startsWith("#")) {
        continue;
      }

      if (!page.content.includes(`id="${address.slice(1)}"`)) {
        problems.push(`${page.inputPath} links to ${address}`);
      }
    }
  }

  assert.deepEqual(problems, []);
});
