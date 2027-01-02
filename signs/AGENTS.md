# Signs

One JSON file per country. This is the only place that holds a country's
colors, shapes, units and time zones. The app and the site both read
these files. Nothing else repeats them. Two things on the map are kept
apart from these files: road-number signs, whose pictures and rules
live in `app/map/`, and street words, which follow the language of the
street.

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
  and to the site's check, `site/signs.test.js`, in the same pull
  request.

## Check a change

Run these from `site/`. They need Node 22 or later.

```bash
npm ci
```

```bash
npm run icons
```

```bash
npm test
```

`npm run icons` redraws `docs/brand/icons/` from these files.
`npm test` fails if a file lacks a field, if two files claim one time
zone, if a text color drops below 4.5:1, if an icon is out of date, or
if a table of countries in the README or the docs no longer matches.

The site draws a driving screen in each country. Its words are in
`site/components/screens/drive-words.json`, so a new country needs an
entry there too. The test says so if it is missing.

## Add a country

1. Copy the closest file and change the values.
2. Draw one plate path and one border path. Keep both inside the middle
   of the box, so a round mask cannot cut them.
3. Put a photo or a link to the country's official sign rules in the
   pull request.
4. Add the country's words to
   `site/components/screens/drive-words.json`, and its row to the
   tables of countries in `README.md`, `docs/signs.md` and
   `docs/design.md`. The README's wording is Niko's, so ask him.
5. Redraw the icons and run the tests, as above.

## Coming up

- **The speed limit's ink needs a field.** Japan prints the number in
  blue. Today that one color is in `site/components/screens.js`.
- **0.6 needs a field for short distances.** `mi` does not say it all.
  The United States counts down in feet and the United Kingdom in yards.
- The app decides which country it is in from borders stored on the
  unit. [country-coder](https://github.com/rapideditor/country-coder)
  (ISC) has borders, speed units and side of the road. It is JavaScript,
  so only its data would be reused.
