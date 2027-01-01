# Signs

One JSON file per country. This is the only place that holds a country's
colors, shapes, units and time zones. The app and the site both read
these files. Nothing else repeats them.

`detour.json` is not a country. It is the orange diamond for test
builds, so nobody mistakes one for a release. It has `"country": false`
and no units, and it never appears in a picker.

## Fields

| Field | What it means |
| --- | --- |
| `id` | The file name without `.json` |
| `name` | The country's name in English |
| `shape` | The shape's name, for people |
| `country` | `false` only for `detour` |
| `speedLimit` | `box` for a white box, `ring` for a red ring |
| `distance` | `mi` or `km` |
| `timeZones` | How the website guesses a visitor's country. The app uses GPS. |
| `colors` | Nine colors, listed below |
| `art` | Paths for the icon, in a 512 by 512 box, with two line widths |

| Color | Where it goes |
| --- | --- |
| `sign`, `sign-ink` | The turn sign and its words |
| `tile`, `tile-shade` | The icon's background and its long shadow |
| `plate`, `plate-ink` | The sign inside the icon, its border and its R |
| `link`, `tint` | Links and quiet bands on the website |
| `paint` | The dashed road line |

## Rules

- `sign-ink` on `sign`, `link` on white and `link` on `tint` must reach
  4.5:1. Every file passes today. The lowest is Australia's sign, at
  5.3.
- No two files claim the same time zone.
- Only the turn sign, speed limit, distances and our own icon follow the
  country. Map colors, cards, words and layout never do.
- Never put one country's shape in another country's colors.
- The R is never redrawn in type.
- Every file changes together. If you add a field, add it to all of them
  and to the site's check in the same pull request.

## Add a country

1. Copy the closest file and change the values.
2. Draw one plate path and one border path. Keep both inside the middle
   of the box, so a round mask cannot cut them.
3. Put a photo or a link to the country's official sign rules in the
   pull request.
4. Redraw the icons and run the site's tests. Both arrive with the site.

## Coming up

- **0.6 needs a field for short distances.** `mi` does not say it all.
  The United States counts down in feet and the United Kingdom in yards.
- The app decides which country it is in from borders stored on the
  unit. [country-coder](https://github.com/rapideditor/country-coder)
  (ISC) has borders, speed units and side of the road. It is JavaScript,
  so only its data would be reused.
