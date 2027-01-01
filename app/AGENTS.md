# The app

`app.repaved.launcher`, a home screen for cars.

**There is no code here yet.** The first pull request in this folder
sets up the Gradle project for 0.1. Until it is merged, only one agent
works in `app/`. Whoever does it adds the real commands to this file.

## The screen it has to work on

| What | Value |
| --- | --- |
| Screen | 1280x480 at 160 dpi, so 1 dp is 1 pixel. 60 Hz. |
| System | Android 10 (API 29). The unit's own settings claim 11. Go by the API number. |
| Chip | Snapdragon 450, eight slow cores |
| Memory | 3.6 GB, about 1.4 GB free |
| Firmware | KSW |
| Internet | Arrives 30 to 60 seconds after the car starts |
| Power | Sleeps for 10 minutes after the car is off, then starts cold |

Also check 1920x720, the other common size, and the driver on the right.

## How it is built

- Kotlin and Jetpack Compose. `minSdk` 29.
- MapLibre Native from `org.maplibre.gl:android-sdk-opengl`, not the
  plain `android-sdk`, which is Vulkan since 13.0.0.
- Every version number lives in `gradle/libs.versions.toml`, exact.
- One module, split by feature, so two agents rarely meet:

| Package under `app.repaved.launcher` | What it holds | From |
| --- | --- | --- |
| `map` | The map view, camera, style, day and night | 0.1 |
| `drive` | Position, heading and speed from GPS, and replay | 0.1 |
| `log` | The on-unit log, measurements, crash record, Diagnostics | 0.1 |
| `look` | Colors, sizes, type, focus ring, shared parts | 0.1 |
| `sign` | Reads `signs/*.json` and picks the country | 0.3 |
| `home` | The left bar, card slots, driver's side | 0.3 |
| `apps` | The app grid, icons, pin, rename, hide | 0.3 |
| `music`, `weather` | The two cards | 0.4 |
| `search`, `places` | Search, online lookup, saved places | 0.5 |
| `route` | Preview, turns, arrival, rerouting | 0.6 |
| `settings` | Settings screens, backup, first start | 0.3 on |

A feature may use `look`, `log` and `drive`. It does not reach into
another feature. `home` puts them together.

## Screens

- Build from the drawing, then compare pictures at 1280x480. The
  drawings are in `.scratch/designs/screens/`. Their pixels are dp.
- Colors, sizes and type come from `look`. A screen never holds a raw
  number. Another launcher we studied has thousands of them, and it
  feels off for that reason.
- The smallest text is 20, apart from a few map and sign labels. Buttons
  are 64 or larger. Google asks for 76 in cars, so go bigger when there
  is room.
- At 1920x720 with the same density there is half again as much room. Use
  it for the map, not for bigger cards.
- Every word is in `strings.xml`. No text inside pictures.
- Every number with a unit goes through one formatter that knows miles,
  kilometers, 12 and 24 hours, and the country.

### Without touch

Vela's [D-pad rules](https://github.com/PimpinPumpkin/Vela/blob/main/docs/dpad.md)
were written for the same toolkit. Follow them. The short version:

- Every screen opens with something focused.
- Every control can take focus and shows our own ring. Compose's default
  tint is too faint.
- Every drag, swipe and long press has a way to do it with keys.
- Menus and dialogs need a container that accepts focus right away. The
  stock ones do not.

## Map

- The style, the target pictures and a working browser version are in
  `.scratch/designs/map/`.
- Set the pixel ratio to about 0.67. The lab draws at 1920x720 and
  shrinks by a third, and this matches it.
- MapLibre cannot use the system's fonts. Ship them, and name them in
  the style's `font-faces`. Android has that since 11.13.0. It worked in
  the same engine on a computer, not yet on Android.
- The `sky` setting does not exist on Android yet. Draw the far edge
  some other way if it shows.
- The built-in cache starts at 50 MB and can be raised.
- Credit "© OpenStreetMap contributors, OpenMapTiles, OpenFreeMap" on
  the map.

## Android 10 traps

- No API says why an app last died. Write our own crash record.
- An app cannot switch Wi-Fi on or off. Open the system panel.
- Now-playing needs notification access, which the driver grants once.
- Before the unit is unlocked after a cold start, only device-protected
  storage can be read. An early start must keep what it needs there.
- Keep `CATEGORY_HOME` on one activity that never changes. Switch only
  `CATEGORY_LAUNCHER` aliases, and only when the driver taps.
- Sideloaded apps get no speed-up profile from a store. Ship a baseline
  profile, and never judge smoothness on a debug build. Make the profile
  on an emulator. The tool uninstalls the app when it is done.

## The car

Read only. Never send a command, change a factory setting or switch off
a `com.wits` app. Nothing in 0.1 to 0.9 needs car data, so leave it
until it is on the roadmap.

## What the app may contact

Anything not in this table needs Niko's yes, and a row in the README's
table of what is sent.

| For | Address | From |
| --- | --- | --- |
| Map | `tiles.openfreemap.org` | 0.1 |
| Weather | `api.open-meteo.com`, and `api.weather.gov` in the United States | 0.4 |
| Search | `photon.komoot.io` | 0.5 |
| Online lookup | `en.wikipedia.org`, `www.wikidata.org` | 0.5 |
| Directions | `valhalla1.openstreetmap.de`, one request a second | 0.6 |
| Region packs | `github.com` | 0.7 |

These are small public services. Send a `User-Agent` that names Repaved,
cache answers, back off when refused, and never retry in a tight loop.

## Testing

- Emulator: `system-images;android-29;default;x86_64`, which is plain
  Android 10 with no Google, set to 1280x480 at 160 dpi.
- Unit tests read `../scenarios/` and never touch the internet.
- Record a drive once and replay it. Include tracks in Berlin, London,
  Sydney and Tokyo.
- The emulator proves that it works. Only the head unit proves that it
  is smooth. Never report a speed from an emulator as if it were the
  car's.

## Done means

- The checks pass from a clean clone, and on GitHub.
- Pictures at both sizes are in the pull request, next to the drawing.
- It works with the keyboard alone, offline, and in another country.
- The pull request lists what only a test in the car can settle.
