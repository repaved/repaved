# The site

The tooling behind repaved.app. It turns the same Markdown that GitHub
shows into the website, with Eleventy and
[markdown-it-comment-blocks](https://github.com/nikolowry/markdown-it-comment-blocks).
The setup is adapted from
[hermes-onsite](https://github.com/saxby-tools/hermes-onsite), at
commit `9e305ce`.

## The one rule

Every page is a Markdown file that reads as plain Markdown on GitHub.
Anything only the site needs goes in an HTML comment block. No front
matter.

## Commands

Run these from `site/`. They need Node 22 or later and nothing else.

```bash
npm ci
```

```bash
npm test
```

```bash
npm run build
```

```bash
npm run serve
```

- `npm test` runs every `*.test.js` file here. The list of what it
  catches is under [Tests](#tests).
- `npm run build` writes the site to `site/_site/`, which Git ignores.
- `npm run serve` builds it, serves it at `http://localhost:8772/` and
  rebuilds when a file changes. If the port is taken, run
  `./build.sh --serve --port=8773`.
- `npm run icons` redraws `docs/brand/icons/` from `signs/`. Run it
  after changing a sign file.
- `./app-icons.sh` remakes `favicon.ico` and the PNG icons in
  `static/` from the United States icon. It needs `rsvg-convert` and
  ImageMagick. Run it only when that sign changes. `npm test` fails
  until you do, because the script records which icon it drew from.

Pull requests run the tests and the build in
`.github/workflows/pages.yml`. A push to `main` deploys the site.

It costs four dev dependencies, pinned exact: Eleventy, EJS,
markdown-it and markdown-it-comment-blocks. With their own
dependencies, `npm ci` installs 117 packages. None of them ships to a
reader's browser.

Two copies of markdown-it are installed, because Eleventy brings an
older one of its own, 14.5.0. That copy renders nothing. The config
hands Eleventy the pinned 15.3.0 with `setLibrary`, so the pages and
the tests go through the same version. Keep that line when you change
the config. Without it the pages fall back to the older copy, and a
page could render one way in a test and another on the site.

## What goes where

- Layouts, components, styles, scripts and packages live here. Page
  text lives in `README.md` and `docs/`.
- The site's own words live in `words.json`: menus, buttons, labels
  for screen readers and what each drawing shows. No layout, component
  or script holds a word of its own. The words inside the drawn
  driving screen are in `components/screens/drive-words.json`, because
  they change with the country.
- `README.md` is the front page. Niko owns its wording.
- Country colors, shapes and units come from `signs/*.json`. Never
  repeat one in the stylesheet.
- One stylesheet, one script, no bundler. Nothing loads from another
  site, fonts included.
- Only `README.md` and the pages in `docs/` are pages. Every other
  Markdown file in the repo is skipped, every `AGENTS.md` too.

| File | What it does |
| --- | --- |
| `eleventy.config.js` | Layouts, addresses, titles and what is copied or skipped |
| `build.sh` | Runs Eleventy from the repo's root |
| `themes.js` | Turns `signs/` into each page's colors and time zones |
| `words.json`, `words.js` | The site's own words, and the helper that fills their blanks |
| `icons.js` | Draws `docs/brand/icons/` from `signs/` |
| `app-icons.sh`, `app-icons.sha256` | Makes the PNG icons, and records the icon they were made from |
| `plugins/md-links.js` | Links between pages, and out to GitHub |
| `plugins/md-marks.js` | Anchors, the status box, tables and code blocks |
| `plugins/md-screens.js` | Swaps a `drive-` picture for the live screen |
| `components/` | A `.ejs`, and often a `.js`, per comment block |
| `components/screens/` | The driving screen and its words |
| `components/asides/` | Drawings for the `steps` block |
| `layouts/` | `home.ejs`, `guide.ejs`, `page.ejs` and their shared parts |
| `static/` | Copied to the site's root as it is |

## Pages

| Markdown | Address | Layout |
| --- | --- | --- |
| `README.md` | `/` | `home.ejs` |
| `docs/README.md` | `/docs/` | `page.ejs` |
| `docs/guide.md` | `/docs/guide/` | `guide.ejs` |
| Any other page in `docs/` | `/docs/<name>/` | `page.ejs` |

The layout, address and title come from `eleventy.config.js`. The
title is the file's first heading. The description is the page's
first paragraph of plain text.

- `home.ejs` puts everything before the first `##` in the hero. The
  first paragraph, all in bold, is the headline. Each `##` section is
  a band: a tour sits on asphalt, the country picker on the tint, the
  one before last on the sign's color, and the last one, "License,"
  in the footer.
- `guide.ejs` puts the title and the first plain paragraph on the
  sign. The first `##` section shares that colored band and the last
  one sits on the tint.
- `page.ejs` draws the menu from the list in `docs/README.md`, and
  "On this page" from the page's `##` headings.

Links between Markdown files are rewritten to point at the pages. A
relative link to anything else in the repo points at that file on
GitHub.

## What plain Markdown gets for free

| Write | The site draws |
| --- | --- |
| Any heading | The same anchor GitHub gives it |
| A paragraph that opens with a bold "Status:" | The status box |
| A table | A table that scrolls sideways on a phone, labeled with its heading and its columns |
| A fenced code block | A framed block |
| A `bash` block | The same, with a Copy button |
| A picture named `drive-<country>.webp`, alone in its paragraph | The live driving screen |

A live screen is drawn from `components/screens/drive.ejs`, with the
words in `drive-words.json` and the units in the sign file.
`drive-us.webp` follows the visitor's country. Any other stays in its
own country, to show a border being crossed. A visitor who is already
there sees the United Kingdom instead, or Germany if they are in the
United Kingdom.

## Comment blocks

The namespace is `repaved`. A mistake in a block stops the build and
names the file and line. Do not soften that. Each component's own
file lists its options at the top.

| Block | Wraps | On the site |
| --- | --- | --- |
| `github-only` | Anything | Draws nothing |
| `tour` | `###` headings, each with a picture and a caption | One screen with a tab per heading |
| `signs` | The table of countries | The country picker, beside a close-up of the turn sign. `{"layout": "row"}` draws the plain row of icons |
| `features` | A list with bold leads | Cards, each with a crop of a screen. `crops` names them in order |
| `milestones` | The version table | Stops along a dashed road |
| `callouts` | A picture, then a numbered list | The picture with numbered markers. `at` holds each marker's `[left, top]` in percent |
| `steps` | `###` headings with text | Numbered steps with an aside on the right. `asides` names a drawing by step number |
| `keys` | A table of keys | Key caps with what each does. An arrow key's arrow is drawn. |
| `advice` | A paragraph | The yellow diamond warning |
| `faq` | `###` headings with text | Items that open and close, the first one open |
| `swatches`, `specimen`, `scale`, `sample` | Tables and short samples | Live samples, for `docs/design.md` only |

To add one, add `name.ejs` to `components/` to draw it, and `name.js`
to turn the block into the template's data if it needs more than the
block itself.

## Rules

- CSS classes use single hyphens and at most one `__`, such as
  `screen__map`.
- Targets are at least 44 pixels, and every control has the 3-pixel
  focus ring.
- With reduced motion, use a `1ms` duration, never `0s` or `none`.
- With the script off, every block still shows all of its content.
- Each page works at 390 pixels wide without scrolling sideways.
- A token added to the stylesheet is added to `docs/design.md` in the
  same commit.
- Never put an address of a file in a CSS custom property. Browsers
  disagree on which folder it is read from. `themes.js` shows the way
  around it.

## Tests

`npm test` fails when:

- `sign-ink` on `sign`, `link` on `paper`, or `link` on `tint` drops
  below 4.5:1 in any sign file;
- a sign file lacks a field, or two files claim one time zone;
- a country has no words in `components/screens/drive-words.json`;
- a file in `docs/brand/icons/` differs from what `icons.js` draws;
- the United States icon has changed since `./app-icons.sh` last ran;
- a table of countries in a page does not match `signs/`, inside a
  `signs` block or not, or the README has no such table;
- a token in the stylesheet is missing from `docs/design.md`, or a
  color there differs from the stylesheet;
- a relative link or picture in the Markdown points at nothing;
- `docs/README.md` leaves out a page, or lists one that is not there;
- the built site has a page that did not come from `README.md` or
  `docs/`, such as an `AGENTS.md`;
- a built page or the stylesheet loads a file from another site, or
  either script has a way to reach one;
- a built page links to a page of the site that is not there.

What it cannot check is how a page looks. After a change to a layout,
a component or the stylesheet, open every page at 1440 and 390 pixels
wide, in more than one country, with the keyboard alone and with the
script off.

## Not yours

Never set a custom domain, add a `CNAME` file or touch DNS. Niko points
repaved.app here himself. Until then the site is at
`https://repaved.github.io/repaved/`.
