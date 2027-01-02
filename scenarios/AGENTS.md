# Scenarios

Searches, drives and bad-signal moments that the app must get right.
They started as real trips. The app's tests read these files, so they
are data, not notes.

| File | What it holds |
| --- | --- |
| `search.json` | What someone types, where they are, and what must come first |
| `routes.json` | Trips and what a good answer looks like |
| `connection.json` | What must still work when the signal, the power or a service fails |
| `places.json` | The starting points and targets, by name |
| `drives/*.csv` | Short made-up drives for the app to replay, one for each city and one for each miss. See "Drives" below. |

## How to use them

- A test names the case it covers by its `id`.
- Save each online answer once as a fixture, so tests run without the
  internet. A small nightly run may use the live services to catch
  changes on their end.
- Test the rule, not the exact store or minute. The map changes.
- `want` is the answer in words. When `near` is there, the answer must
  be within `withinKm` of that place. When `kind` is there, it must be
  that kind of place.
- `prototype` says how the December 2026 prototype did: `pass`, `fail`
  or `not run`. It ran in a browser, not in the app. Never edit it to
  match the app.
- `ruleNeeded` says what would fix a failure.
- Cases marked `after 1.0` are not work for today. They are here so the
  design leaves room for them.

## How to add one

Add a case whenever a search or a drive goes wrong. Do it in the pull
request that fixes it, or in one of its own if nobody is fixing it yet.

1. Use a new, plain `id`, such as `gas-in-ocala`.
2. Add any new place to `places.json`, rounded to about a kilometer.
   This repo is public. Never put a home, a workplace or anyone's exact
   spot in it.
3. Write `want` so that someone who has never been there can judge it.

More cases from outside the United States are wanted. The eight here
were written at a desk and have not been run.

## Drives

The files in `drives/` are drives to replay: Berlin, London, Sydney,
Tokyo and Naples, Florida. The shortest, London, is 2 minutes 25
seconds long, and the longest, Sydney, is 3 minutes 6 seconds. The
app's tests read them, and both test builds carry them, so a drive can
be watched on the map. How to start one is in `app/AGENTS.md`, and so
is the file format.

**Nobody drove them.** A script moved a pretend car along real streets
in each city center. The car pulls off from a standstill, slows for
turns, waits at one real traffic light, and has one stretch of 16 to 20
seconds with no fixes. A few meters of wobble were added, as GPS has.
Where a real GPS would not know its heading or speed, the field is
empty. The first lines of each file name its streets and the times of
the light and the gap.

One more drive is a miss that became a test. `berlin-corner.csv` is
the corner in Berlin where the map stopped on Jan. 2 and did not move
again. Its car takes the corner at 12 meters a second, far faster than
a real car would, and every fix claims 20 meters of accuracy. The miss
needs both, so leave both as they are. Add the next miss the same way:
a file of its own, named for the place and what went wrong.

The street shapes and the lights are OpenStreetMap data. The routes
were asked from Valhalla on the FOSSGIS server, and the lights from
Overpass. Each file and `CREDITS.md` carry the credit.

To add a drive:

1. Make it up, in a public city center. **No real drive goes in this
   repo,** and no drive goes near a place where someone lives or tests.
   A recording from a car stays on that car.
2. Follow real streets. Include a turn, a stop and a stretch with no
   fixes, or say in the first lines which of them it leaves out and
   why.
3. Say in the first lines that it is made up, where the street shapes
   came from, and what happens when.
4. Add it to the list in
   `app/src/test/kotlin/app/repaved/launcher/drive/TestTracks.kt`, with
   a public landmark that it stays within 2 kilometers of. The tests
   then check it like the others.
