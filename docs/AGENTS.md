# Docs

Pages for drivers. GitHub shows them as they are, and the site is built
from them.

| Page | What it is |
| --- | --- |
| `README.md` | The list of pages. It is also the site's docs menu. |
| `guide.md` | The driver's guide |
| `signs.md` | Country signs, and how to add a country |
| `design.md` | The design system, tested against the stylesheet |
| `screens/` | Pictures of the screens. Today they are drawings. |
| `brand/` | The banner, and the icons that `npm run icons` draws |

To see a change, run `npm ci` and then `npm run serve` from `site/`.
Before you push, run `npm test` there. It fails on a dead link, on a
page that is missing from the list, and on a table of countries that
does not match `signs/`. [site/AGENTS.md](../site/AGENTS.md) lists the
comment blocks.

- Write for someone who has never heard of Repaved, parked, with ten
  minutes.
- Open each page with a bold "Status:" line until the app does what the
  page says. No page says the app can do something it cannot do yet.
- Plain Markdown that reads well on GitHub. What only the site needs
  goes in a `<!-- repaved:name -->` comment block. No front matter.
- `docs/README.md` is the list of pages and the site's menu. Add a page
  to it in the same commit.
- Every picture has words that say what it shows.
- Pictures of screens come from the app once it has the screen. Until
  then they are drawings, and the page says so.
- A picture named `drive-<country>.webp`, alone in its paragraph, is
  drawn live on the site, so its turn sign follows the visitor.
- Never edit a file in `brand/icons/` by hand. Change the sign file
  and run `npm run icons` from `site/`.
- When a feature lands, its pull request updates the page here and the
  README's status line.

Notes for builders do not go here. They go in the folder's `AGENTS.md`,
in [DECISIONS.md](../DECISIONS.md) or in [ROADMAP.md](../ROADMAP.md).
