# Docs

Pages for drivers. GitHub shows them as they are, and the site is built
from them. They arrive with the `site/v1` branch.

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
- When a feature lands, its pull request updates the page here and the
  README's status line.

Notes for builders do not go here. They go in the folder's `AGENTS.md`,
in [DECISIONS.md](../DECISIONS.md) or in [ROADMAP.md](../ROADMAP.md).
