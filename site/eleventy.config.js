// Builds the Repaved site from the same Markdown GitHub shows.
//
// No Markdown file carries front matter, because GitHub would show it
// as a table. Each page's layout, address and title come from here
// instead. The repo's README.md is the front page, docs/guide.md is
// the driver's guide, and every other page in docs/ is a docs page.
// The title is the file's first heading. Every page gets a folder
// address: `docs/guide.md` becomes `docs/guide/`, and
// `docs/README.md` becomes `docs/`.
//
// Components live in site/components as a pair of files: `name.ejs`
// draws it and `name.js` turns the block into the template's data.
// A comment block such as `<!-- repaved:name {...} -->` picks one.
// Every template also gets the site's own words, from words.json.
//
// Everything the site needs stays in this folder. Run it from here
// with `npm run build`. The script steps up to the repo's root, which
// is Eleventy's input. Adapted from the config of hermes-onsite, at
// commit 9e305ce.

import { existsSync, readdirSync, readFileSync } from "node:fs";
import { basename, join } from "node:path";
import { pathToFileURL } from "node:url";

import ejs from "ejs";
import MarkdownIt from "markdown-it";
import commentBlocks from "markdown-it-comment-blocks";

import { screenTemplates, drawScreen } from "./components/screens.js";
import mdLinks, { folderOf, rootOf } from "./plugins/md-links.js";
import mdMarks from "./plugins/md-marks.js";
import mdScreens from "./plugins/md-screens.js";
import {
  allSigns,
  countrySigns,
  DEFAULT_SIGN,
  themeCss,
  zoneMap,
} from "./themes.js";
import { fill, words } from "./words.js";

// ---- Constants --------------------------------------------------------

const NAMESPACE = "repaved";

const SITE_NAME = "Repaved";

// Where the site will live once Niko points the domain at it. Until
// then GitHub serves it at https://repaved.github.io/repaved/. Every
// link inside the site is relative, so it works at both. Only the
// share tags use this address.
const SITE_URL = "https://repaved.app/";

const REPO_URL = "https://github.com/repaved/repaved";

const SOURCE_BRANCH = "main";

const SOURCE_URL = `${REPO_URL}/blob/${SOURCE_BRANCH}/`;

const HOME_PAGE = "./README.md";

const GUIDE_PAGE = "./docs/guide.md";

// The list of docs pages. It is also the menu beside every docs page.
const DOCS_LIST = "docs/README.md";

// The picture that GitHub shows at the top of the README. Links to
// the site show it too.
const SHARE_PICTURE = "docs/brand/banner.png";

// Which masthead link a page lights up.
const SECTION_HOME = "home";

const SECTION_DOCS = "docs";

const SECTION_GUIDE = "guide";

const COMPONENTS_DIR = "site/components";

// Copied as they are. The pages point at the pictures of the screens,
// the banner and the icons.
const PASSTHROUGH = [
  "docs/brand",
  "docs/screens",
];

// Everything that is not a page. Only README.md and the pages in
// docs/ are pages. Links to the rest go to GitHub.
const IGNORES = [
  "site/**",
  "signs/**",
  "app/**",
  "roadbase/**",
  "scenarios/**",
  ".github/**",
  ".claude/**",
  ".scratch/**",
  "**/AGENTS.md",
  "CREDITS.md",
  "DECISIONS.md",
  "ROADMAP.md",
];

// An ignore that names a file in every folder, not one path.
const ANYWHERE = /^\*\*\//;

// Edits to these rebuild the site while `npm run serve` is running.
const WATCHED = [
  "site/components",
  "site/layouts",
  "site/plugins",
  "site/static",
  "signs",
];

// A line of the docs list: "- [Title](file.md): what it is."
const DOCS_LINE = /^- \[([^\]]+)\]\(([^)]+\.md)\)/gm;

const COMMENT = /<!--[\s\S]*?-->/g;

// What a line of Markdown opens with when it is not running text.
const NOT_PROSE = /^(#|\*\*|!\[|\||-|\d+\.|```|<)/;

// ---- Components -------------------------------------------------------

async function loadPrepare(name) {
  const path = join(COMPONENTS_DIR, `${name}.js`);

  if (!existsSync(path)) {
    return (block) => block;
  }

  const module = await import(pathToFileURL(path).href);

  return module.default;
}

async function loadComponents() {
  const components = {};

  for (const file of readdirSync(COMPONENTS_DIR)) {
    if (!file.endsWith(".ejs")) {
      continue;
    }

    const name = basename(file, ".ejs");
    const path = join(COMPONENTS_DIR, file);
    const template = ejs.compile(readFileSync(path, "utf8"), {
      filename: path,
    });
    const prepare = await loadPrepare(name);

    components[name] = (block) => {
      return template({ ...prepare(block), words, fill });
    };
  }

  return components;
}

// ---- Page data --------------------------------------------------------

function repoPathOf(inputPath) {
  return inputPath.replace(/^\.\//, "");
}

function plainOf(markdown) {
  return markdown
    .replace(/`([^`]*)`/g, "$1")
    .replace(/\[([^\]]*)\]\([^)]*\)/g, "$1")
    .replace(/[*_]/g, "")
    .trim();
}

// The first heading, without the Markdown around it.
function titleOf(inputPath) {
  const text = readFileSync(inputPath, "utf8");
  const heading = text.match(/^#\s+(.+)$/m);

  if (!heading) {
    return SITE_NAME;
  }

  return plainOf(heading[1]);
}

// The page's first paragraph of running text, for search engines and
// link previews. The status line opens with bold, so it is passed
// over.
function summaryOf(inputPath) {
  const text = readFileSync(inputPath, "utf8").replace(COMMENT, "");

  const paragraph = text.split(/\n\s*\n/).find((part) => {
    if (part.trim() === "") {
      return false;
    }

    return !NOT_PROSE.test(part.trim());
  });

  if (!paragraph) {
    return SITE_NAME;
  }

  return plainOf(paragraph.replace(/\s+/g, " "));
}

function layoutOf(inputPath) {
  if (inputPath === HOME_PAGE) {
    return "home.ejs";
  }

  if (inputPath === GUIDE_PAGE) {
    return "guide.ejs";
  }

  return "page.ejs";
}

function sectionOf(inputPath) {
  if (inputPath === HOME_PAGE) {
    return SECTION_HOME;
  }

  if (inputPath === GUIDE_PAGE) {
    return SECTION_GUIDE;
  }

  return SECTION_DOCS;
}

// The site's address for a page, from the root, such as
// "docs/guide/". The front page's is "".
function addressOf(inputPath) {
  const folder = folderOf(repoPathOf(inputPath));

  if (folder === "") {
    return "";
  }

  return `${folder}/`;
}

function sourceOf(inputPath) {
  return SOURCE_URL + repoPathOf(inputPath);
}

// ---- Site data --------------------------------------------------------

// The pages listed in docs/README.md, in its order.
function readDocsMenu() {
  if (!existsSync(DOCS_LIST)) {
    return [];
  }

  const text = readFileSync(DOCS_LIST, "utf8");

  return [...text.matchAll(DOCS_LINE)].map(([, title, file]) => {
    const inputPath = `./docs/${file}`;

    return { title, inputPath, address: addressOf(inputPath) };
  });
}

// What the share picture shows, in the README's own words.
function readShareAlt() {
  const text = readFileSync(HOME_PAGE, "utf8");
  const picture = text.match(/!\[([^\]]*)\]\(docs\/brand\/banner\.png\)/);

  if (!picture) {
    return SITE_NAME;
  }

  return picture[1];
}

// ---- Config -----------------------------------------------------------

export default async function (eleventyConfig) {
  const components = await loadComponents();
  const signs = allSigns();
  const countries = countrySigns();

  eleventyConfig.addExtension("ejs", {
    compile: (input, inputPath) => {
      const template = ejs.compile(input, { filename: inputPath });

      return (data) => template(data);
    },
  });

  // Eleventy brings an older copy of markdown-it of its own. Hand it
  // the pinned one, so the pages are rendered by the same version the
  // tests use. `html` stays on, as in Eleventy's own setup: the
  // comment blocks are HTML comments.
  eleventyConfig.setLibrary("md", new MarkdownIt({ html: true }));

  eleventyConfig.amendLibrary("md", (md) => {
    md.use(commentBlocks, { namespace: NAMESPACE, components });
    md.use(mdLinks, {
      sourceUrl: SOURCE_URL,
      keep: PASSTHROUGH,
      skip: IGNORES
        .filter((glob) => !ANYWHERE.test(glob))
        .map((glob) => glob.replace(/\/\*\*$/, "")),
      skipNames: IGNORES
        .filter((glob) => ANYWHERE.test(glob))
        .map((glob) => glob.replace(ANYWHERE, "")),
    });
    md.use(mdMarks, { words });
    md.use(mdScreens, {
      signs: countries,
      follow: DEFAULT_SIGN,
      draw: drawScreen,
    });
  });

  for (const path of PASSTHROUGH) {
    eleventyConfig.addPassthroughCopy(path);
  }

  // The stylesheet, the script, fonts and icons sit at the site's
  // root.
  eleventyConfig.addPassthroughCopy({ "site/static": "/" });

  for (const glob of IGNORES) {
    eleventyConfig.ignores.add(glob);
  }

  for (const path of WATCHED) {
    eleventyConfig.addWatchTarget(path);
  }

  eleventyConfig.addGlobalData("siteName", SITE_NAME);
  eleventyConfig.addGlobalData("words", words);
  eleventyConfig.addGlobalData("docsName", fill(words.docsName, {
    name: SITE_NAME,
  }));
  eleventyConfig.addGlobalData("siteUrl", SITE_URL);
  eleventyConfig.addGlobalData("repoUrl", REPO_URL);
  eleventyConfig.addGlobalData("sharePicture", SHARE_PICTURE);
  eleventyConfig.addGlobalData("shareAlt", readShareAlt);
  eleventyConfig.addGlobalData("docsMenu", readDocsMenu);
  eleventyConfig.addGlobalData("defaultSign", DEFAULT_SIGN);
  eleventyConfig.addGlobalData("zones", zoneMap(countries));
  eleventyConfig.addGlobalData(
    "countries",
    countries.map((sign) => ({ id: sign.id, name: sign.name })),
  );
  eleventyConfig.addGlobalData("eleventyComputed", {
    layout: (data) => layoutOf(data.page.inputPath),
    summary: (data) => summaryOf(data.page.inputPath),
    canonical: (data) => SITE_URL + addressOf(data.page.inputPath),
    permalink: (data) => `${addressOf(data.page.inputPath)}index.html`,
    title: (data) => titleOf(data.page.inputPath),
    root: (data) => rootOf(data.page.inputPath),
    section: (data) => sectionOf(data.page.inputPath),
    source: (data) => sourceOf(data.page.inputPath),
    themeCss: (data) => themeCss(signs, rootOf(data.page.inputPath)),
    screens: (data) => {
      return screenTemplates(countries, rootOf(data.page.inputPath));
    },
  });

  return {
    dir: { input: ".", includes: "site/layouts", output: "site/_site" },
    templateFormats: ["md"],
    markdownTemplateEngine: false,
  };
}
