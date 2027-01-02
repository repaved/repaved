<!-- repaved:github-only -->

![Repaved. A new surface for the screen you already have.](docs/brand/banner.png)

<!-- /repaved:github-only -->

# Repaved

**A new surface for the screen you already have.**

A free, open-source car launcher for Android head units. No account
and no Google.

**Status: in design.** There is nothing to install yet. The screens
on this page are drawings of the plan, not the finished app.
[The road ahead](#the-road-ahead) lists what comes first.

## Take a look around

<!-- repaved:tour -->

### On the road

![Directions running. The next turn is in a green sign at the top left, with music and weather on the right.](docs/screens/drive-us.webp)

The next turn, the one after it, and when you get there.

### Just cruising

![Night, with no route. The map fills the screen, with album art and weather on the right.](docs/screens/cruising.webp)

No destination needed. The map stays on and keeps facing your way,
with music and weather riding along.

### Pit stop

![A search for gas. Four stations are listed by distance and marked on the map.](docs/screens/search.webp)

Ask for gas or coffee. The closest ones come first.

### The garage

![The app grid, sorted A to Z.](docs/screens/apps.webp)

Every app you have, parked A to Z. Remove one and its space closes
up.

### New territory

![Directions in Germany. The turn sign is yellow, the speed limit is a red ring and distances are metric.](docs/screens/drive-de.webp)

Cross a border and the turn sign, speed limit and distances switch to
match.

<!-- /repaved:tour -->

## Reads like the road outside

Look up, look down, same sign. Repaved borrows its turn sign from the
country you are in. The car's GPS picks, unless you have a favorite.

<!-- repaved:signs -->

| Sign | Country | Speed limit | Distance |
| --- | --- | --- | --- |
| ![Green rounded square](docs/brand/icons/us.svg) | United States | White box | Miles |
| ![Blue circle](docs/brand/icons/uk.svg) | United Kingdom | Red ring | Miles |
| ![Yellow squircle](docs/brand/icons/de.svg) | Germany | Red ring | Kilometers |
| ![Green teardrop](docs/brand/icons/au.svg) | Australia | Red ring | Kilometers |
| ![Blue route marker](docs/brand/icons/jp.svg) | Japan | Red ring | Kilometers |

<!-- /repaved:signs -->

Yours is not here? [Add a country](docs/signs.md#add-a-country).

## Easy to live with, mile after mile

<!-- repaved:features {"crops": ["music", "search", "focus"]} -->

- **Plays along with anything.** Whatever app is playing, the card
  shows its artwork and its own buttons.
- **Knows the closest exit.** Ask for gas and the nearest station
  comes first. Far-off places with a similar name stay out of the way.
- **Keeps your knobs in charge.** The car's own controls stay as they
  are. On screen, arrow keys and Enter work too, with a clear ring.

<!-- /repaved:features -->

## The tolls, all posted

Repaved costs nothing. But a map with GPS and an internet connection
can never be fully private, so here is what each service will get.

| For | It sends | To |
| --- | --- | --- |
| Map | The squares of map on your screen | OpenFreeMap. Saved squares are not asked for again. |
| Search | What you typed and roughly where you are | Photon, a free OpenStreetMap search |
| Online lookup, from 0.5 | What you typed, and only when the map has no good match | Wikipedia, then Wikidata, which checks the result |
| Directions | Your start, stops and destination | Valhalla, run by the German OpenStreetMap group FOSSGIS |
| Weather | Your location | Open-Meteo, plus the National Weather Service in the United States |
| Region packs, from 0.7 | A request for the list of packs, then one for the pack you chose | GitHub |
| Country signs | Nothing | Worked out on the head unit from the GPS |

## The road ahead

Every version ends with a test drive. The work is public from the
first day.

<!-- repaved:milestones -->

| Version | Brings |
| --- | --- |
| 0.1 | Map |
| 0.3 | Home screen |
| 0.5 | Search |
| 0.6 | Directions |
| 0.9 | On F-Droid |

<!-- /repaved:milestones -->

## Next exit, your dashboard

Nothing to install yet. Until there is, watch this repository for
releases, read the [driver's guide](docs/guide.md) to see how it will
work, or start with the [docs](docs/README.md).

Found a mistake or have an idea?
[Open an issue](https://github.com/repaved/repaved/issues).

## License

Repaved is open source under the
[GNU General Public License, version 3](LICENSE). The fonts are under
the SIL Open Font License. Map data comes from OpenStreetMap
contributors.
