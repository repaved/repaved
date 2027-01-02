# Roadmap

Nothing below has been built. Reasons for each choice are in
[DECISIONS.md](DECISIONS.md). The rules that every version must meet
are in [AGENTS.md](AGENTS.md#rules-for-every-version).

## How versions work

- **0.1 to 0.9** are the milestones that make a launcher worth driving
  with every day.
- **0.9.x** is for testing and last adjustments. It ends when Niko has
  gone two weeks without opening his old launcher.
- **1.0 and up** is not planned yet. Ideas are logged, not scheduled.

Each milestone ends with a test in the car. Only Niko can run it.

The website does not hold up 0.1. Both can be built at the same time.

## Milestones

### 0.1 Map

A plain app with our tilted map in day and night colors, following the
car. A built-in log for speed, memory and crashes. Test builds wear the
orange diamond icon and the ID `app.repaved.launcher.debug`.

**Done when** it drags as well as Vela did on the head unit, nothing is
blurry, and it looks like the map lab. Berlin, London, Sydney and Tokyo
draw right too, with road numbers in their own style.

### 0.2 Saved map

It keeps what it has shown, and starts from the saved map before Wi-Fi
and GPS are ready. A loading icon the size of one app icon shows only
when loading takes a moment.

**Done when** a cold start with no internet shows the map right away. If
loading online felt slow in 0.1, region packs move here from 0.7.

### 0.3 Home

It runs as the home screen, with the left bar, favorites and the app
grid. Hold an app to pin, rename, hide or uninstall it. Icons get true
shapes, and ours wears the country's sign from `signs/*.json`. The bar
and cards sit on the driver's side. Try an early start that takes the
place of "Phone is starting..."

**Done when** a week of car starts never falls back to another home
screen by accident. Installing and uninstalling updates the grid by
itself, and a removed app leaves no broken icon anywhere.

### 0.4 Cards

The music card and our own weather card.

**Done when** the music card switches to whatever app is playing, and
weather recovers by itself after Wi-Fi drops.

### 0.5 Search

Place search, saved places, and the online lookup for nicknames.

**Done when** it passes at least as many cases in `scenarios/` as the
prototype did.

### 0.6 Directions

Route preview, on-screen turns and arrival time. The active route is
saved from day one. Turn signs, speed limits and distances match the
country.

**Done when** ten real drives have no wrong turn caused by the app.

### 0.7 Rerouting

Missed turns, dead zones and trips over 1,500 kilometers (932 miles).
Region packs for anywhere in the world, built as Roadbase.

**Done when** the route cases pass and a missed turn recovers on a real
drive. With the internet off, a downloaded region still draws, searches
and reroutes. A pack from outside the United States passes the same test
on the emulator.

### 0.8 Settings

Map look, text and button size, what shows and what hides, backup to a
file, the first-start screen and a sign picker. Other settings ship
with the feature they control, not here.

**Done when** a new user can start without instructions, and a backup
restores everything after a reinstall.

### 0.9 Ready to test

Everything above, in our own F-Droid repo at `fdroid.repaved.app`. The
website's install steps go live.

**Done when** it installs and updates from the F-Droid app on the head
unit.

## Known gaps

These are known and accepted for now.

- The active route does not come back after the car turns off.
- No spoken directions.
- No crash alerts.
- No way to name the road you want, such as "take I-75 to I-4."
- No region packs until 0.7, unless 0.2 needs them.
- English only, and map names show only in the local language.
- Names in most scripts are drawn with the device's own fonts. A
  device that lacks one shows no names in that script. Only an
  Android 10 emulator has been checked, not the head unit and not a
  newer Android.
- Names in right-to-left scripts other than Arabic and Hebrew, such as
  Thaana and Syriac, do not draw. Neither does traditional Mongolian.
- A Vietnamese name mixes two fonts, letter by letter.
- Only five countries have road signs of their own. Elsewhere the
  number sits on a plain plate, and so do Australia's routes that have
  only a number.
- Outside the United States a stretch of road with one place for a
  label shows its name or its number, not both. That is common on the
  road being driven, and on a road that changes its name at every
  block, such as London's A4200. One label that holds both would fix
  it, and that is a new look for Niko to decide. Small local roads
  never show a number.
- A town right on the line with a neighbor that signs roads the same
  way gets plain plates: German towns within about 3 kilometers of
  France and Luxembourg, such as Kehl and Breisach, the B 418 across
  the river from Wasserbillig, and towns in Northern Ireland on the
  Irish border, such as Strabane.
- Only English and German street words are shortened, and English
  only in the United States, the United Kingdom, Ireland, Australia
  and New Zealand. Canada is left long, because its shape would have
  to leave out Quebec, where a name can end in "Avenue" or "Place"
  and be French. But the shape of the United States reaches about 4
  kilometers into Canada, so Niagara Falls and Windsor in Ontario are
  shortened and Toronto is not.
- On a device that lacks a script's font, the style that reaches the
  map engine is about twice the size.
- Where labels crowd, two starts at one spot can settle on pictures
  that differ in a label or two. It was seen in Tokyo and in Dublin.
- The name of the street being driven can read up on one label and
  down on the next. The map engine decides by a fraction of a pixel
  when a street runs straight up the screen.
- Weather warnings cover only the United States.
- No folders, custom icons, icon packs or dragging in the app grid.
- Night mode does not follow the headlights.
- Seven cases in `scenarios/` still pick the wrong place first.
- Each build carries the map engine for four kinds of processor, so
  the `car` build is about 44 MB and `debug` about 70 MB. One for the
  head unit's kind alone would be near a third of that.
- No speed-up profile ships yet. `app/AGENTS.md` asks for one.
- The GitHub check does not run Android lint.
- The app asks for location once. After "Skip to the map" or a
  refusal, only Android's own settings turn it on, until the Startup
  screen exists.
- After a cold start, the map shows downtown Naples, Florida, until
  the first GPS fix, wherever the car is. 0.2 saves the last place.
- In a tunnel the car stands still at its last fix. Nothing carries
  it along the road.
- A position holds no accuracy for its speed or its heading, so the
  filter cannot spot a receiver that has lost its grip under a bridge,
  as Vela's can.
- The motion sensor is not read. Whether the car stands is worked out
  from its GPS fixes alone, and a fix proves it only by reporting a
  speed near zero. So a parked car is followed, not held, when its
  receiver reports a speed that is not there, or no speed at all. It
  then drifts on the map. In 100 made-up rolls of two minutes each, it
  got up to 10 meters from its spot with a false speed under 9 km/h,
  and up to 43 meters with no speed and fixes that scatter by 10
  meters. A false speed past 11 km/h, twice in a row with headings
  that agree, turns the map too. GPS alone cannot tell that from a car
  that drives.
- Below about 11 km/h (7 mph) the map does not turn, so it can face
  the wrong way in a parking lot until the car speeds up.
- A car that pulls away moves on the map at the second fix that
  reports its speed, one to two seconds late. Then the map catches up.
- One fix that comes later than any of the last five leaves the map
  standing until it arrives.
- With a receiver that reports no speed, a car that crawls below
  about 10 km/h moves on the map in steps. Each step comes once its
  fixes are 15 meters from the held spot, or three times their
  accuracy if that is more.
- With fixes that claim 30 meters, the map runs up to 37 meters wide
  of a corner taken at 43 km/h, for about three seconds. No real car
  takes a corner that fast, and the made-up Berlin corner drive does.
- Recorded drives are never deleted, and nothing copies one off the
  unit yet. By the length of a line, an hour of driving is roughly
  300 KB.

## Ideas, not scheduled

- Car data from KSW head units without an OBD adapter: temperature,
  fuel, ignition
- OBD adapters
- A form to fix the map
- An AI assistant with your own key
- Opening a shared Google Maps link
- Drawing your own route while parked
- A SiriusXM card that works more like a radio
- Voice commands without Google
- Road signs for more countries
- A picture of the last map the moment the car starts
- A welcome sign at a state or country line, off by default
- Signs you have earned, kept on the unit
- Real route shields from OpenStreetMap Americana's public-domain
  drawings
- License plate reader cameras, and routes that avoid them
- The main F-Droid listing, no sooner than July 1, 2027
