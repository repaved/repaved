# Design system

**Status: in use on this site.** The app does not exist yet, so its
screens here are drawings.

Repaved looks like road signs: big, plain, readable at a glance, and
different in every country.

This page is the reference and the test page. On the site, every token
and part below is drawn live from the stylesheet and the sign files,
so a change that breaks one shows here first. On GitHub it reads as
plain tables.

## How it sounds

- Plain words, short sentences and a ninth-grade reading level. Speak
  to the driver as "you."
- Say what it does before why it matters. "Keeps the map it has
  already shown" beats "intelligent caching."
- The tagline is "A new surface for the screen you already have." Use
  it whole.
- Never promise privacy. GPS plus the internet can never be fully
  private. List what leaves the car and where it goes.
- Lean into the road in the wording: pit stops, tolls, next exit, new
  territory. One nod per heading, and only where it still says what
  the thing is.
- No emoji and no exclamation points.

## How it looks

- **Nods, not pictures.** Borrow from road signs: big plain lettering,
  flat sign color, a dashed line. Do not draw gantries, dashboards or
  road scenes around it.
- **The product is the picture.** Lead with the launcher's own
  screens, large.
- **Flat color only.** The one shadow is the long one behind the plate
  in the icon.
- **Light only.** Dark bands use the asphalt colors.
- **Calm.** Two small motions, the wipe and the loading icon, and
  nothing that spins or glows.

## Signs

The icon is a road-shaped R on a sign. The sign takes its shape and
its colors from the country, and so do the turn sign, the speed limit
and distances. The map, the cards, the words and the layout never
change.

<!-- repaved:signs {
  "layout": "row",
  "hint": "Pick one. Every sample on this page follows it."
} -->

| Sign | Country | Speed limit | Distance |
| --- | --- | --- | --- |
| ![Green rounded square](brand/icons/us.svg) | United States | White box | Miles |
| ![Blue circle](brand/icons/uk.svg) | United Kingdom | Red ring | Miles |
| ![Yellow squircle](brand/icons/de.svg) | Germany | Red ring | Kilometers |
| ![Green teardrop](brand/icons/au.svg) | Australia | Red ring | Kilometers |
| ![Blue route marker](brand/icons/jp.svg) | Japan | Red ring | Kilometers |

<!-- /repaved:signs -->

Each sign is one file in [`signs/`](../signs/), and that is the only
place its colors and shapes are written down. The icons in
`docs/brand/icons/` are drawn from those files. [Country
signs](signs.md) says how to add one.

Rules for the icon:

- Never put one country's shape in another country's colors.
- Never redraw the R in type.
- Never show it smaller than 24 pixels.
- The orange diamond is for test builds only, so nobody mistakes one
  for a release. It is never in a picker.

![The test build icon: an orange diamond](brand/icons/detour.svg)

## Color

### Colors that follow the country

There are nine, and each sign file holds its own set. The site reads
them from the files, so they are not repeated here.

<!-- repaved:swatches {"from": "signs"} -->

| Token | Used for |
| --- | --- |
| `--sign` | The turn sign, guide signs, the main button and route markers |
| `--sign-ink` | Words, arrows and the border on `--sign` |
| `--tile` | The icon's background. Large flat fields only, never behind small text. |
| `--tile-shade` | The long shadow on `--tile`, and nothing else |
| `--plate` | The sign inside the icon |
| `--plate-ink` | The R and the border on `--plate` |
| `--link` | Links and small accents on paper or on the tint |
| `--tint` | A quiet band in the country's color |
| `--paint` | The dashed road line on asphalt. Decoration only. |

<!-- /repaved:swatches -->

`--sign-ink` on `--sign`, `--link` on paper and `--link` on `--tint`
must reach 4.5 to 1 in every file. The lowest today is Australia's
sign, at 5.3. `npm test` fails if one drops below.

One picture is drawn from the same files and follows the country too:
`--marker`, the outline of a route marker.

### Colors that stay the same

<!-- repaved:swatches -->

| Token | Value | Used for |
| --- | --- | --- |
| `--paper` | `#FFFFFF` | The page |
| `--ink` | `#14181D` | Text on paper and on the tint. 17.8 to 1 on paper. |
| `--ink-soft` | `#4C5763` | Quiet text. 7.4 to 1 on paper. |
| `--line` | `#D3D9DE` | Rules between sections |
| `--control` | `#76828E` | The edge of a quiet button, and table lines |
| `--asphalt` | `#1B2027` | Dark bands, the footer and code blocks |
| `--asphalt-2` | `#262D36` | A raised spot on asphalt, such as the Copy button |
| `--on-asphalt` | `#EEF1F5` | Text on asphalt. 14.5 to 1. |
| `--on-asphalt-soft` | `#B4BFCA` | Quiet text on asphalt. 8.8 to 1. |
| `--focus` | `#1F63D6` | The focus ring on paper. 5.5 to 1. |
| `--focus-asphalt` | `#8DB8FF` | The focus ring on asphalt. 8.1 to 1. |
| `--bezel` | `#0A0D10` | The frame around a picture of a screen |
| `--bezel-line` | `#39434F` | The thin edge of that frame on asphalt |
| `--map` | `#EEF0EE` | The map's own ground, behind a screen while it loads |
| `--caution` | `#FFC21A` | The warning diamond, in every country |
| `--key` | `#2B323B` | A key cap |
| `--key-ink` | `#F4F6F8` | The word on a key cap. 12.0 to 1. |
| `--key-top` | `#57626F` | The lit top edge of a key cap |
| `--key-base` | `#0D1013` | The shadow under a key cap |

<!-- /repaved:swatches -->

Paper and asphalt do most of the work. The tint is the quiet break
between them. The tile color is for posters and the icon.

### Focus

Every control shows a 3 pixel ring when the keyboard lands on it. The
ring's color is `--ring`, which changes with the ground: `--focus` on
paper and on the tint, `--focus-asphalt` on asphalt, and `--sign-ink`
on the sign's own color. On the tile color it is `--ink`.

## Type

Headings are Overpass, which is drawn from U.S. highway lettering.
Reading text is Figtree, the launcher's own font. Commands are
Overpass Mono.

<!-- repaved:specimen -->

| Class | Sample |
| --- | --- |
| `type-display` | Next exit, your dashboard |
| `type-h1` | Reads like the road outside |
| `type-h2` | The tolls, all posted |
| `type-h3` | Knows the closest exit |
| `type-lead` | A free, open-source car launcher for Android head units. |
| `type-body` | Ask for gas and the nearest station comes first. |
| `type-small` | Pick one. This page changes the same way the app does. |
| `type-code` | npm run icons |

<!-- /repaved:specimen -->

| Class | Size | Weight |
| --- | --- | --- |
| `type-display` | 40 to 88 pixels, with the window | 800 |
| `type-h1` | 36 to 52 pixels, with the window | 800 |
| `type-h2` | 28 to 36 pixels, with the window | 800 |
| `type-h3` | 22 pixels | 700 |
| `type-lead` | 21 pixels | 400 |
| `type-body` | 17 pixels | 400 |
| `type-small` | 15 pixels | 500 |
| `type-code` | 15 pixels | 500 |

| Token | Font | Size of the file |
| --- | --- | --- |
| `--font-sign` | Overpass, weights 100 to 900 | 40 KB |
| `--font-read` | Figtree, weights 300 to 900 | 19 KB |
| `--font-code` | Overpass Mono, weights 300 to 700 | 22 KB |

All three are under the SIL Open Font License. The site hosts them
itself, with each license beside its font in `site/static/fonts/`, so
a page never asks another company for one.

## Space

<!-- repaved:scale -->

| Token | Value |
| --- | --- |
| `--space-1` | 4px |
| `--space-2` | 8px |
| `--space-3` | 12px |
| `--space-4` | 16px |
| `--space-5` | 24px |
| `--space-6` | 40px |
| `--space-7` | 72px |
| `--space-8` | 120px |

<!-- /repaved:scale -->

| Token | Value | Used for |
| --- | --- | --- |
| `--column` | 1240px | The widest a page's content gets |
| `--column-wide` | 1328px | The widest the tour gets |
| `--gutter` | 24px | The space at each side of the column. 16 pixels on a phone. |
| `--band` | 64 to 120 pixels, with the window | The space above and below a band |

## Corners

<!-- repaved:scale {"shows": "corners"} -->

| Token | Value | Used for |
| --- | --- | --- |
| `--radius-sm` | 8px | Code blocks, key caps and small boxes |
| `--radius-md` | 14px | Signs and buttons |
| `--radius-lg` | 27px | Anything that shows the launcher's own cards |

<!-- /repaved:scale -->

## Motion

There are two motions, and both are paint going down on a road.

The first is the wipe. A new screen is laid down left to right behind
a dashed line of road paint. The [front page](../README.md) uses it in
the tour.

| Token | Value | Used for |
| --- | --- | --- |
| `--wipe` | 600ms | One screen laid over another |
| `--wipe-first` | 1000ms | The first screen, when the page opens |
| `--wipe-wait` | 350ms | The pause before that first one |
| `--wipe-ease` | cubic-bezier(0.45, 0, 0.2, 1) | Every wipe |
| `--loader-pass` | 1700ms | One pass of paint along the loading icon's line |

The tour plays by itself, has a Pause button, and stops for good when
someone picks a tab.

The second is the [loading icon](#loading-icon). Its center line is
painted dash by dash, over and over, for as long as something loads.

For a reader who asked their device for less motion, nothing moves:
the tour never plays, a new screen lands at once, and the loading icon
is a still icon with its line fully painted.

## Parts

### Status box

A paragraph that opens with a bold "Status:" is boxed. Every page
opens with one until the app does what the page says.

**Status: an example.** This is how a status line looks on the site.

### Guide sign

A highway guide sign, for the one thing a section must say: a name of
one to four words, and at most one more line. It is rare on purpose.
The bordered panel belongs to the launcher's turn sign, so a page
uses it once at most.

<!-- repaved:sample {"of": "sign"} -->

**Home screen**

Your apps, A to Z

<!-- /repaved:sample -->

### Button

A link that looks like a sign you can press. Its label starts with a
verb. A view has one main button, and everything beside it is quiet.
Hover draws the sign's border.

<!-- repaved:sample {"of": "buttons"} -->

- [Read the guide](guide.md)
- [See the code](https://github.com/repaved/repaved)

<!-- /repaved:sample -->

### Country picker

It lets a visitor choose whose signs the site wears. It starts from
the browser's time zone, worked out on the device, and never looks up
an address. The choice is remembered in the browser only. The row of
icons under [Signs](#signs) is one, and the [front
page](../README.md) has the other kind, with names.

### Route marker

A marker behind a number, for things that happen in order. Its outline
follows the country, as the icon's does.

<!-- repaved:steps -->

### Make it your home screen

Open Repaved and tap **Set as home**.

### Say yes to two questions

Without them the map cannot follow you.

<!-- /repaved:steps -->

### Key cap

A physical button, for instructions that involve real keys or a
control knob. Never use it for something on the screen.

<!-- repaved:keys -->

| Key | What it does |
| --- | --- |
| ← → | Move the ring |
| Enter | Open what is inside the ring |

<!-- /repaved:keys -->

### Warning

A yellow diamond with one or two sentences. The first sentence is
bold and says what to do. It is only for something that can go wrong,
and the diamond stays yellow in every country, so a warning never
looks like branding.

<!-- repaved:advice -->

**Do this parked.** Nothing here can wait for a red light.

<!-- /repaved:advice -->

### Road line

The painted center line. It is yellow in the United States and white
in the other countries. It goes on asphalt, edge to edge, and never on
paper.

<!-- repaved:sample {"of": "road"} /-->

### Loading icon

The sign sits still while its center line is painted, dash by dash.
It is 80 pixels, the size of one icon in the app grid, and never
larger. There are no splash screens. With less motion asked for, it
is a still icon.

<!-- repaved:sample {"of": "loader"} /-->

### Screen

A drawing of the launcher with directions running. Its turn sign,
speed limit and distances follow the country.

![Directions running. The next turn is in a sign at the top left, with music and weather on the right.](screens/drive-us.webp)

### Table

| Version | Brings |
| --- | --- |
| 0.1 | Map |
| 0.3 | Home screen |

### Code block

Shell blocks get a Copy button when the script is running.

```bash
npm test
```

## Writing pages

Every page is a Markdown file that must read plainly on GitHub. What
only the site needs goes in an HTML comment block, which GitHub hides.
[site/AGENTS.md](../site/AGENTS.md) lists the blocks and says how to
build the site.
