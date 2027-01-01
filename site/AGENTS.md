# The site

The tooling behind repaved.app. It turns the same Markdown that GitHub
shows into the website, with Eleventy and
[markdown-it-comment-blocks](https://github.com/nikolowry/markdown-it-comment-blocks).

**Not built yet.** Version 1 is one job on one branch, `site/v1`. The
brief is `.scratch/briefs/site-v1/BRIEF.md`. Until that branch is
merged, nobody else adds files here or in `docs/`.

## The one rule

Every page is a Markdown file that reads as plain Markdown on GitHub.
Anything only the site needs goes in an HTML comment block. No front
matter.

## What goes where

- Layouts, components, styles, scripts and packages live here. Page text
  lives in `README.md` and `docs/`.
- `README.md` is the front page. Niko owns its wording.
- Country colors, shapes and units come from `signs/*.json`. Never
  repeat one in the stylesheet.
- One stylesheet, one script, no bundler. Nothing loads from another
  site, fonts included.
- Only `README.md` and the pages in `docs/` are pages. Every other
  Markdown file in the repo is skipped, every `AGENTS.md` too.

## Rules

- The namespace for comment blocks is `repaved`. A mistake in a block
  stops the build. Do not soften that.
- CSS classes use single hyphens and at most one `__`, such as
  `screen__map`.
- Targets are at least 44 pixels, and every control has the 3-pixel
  focus ring.
- With reduced motion, use a `1ms` duration, never `0s` or `none`.
- With the script off, every block still shows all of its content.
- Each page works at 390 pixels wide without scrolling sideways.

## Not yours

Never set a custom domain, add a `CNAME` file or touch DNS. Niko points
repaved.app here himself. Until then the site is at
`https://repaved.github.io/repaved/`.
