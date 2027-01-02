# Country signs

**Status: planned for 0.3 and later.** The sign files and this site
use these rules now. The app does not exist yet.

Repaved borrows its turn sign and its icon from the country you are
driving in. Here is how it picks one, and how to add yours.

<!-- repaved:signs {
  "layout": "row",
  "hint": "Pick one. This page changes the same way the app does."
} -->

| Sign | Country | Speed limit | Distance |
| --- | --- | --- | --- |
| ![Green rounded square](brand/icons/us.svg) | United States | White box | Miles |
| ![Blue circle](brand/icons/uk.svg) | United Kingdom | Red ring | Miles |
| ![Yellow squircle](brand/icons/de.svg) | Germany | Red ring | Kilometers |
| ![Green teardrop](brand/icons/au.svg) | Australia | Red ring | Kilometers |
| ![Blue route marker](brand/icons/jp.svg) | Japan | Red ring | Kilometers |

<!-- /repaved:signs -->

## How it picks

1. If you chose a sign in **Settings > Look > Signs**, that one wins.
2. Otherwise it checks the GPS position against country borders stored
   on the head unit. Nothing is sent.
3. It waits until you are 1 mile (2 km) past a border, so a road that
   follows the line does not make it flicker.
4. With no GPS yet, it keeps the last country it knew.

## What changes

| Part | With each country |
| --- | --- |
| Turn sign | Color and border |
| Speed limit | A white box in the United States, a red ring in the others |
| Distance | Miles or kilometers |
| Icon in the app grid | Color and outline |
| Day and night colors | Never. The map and cards stay the same everywhere. |

## Add a country

Each country is one file in [`signs/`](../signs/). Copy the closest
one, change the values and open a pull request with a photo of a real
sign, or a link to the country's official sign rules.

The plain fields look like this:

```json
{
  "id": "nl",
  "name": "Netherlands",
  "shape": "rounded square",
  "country": true,
  "speedLimit": "ring",
  "distance": "km",
  "timeZones": ["Europe/Amsterdam"]
}
```

| Field | What it means |
| --- | --- |
| `id` | The file's name without `.json` |
| `name` | The country's name in English |
| `shape` | The shape's name, for people |
| `country` | `true` for a country |
| `speedLimit` | `box` for a white box, `ring` for a red ring |
| `distance` | `mi` or `km` |
| `timeZones` | How this site guesses where you are. No two files may claim the same one. |

Two more fields hold the look. Copy their layout from the file you
started with.

| Field | What it holds |
| --- | --- |
| `colors` | Nine colors: the turn sign and its lettering, the icon's background and its long shadow, the plate inside the icon and its R, links and quiet bands on this site, and the dashed road line |
| `art` | The icon's shapes, in a box 512 wide and 512 tall: one path for the plate and one for its border, then the shadow, the R and its dashed line, with a width for each of the two lines |

Keep the plate and its border inside the middle of the box, so a round
mask cannot cut them.

Then redraw the icons and run the check. Run these from the `site/`
folder:

```bash
npm ci
```

```bash
npm run icons
```

```bash
npm test
```

The check fails if the lettering is hard to read against the sign
(below 4.5:1 contrast), if a field is missing, or if two files claim
one time zone.

## The icon outside Repaved

Android's own screens show one icon that the app can swap only for
another one it shipped with. That swap can close the app or drop a
shortcut, so Repaved never does it by itself. Tap **Use this icon
everywhere** to do it once.

<!-- repaved:advice -->

**Never put the home screen entry on a swappable icon.** Switching it
off can make Android forget that Repaved is your home app. Only the
app list entry may change.

<!-- /repaved:advice -->
