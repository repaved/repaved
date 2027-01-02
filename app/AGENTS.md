# The app

`app.repaved.launcher`, a home screen for cars.

**Built so far:** the project, and our map on the screen in day and
night colors, following the car by GPS. That is steps 1 to 3 of 0.1.
It is a plain app, not a home screen yet. Nothing has run on a head
unit.

Step 4 is built too: a drive can be recorded to a file and replayed.
Nothing on a screen starts a recording yet. That switch is step 5's.

## Commands

Run these from the top of the repo. GitHub runs the same ones on every
pull request, from `.github/workflows/app.yml`. It adds
`--no-build-cache`, so that nothing is reused from an earlier run.

```bash
./gradlew spotlessCheck
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug :app:assembleCar :app:assembleRelease
node app/map/make.style.mjs --check
```

- `./gradlew spotlessApply` fixes most of what the format check finds.
  It does not shorten a long line for you.
- The last command needs Node 22 or later. It fails when one of the
  map's two style files is not what its tool makes. See
  [The map's tools](#the-maps-tools).
- You need JDK 21 and an Android SDK. Point the build at the SDK with
  `sdk.dir=` in a `local.properties` file at the top of the repo, which
  Git ignores, or with `ANDROID_HOME`. The file wins over the variable.
  Use it when the machine's own variables name an SDK that you cannot
  write to. The build stops if `ANDROID_HOME` and `ANDROID_SDK_ROOT`
  disagree.
- The build downloads the Android 37.2 platform and the build tools by
  itself when the SDK's licenses are accepted.
- Always use `./gradlew`, never a `gradle` of your own.
- Gradle leaves a daemon running. Add `--no-daemon`, or stop your own
  daemon by its process ID. Never run `./gradlew --stop`.
- With no Android NDK, the build says it is "unable to strip" two
  libraries. That is fine. They ship as they came.

## The three builds

| Build | Made by | ID | Icon | What it is for |
| --- | --- | --- | --- | --- |
| `debug` | `:app:assembleDebug` | `app.repaved.launcher.debug` | Orange diamond | The emulator. It is slow. Never judge speed with it. |
| `car` | `:app:assembleCar` | `app.repaved.launcher.debug` | Orange diamond | The car. Optimized and not debuggable, like the release. |
| `release` | `:app:assembleRelease` | `app.repaved.launcher` | Green sign | The real app. It comes out unsigned. Niko signs it. |

- The files land in `app/build/outputs/apk/<build>/`. Never commit one.
- `debug` and `car` are signed with `app/test-builds.keystore`, so one
  agent's build installs over another's, and each installs over the
  other. The key is in the repo on purpose and protects nothing. Its
  password is in `app/build.gradle.kts`.
- The orange icon is in `app/src/test-builds/res/`, which both test
  builds read. The release icon is in `app/src/release/res/`.
- Code can ask `BuildConfig.TEST_BUILD` which kind it is in.

## Where the code is

Kotlin is in `app/src/main/kotlin/app/repaved/launcher/`, and tests are
in `app/src/test/kotlin/` under the same package names.

| File | What it does | Who changes it in 0.1 |
| --- | --- | --- |
| `MainActivity.kt` | Starts the app and lists where positions can come from. GPS is last and always there. | Steps 3 and 4 each add one line to that list, under the comment that names their source. |
| `Screens.kt` | Everything the app shows. The map alone for now. | Step 5, for Diagnostics and the way to open it |
| `TestStart.kt` | Reads a test build's start settings, below | Step 4, to start a replay |
| `RepavedApp.kt` | Runs before any screen. Empty for now. | Step 5, for the crash record |
| `map/MapScreen.kt` | The map with the car, the credit, and zoom and Recenter on top | Step 3, for zoom and Recenter |
| `map/MapCanvas.kt` | Puts the map's parts together | Shared. One line for each new part, such as step 5's frame timer. |
| `map/MapCameraEffect.kt` | Keeps the camera on the car | Step 3 |
| `map/MapCamera.kt` | Zoom, tilt, scale, the padding that places the car, and what the camera looks at | Step 3 |
| `map/MapFollow.kt` | Whether the map follows the car. Drags, keys, zoom and Recenter all go through it. | Step 3 made it |
| `map/CarGlide.kt` | Moves the car smoothly from one position to the next | Step 3 made it |
| `map/WayBack.kt` | Keeps time for the camera's way back to the car after Recenter, so that the app stops drawing every frame when it is there | Step 3 made it |
| `map/MapCar.kt` | Draws the car's arrow, blue or gray | Step 3 made it |
| `map/MapControls.kt` | Zoom and Recenter | Step 3 made it |
| `map/MapKeys.kt` | The map as one stop for the arrow keys, and who is next to whom | Step 3 made it |
| `map/LocationQuestion.kt` | Asks for location, once | Step 3 made it |
| `map/MapNight.kt` | Picks day or night colors. Follows the system for now. | Step 5, for the switch |
| `map/MapEngine.kt` | Makes MapLibre's view and sets its options | Step 6, for the letters that DINish lacks |
| `map/MapStyle.kt` | Loads the style and its icons from the app's files | Step 6 |
| `map/MapFonts.kt` | Takes font files that the device lacks out of the style | Nobody |
| `map/MapLifecycle.kt` | Tells the map when the screen starts and stops | Nobody |
| `map/MapCredit.kt` | The credit line | Nobody |
| `drive/CarPosition.kt` | One moment of a drive: two times, place, heading, speed, accuracy. What is not known is null. | Nobody. Steps 3 and 4 both build on it. |
| `drive/CarPositionSource.kt` | What the map reads positions from. It may have none yet. | Nobody. GPS and replay each implement it. |
| `drive/FixedSpot.kt` | A source that never moves, the start spot, and the reader for a typed spot | Nobody |
| `drive/GpsSource.kt` | Positions from the unit's GPS. `positions` is steadied. `fixes` is raw, for a recording. | Step 3 made it |
| `drive/SteadyCar.kt`, `Standstill.kt`, `PositionFilter.kt` | Turn raw fixes into a position that does not jump, creep or spin. `Standstill` decides whether the car stands: it drives unless there is proof that it stands. Plain math. | Step 3 made them |
| `drive/Steadied.kt` | Wraps any source of raw positions, such as a replay, so that they go through `SteadyCar` | Step 3 made it |
| `drive/CarPositionAge.kt` | Lets a source say that its position has gone old. The map then draws the car in gray. | Step 3 made it |
| `drive/DriveFile.kt` | Reads and writes a drive as a text file | Nobody. The format is under "Recording and replay". |
| `drive/Replay.kt` | A source that plays a drive back as if it were live | Nobody |
| `drive/DriveRecorder.kt` | Writes what a source gives out to a file on the unit | Nobody. Step 5 calls it from Diagnostics. |
| `look/Palette.kt`, `Sizes.kt`, `Type.kt` | Colors, named sizes and text styles | Shared. Add, do not reorder. |
| `look/Press.kt`, `FocusRing.kt`, `FocusAtOpen.kt`, `Arrow.kt` | A button with our focus ring, the ring itself, focus when a screen opens, and the small arrow | Shared. Use them for any new control. |

- **Give a private class a name that no other file in its package
  uses, tests included.** A private class still gets a plain name
  once it is compiled. A test's private `Spot` took the place of the
  app's private `Spot` at run time, with no error, and the car landed
  in another city.
- New work gets new files. GPS is step 3's, in `drive/`. Recording and
  replay are step 4's, in `drive/`. Everything in `log/` is step 5's.
  That folder has no file yet, so make it with the first one.
- If your step is not named for a file, ask before you change it. Or
  put your part in a file of your own, and add one line where it is
  used.
- The manifest, `strings.xml`, the Gradle files and the three `look`
  files are shared. Several agents add to them at once. Add your lines
  in a commit of their own, keep it small, and do not reorder what is
  there.
- The map's files are in `app/src/main/assets/map/`: `day.json`,
  `night.json`, `icons/` and `glyphs/`. Font licenses are in
  `app/src/main/assets/licenses/`. The tools that make them are in
  `app/map/`. See [The map's tools](#the-maps-tools).
- The start spot in `drive/FixedSpot.kt` is a public city center.
  Never put a place where someone tests or lives in a tracked file, a
  test or a commit message. Pass it when you start the app instead.
- **A log gives the place away.** Both test builds write the address of
  a map tile to logcat each time a request for one is cancelled, and a
  tile's address is its place. That was 11 of 22 requests in one start.
  Never paste a log, or a piece of one, from a private spot into a
  pull request, an issue or a commit.
- Coroutines and their test library are already in the build, at one
  version for everything. Do not add them again.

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

- Kotlin and Jetpack Compose. `minSdk` 29. Material is not a
  dependency yet. Text is drawn with `BasicText`.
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

What the app has for this, and what was learned building it:

- `Press` in `look/Press.kt` is the button. It takes a tap or Enter,
  can be reached with the arrows, and shows the ring. Build every new
  control from it.
- The ring shows only while `keysInUse()` is true, which ends at the
  next touch. A focus stop made with `focusable()` keeps the focus
  after a touch, so check `keysInUse()` before you draw a ring.
- `FocusAtOpen` puts the focus on one control when a screen or a card
  opens. It asks again until the focus lands. One request, made as the
  screen opens, can be lost.
- The map screen gives each control its neighbors by hand, with
  `focusProperties`, so every arrow leads somewhere that was chosen.
  An arrow with no neighbor gets `FocusRequester.Cancel` and stays
  put. Left and right are named by where they lead, `towardCards` and
  `towardBar`, so a driver on the right gets the mirror image.
- A control that goes away while it holds the focus must hand the
  focus on first. Recenter hands it to the map.
- Back closes the newest thing first: the location card, then moving
  the map with keys, then a dragged map. Use `BackHandler` for it.

## Map

- The style that ships is in `app/src/main/assets/map/`. A tool makes
  both files, so never edit them by hand. See
  [The map's tools](#the-maps-tools). The target pictures and a working
  browser version are in `.scratch/designs/map/`.
- The pixel ratio is 0.67 times the screen's density. The lab draws at
  1920x720 and shrinks by a third, and this matches it.
- Camera padding is in screen pixels. MapLibre 13.6.1 does not scale
  it by the pixel ratio. Measured on the emulator, the car lands 543
  across and 350 down at 1280x480, and 863 across and 525 down at
  1920x720.
- The label font, DINish, ships as letter files, not as font files.
  It has Western and Central European letters and the Russian
  alphabet, and little else. [Letters](#letters) says what draws the
  rest of the world.
- **A missing file blanks the map.** When MapLibre is sent to a letter
  file or a font file that is not there, it logs an error and never
  finishes that piece of the map. Not even the roads draw. So all 256
  letter files ship for each weight, and the app takes out of the
  style any device font that the device lacks.
- MapLibre's own view takes the arrow keys and moves the map with
  them, so no key reaches a button. It switches that on when it builds
  the map, after the view is made. `leaveKeysToTheLauncher` in
  `map/MapKeys.kt` switches it off once the map is ready. The map is
  then one focus stop of our own: Enter starts moving it, the arrows
  move it, and Enter or Back ends it.
- Android's stock focus highlight is switched off for the map view in
  `map/MapEngine.kt`, because it laid a pale haze over the whole map.
- While the map follows the car, each new position is one
  `easeCamera` call, and MapLibre moves the camera between positions
  by itself. The app's own code does not run on every frame.
- **MapLibre works out every frame of a camera move on the main
  thread.** A second check held the main thread for 600 milliseconds
  during a move, and the map stood for as long. Keep work off the
  main thread while the car drives. MapLibre's own answer to "where does the camera look"
  also lags behind during a move, so do not aim anything by it then.
- A drag, a pinch or a map key stops the following. MapLibre reports a
  move that a person started, and `map/MapFollow.kt` listens for that.
  Two-finger tilt and rotation are switched off there.
- The car's arrow is drawn by Compose over the map, not by the style.
  While the map follows the car, the arrow stays at one point. After a
  drag, `projection.toScreenLocation` says where it goes. That answer
  is in screen pixels, with the pixel ratio already counted.
- Icons are added from `assets/map/icons/` by file name. They are drawn
  at twice their size, and the style's `icon-size` scales them.
- The `sky` setting does not exist on Android yet. Draw the far edge
  some other way if it shows.
- The built-in cache starts at 50 MB and can be raised.
- Credit "© OpenStreetMap contributors, OpenMapTiles, OpenFreeMap" on
  the map.

### The map's tools

Everything that makes the map's files is in `app/map/`. Run each from
the top of the repo, and commit what it writes.

| To change | Edit | Then run |
| --- | --- | --- |
| Colors, layers, street words, which sign a road gets | `make.style.mjs` | `node app/map/make.style.mjs` |
| The shape of a country, or a plain box inside it | `make.regions.mjs` | `node app/map/make.regions.mjs` with Natural Earth's countries file, then the style tool |
| A road sign's picture | `make.shields.mjs` | `node app/map/make.shields.mjs` |
| The fonts that ship | `fonts/`, `make.glyphs.sh` | `sh app/map/make.glyphs.sh`, then the style tool |

- The style tool needs Node 22 or later and nothing else. The sign
  tool also needs `rsvg-convert`, from librsvg. The letter tool needs
  `build_pbf_glyphs` 1.5.1, which `cargo install build_pbf_glyphs
  --version 1.5.1 --locked` builds.
- `regions.json` is made, not written. `make.regions.mjs` reads
  Natural Earth's 1:10m countries, which is 13 MB and not in the repo.
  Take the file from release v5.1.2. The tool's first lines say where
  it is and give its checksum. Two countries share
  every point of a land border there, so the tool keeps those runs,
  thins them, nudges them and closes each shape with points at sea
  that are written in the tool. After a change, `MapRegionsTest`
  says whether 163 towns are still on the right side.
- `node app/map/make.style.mjs --check` fails when a style file is not
  what the tool makes. GitHub runs it on every pull request.
- **Some tests read files straight from their folders:** the map's
  files, and the drives in `scenarios/drives/`. `app/build.gradle.kts`
  names each folder as an input of the test task. Without that,
  Gradle called the tests up to date after such a file changed, and
  they passed on broken files. If a test reads a new folder, add it
  there.
- The unit tests read the two style files and work out their rules
  for sample roads: `MapWordsTest`, `MapRoadNumbersTest` and
  `MapStyleTest`. Add a case when you add a rule. Their helper,
  `MapStyleRules.kt`, knows only the style words we use. A new word
  needs a line there.
- The tests are our reading of the style rules, not the engine. After
  a change, look at a city with the real app too.

### Letters

Each script is drawn one of three ways.

| Script | Drawn from | Why |
| --- | --- | --- |
| The Latin and Cyrillic letters that DINish has | Our letter files, in `assets/map/glyphs/` | It is the look of the map |
| Arabic and Hebrew | Our letter files, made from Noto Sans Arabic and Noto Sans Hebrew | MapLibre puts right-to-left letters in order only on this path |
| Chinese, Japanese and Korean | The device's font, by MapLibre itself. `map/MapEngine.kt` sets it. | There are too many letters to ship |
| 22 more, such as Greek, Thai, Hindi and the rest of Vietnamese | The device's fonts in `/system/fonts`, listed in the style's `font-faces` | It costs the app no room |

- Every script is drawn at the same size as the label font.
- A name from letter files wraps onto a second line, as the drawings
  show. A name from a font file never wraps, and cannot run right to
  left. That is MapLibre 13.6.1, not the style.
- `font-faces` gets a letter before the letter files do. So the style
  tool reads the letter files and gives device fonts only the letters
  we do not ship. Run it again after the letter tool.
- A letter is filled in one at a time. A Vietnamese word mixes DINish
  with Roboto, which shows if you look closely.
- The device fonts were checked on the Android 10 emulator only. Their
  file names changed in later versions, so the style lists each name a
  font has gone by, and the app keeps the ones that are there. The
  later names are from memory of Android's source and are not checked.
- When a device has no font for a script, a name with a letter of
  that script is not drawn at all. MapLibre would drop the letters
  and draw the rest, and a Thai street name would be left as "8/1",
  which reads as a road number. `map/MapFonts.kt` adds the rule as
  the style loads, for the first 64 letters of a name. The app says
  which scripts once in Android's log, under the tag `RepavedMap`.
  The rule is long: with one script missing, the style that reaches
  the engine is about twice the size.
- The label font is a Medium. Where Android 10 has a Medium for a
  script, the style asks for it first: Armenian, Bengali, Devanagari,
  Georgian, Malayalam, Sinhala and Tamil. The other scripts have only
  Regular and Bold there, so they are drawn in Regular.
- Not drawn at all: scripts that run right to left other than Arabic
  and Hebrew, such as Thaana and Syriac, and traditional Mongolian.

### Road numbers and street words

- The tiles do not say which country a road is in, and France writes
  "A 13" the way Germany writes "A 100". So the style asks whether a
  road lies inside a rough shape from `app/map/regions.json`. The
  shapes are small, because MapLibre walks a whole shape every time
  it asks. The style checks the number or the words first and the
  place second.
- The thinned borders stray up to about 4 kilometers (2.5 miles) from
  the real ones, and about 1 kilometer along France and Luxembourg.
  Then each is nudged. Most go out by about 4 kilometers, so a town on
  the line is in. That costs little where the neighbor's roads could
  not be mistaken for ours. Two borders go in by about 2 kilometers:
  Germany's with France and Luxembourg, which write motorway numbers
  as Germany does, and the United Kingdom's with Ireland. A town on
  such a line gets plain plates: Kehl, Breisach, which is 3
  kilometers outside the shape, and Strabane. A road that crosses a
  shape's edge is outside it.
- A country can also list plain boxes that lie wholly inside it, as
  its `core`. The style asks about the boxes first, because a box has
  five points and a border has hundreds. `MapRegionsTest` fails if a
  box pokes out of its shape, or if a border town lands on the wrong
  side.
- **What the lookup costs, as read in MapLibre's source and not
  measured.** It runs where a tile is laid out, on the engine's worker
  threads, not on the thread that draws. Each time it is asked, the
  engine turns every point of the shape into tile units and then
  tests the road against it. The boxes are 55 points for the five
  English-speaking countries together. The shapes are about 220
  points for the United States, 230 for Germany, 91 for the United
  Kingdom, 24 for Japan, 12 for Ireland, 11 for Australia and 5 for
  New Zealand. In a tile, a street
  asks only if its name ends in an English street word, and a
  numbered road asks about the United Kingdom and Japan, and about
  Germany, Australia or the United States only if its number looks
  like theirs. A road inside a box never reaches a whole shape.
- **Outside the United States a sign goes only on a road that is
  signed on the ground:** motorway, trunk, primary, secondary or
  tertiary. The tiles also number footpaths, steps, platforms, rail
  lines, roads still being built and small local streets. Tokyo
  Station alone has 55 numbered footways. None of those get a sign.
  The style lists the roads that do, because the tiles' list of
  everything else keeps growing.
- **The lab's three American signs are left exactly as the lab had
  them:** on any kind of road, and above the street names. Many
  county roads are classed as small roads, and a filter by kind took
  their signs away once.
- **How names and signs share a road.** MapLibre cuts a road into
  stretches: one name, inside one map tile, often a block or two long.
  A name or a sign repeats at its layer's distance along a stretch.
  Where the first one falls depends on the label's length
  (`get_anchors.cpp`), so a name and a sign do not line up. MapLibre
  places the style's top layer first, and whatever is placed keeps
  its room. Outside the United States there are two cases, and the
  sign layer's name says which.
  - `shield-world`: every road but a named motorway, trunk or primary
    road. A road with no name has only its signs. On a named smaller
    road, all the names are placed first, every 700 pixels, and a sign
    goes where room is left.
  - `shield-world-taking-turns`: a named motorway, trunk or primary
    road. Its name is placed first at every 1,400 pixels
    (`main-road-name-first`), then its signs at every 700, then its
    name again at every 700 (`main-road-name-again`). The gap between
    two names of the first round is longer than the distance between
    two signs, so a sign always falls in it. The second round of
    names only fills a place that a sign left. The road reads name,
    sign, name, sign.
- **The order, from first placed to last:** the lab's American signs,
  the main roads' names, the signs that take turns, the main roads'
  names again, the small streets' names, every other sign. A main
  road's name comes before a small street's in both rounds, as the
  lab had it. So a sign that takes turns is placed before a small
  street's name and can take its room where the two meet. No other
  sign can take a name's room.
- **Why the biggest roads take turns.** With all names first, the gap
  between two names is about 400 pixels, and a sign with its margins
  needs about 180. A sign is tried every 700 or 900 pixels, at a
  place that has nothing to do with the names, so most tries miss.
  Berlin's Unter den Linden showed its name three to five times and
  its number never. Trying a sign more often does not fix that: then
  a wide gap takes two or three signs. Do not tune the distances.
  The rule is that the first round's gap, 1,400 pixels less the name,
  must be longer than 700 plus the sign's 180. That holds for a name
  of up to about 30 letters.
- **What still goes wrong.** The turn needs a stretch with two places.
  A shorter stretch has one or none, and the name or the sign gets
  it, whichever falls there. The road being driven is the worst case:
  it runs up the screen, and only its far end has a place in view.
  At London's Euston Road at 1280x480, the A501 shows two signs and
  no name, and the A4200 shows three names and no sign. At 1920x720
  both show both. `main` shows the A501's name once there. One label
  that held both would fix it, and the engine cannot draw one: the
  number is text on a picture.
- **A main road with fewer names can lose one.** Where two main
  roads meet, a sign on one can take the room of the other's name.
  At Trafalgar Square at 1920x720, five names went and five others
  came, against the style with every name first.
- `MapStyleTest` checks the order of these layers, and
  `MapRoadNumbersTest` checks which road goes to which.

| Where | Sign |
| --- | --- |
| United States | The lab's three: interstate, U.S. highway, county road |
| Germany | Blue sign for "A", yellow plate for "B", number only |
| United Kingdom | White on blue for motorways, yellow on green for trunk roads, black on white for the rest |
| Australia | Yellow on green for "M", "A", "B" and "C" routes |
| Japan | Blue triangle for trunk roads, blue hexagon for primary and secondary roads, white on green for expressways |
| Everywhere else, and any road above with no sign of its own | The number as written, on a plain white plate |

- A road with several numbers shows the first. A number longer than
  eight letters gets no sign, and neither does one with a letter
  outside Latin, Greek and Cyrillic, since the plates are sized for
  those. A Japanese number would run off its plate.
- To add a country: add its shape, draw its signs, add a layer to the
  style tool, add it to the plain plate's list of places that have
  their own, and add cases to `MapRoadNumbersTest`.
- English street words are shortened in the United States, the United
  Kingdom, Ireland, Australia and New Zealand. Other places where
  English is on the street signs, such as Canada, have no shape yet
  and are left long. German ones are shortened anywhere, since no
  other language ends a name in "straße". Every other language is
  left as written. Add a language only with its own list.
- Never put a length in the style as a number. Some versions of
  MapLibre count bytes and some count letters, and "ß" is one letter
  and two bytes. The style tool has the engine measure each word.

### Why a street name flips, or comes and goes

- MapLibre turns a street name around when its first letter lands to
  the right of its last. There is no slack in that rule. On a street
  that runs straight up the screen the two letters sit almost one
  above the other, so a fraction of a pixel decides which way the name
  reads.
- The map turns with the car, so the street being driven always runs
  straight up the screen. Its name can read up on one label and down
  on the next, and can flip as the heading moves by a degree. At
  1920x720 more of that street is in view, so two such labels show at
  once. This is the engine's rule and the style cannot change it.
- A name is hidden on any frame where it does not fit on the part of
  its street that is in view. A name that is turned around is laid
  out from the other end, so it can fit one way and not the other.
- **A picture taken before the last tile arrives shows other labels.**
  Until a tile is in, MapLibre draws that patch from a coarser tile,
  which has fewer names, road signs in other spots and sometimes no
  buildings. One start over Tokyo had a place name and a street name
  that the next lacked, in a corner with no buildings. A tile can take
  more than 8 seconds, so a picture script must wait until the map has
  been still for about 15.
- **Where signs crowd, two starts can still differ.** Over one spot in
  Tokyo, 10 starts gave two pictures, four of one and six of the
  other, each still for 15 seconds and with every tile in. One had a
  "C1" sign where the other had "Y", and one "405" more. The cause
  was not found. The tiles and the style's rules are the same in
  both, so it is the order in which the engine places signs that want
  the same room. The "Y" was on an expressway that is still being
  built, which gets no sign now. Two starts at that spot since then
  gave one picture, which is too few to call it gone.
- Where signs do not crowd, the picture did not change. Thirteen
  starts at one crossing in Naples, heading 270, were the same: eight
  with a full cache and five with an empty one.

## Recording and replay

A drive is a list of positions in a text file. `drive/DriveFile.kt`
reads and writes it. `drive/Replay.kt` plays one back to the map.
`drive/DriveRecorder.kt` writes one from any flow of positions.

### The drive file

Plain text in UTF-8, with a name that ends in `.csv`. A person can read
it, and a spreadsheet or a short script can make one.

```text
# A line that starts with # is a comment.
elapsed,time,latitude,longitude,heading,speed,accuracy
95214,1791969160000,52.516411,13.38197,,0.0,3.7
99216,1791969164002,52.516408,13.381989,83.1,1.65,3.3
```

- Blank lines and lines that start with `#` are skipped, anywhere.
- The first line that is left names the seven columns, exactly as
  above.
- Every line after that is one position, oldest first: seven values
  with commas between them. No quotes. Spaces around a value are
  ignored.
- **A number is plain.** It is the digits 0 to 9, with a minus sign in
  front if it needs one. A decimal has a period with digits on both
  sides of it, as in `0.5`. No plus sign, no exponent such as `1e5`,
  no letters, and no digits from another script. Most tools can read
  more than that, and each reads something different, so the reader
  here takes only this.
- **An empty value means "not measured."** Never write 0 for that. A
  heading of 0 is north, and a speed of 0 is a car that stands still.
- A stretch with no GPS is a stretch with no lines. Nothing marks it.
- A file with the column names and no positions is an empty drive.
- A file may hold 16 MB at most. At one fix a second that is about two
  days of driving without a stop. A bigger file is refused, so that
  none can use up the unit's memory.

| Column | What it is | Empty allowed |
| --- | --- | --- |
| `elapsed` | Milliseconds on a clock that never jumps: the time since the unit started. A whole number, 0 or more. It never goes back from one line to the next. Only the gaps between lines matter. | No |
| `time` | The clock time, in milliseconds since the start of 1970 in UTC. A whole number. | Yes |
| `latitude` | Degrees, from -90 to 90 | No |
| `longitude` | Degrees, from -180 to 180 | No |
| `heading` | Degrees clockwise from north. Any number is brought into 0 up to 360. | Yes |
| `speed` | Meters a second, 0 or more | Yes |
| `accuracy` | How far off the place may be, in meters, 0 or more | Yes |

These are the fields of `drive/CarPosition.kt`, in its order and its
units.

- The app writes each number in full, with no exponent and no
  rounding, so a drive reads back as the very same numbers.
- **The app never writes a line that the reader refuses.** A receiver
  can hand over a value that makes no sense. A speed or an accuracy
  below zero, or any value that is not a number, is written as empty,
  and the fix is kept. A heading is brought into 0 up to 360. Three
  kinds of fix are left out whole: one that is nowhere on Earth, one
  from before the unit started, and one that is older than the fix
  before it. `positionForFile` in `drive/DriveFile.kt` is that rule.
  One bad value must never cost the driver the drive.
- `readDrive` never throws. A file that breaks a rule comes back as a
  `BadDrive` with one plain sentence, such as "Line 14: the latitude
  is not a plain number: north." A message quotes 40 characters of
  the file at most, and shows what cannot be printed as `?`.
- Reading a long drive takes a while. Keep it off the main thread.
- Change the format in `drive/DriveFile.kt`, in this section and in
  `DriveFileTest.kt` together. A new column means a new line of column
  names, and a reader that still knows the old one.

### Replay

`Replay(speed)` is a `CarPositionSource`, so the map reads it like GPS.
Call `run(positions)` in a coroutine to play a drive. How to start one
in a test build is under "A replay, from a computer" below.

- Until `run` is called it holds no position. So the map can be given
  the replay first, and the drive can be read afterward, off the main
  thread. A test build does that.
- `run` gives the first position at once and each later one when it is
  due. All timing comes from `elapsed`, never from `time`. A drive
  whose clock was set in the middle, or that has no clock time at
  all, plays the same.
- Where the drive has no lines for a while, the replay gives nothing
  new, and `positions` keeps the last one. It does the same when the
  drive is over.
- Every position is handed out as it was recorded, but for `elapsed`.
  The first gets the moment the replay began, on this unit's clock,
  and each later one keeps its recorded distance from the first. At
  normal speed a replayed position looks like a live one.
- **A faster replay shortens the waits and changes nothing else.** The
  gaps in `elapsed` stay as recorded, so a filter that does its math
  on `elapsed` gives the same answer at any speed. It also means that
  `elapsed` runs ahead of the unit's clock in a faster replay. Compare
  positions with each other. Code that compares `elapsed` with
  `SystemClock.elapsedRealtime()` is wrong at any speed above 1.
- A speed below 1 is played at 1.

### Recording

`DriveRecorder` listens to a flow of positions and writes each one.
This is the whole way in:

```kotlin
val recorder = driveRecorder(context, positions, scope)

recorder.start()
recorder.stop()

// A StateFlow<DriveRecording>: running, file and failed.
recorder.recording
```

- `positions` is the flow to record, such as a source's `positions`.
  **For GPS, record the fixes as the receiver gave them, not the
  steadied ones the map reads.** Step 3's GPS source keeps those in a
  flow of their own, named `fixes`. A recording of steadied positions
  cannot be used to test the code that steadies them.
- `running` is true while a drive is being recorded.
- `file` is where the newest recording is going, or went. It is null
  before the first one, and when no file could be made.
- `failed` is true when the newest recording could not start, or
  stopped by itself, because the file could not be written. That
  covers a full disk, a file that was deleted during the recording,
  and a start after the recorder's scope has ended. The app carries
  on. `start` clears it.
- A recording also ends by itself, with `failed` false, when its file
  reaches the 16 MB that a drive file may hold. Start again for a new
  file.
- Call `start` and `stop` from the main thread. `start` does nothing
  while a recording runs, and `stop` does nothing when none does.
  What was handed out before `stop` is still written.
- **Make one recorder, with a scope that lives as long as the
  activity.** A recorder made inside one screen stops when that
  screen closes. When the scope ends, the recording ends and its file
  is closed.
- Nothing in the app calls it yet. Diagnostics, in step 5, gets a
  "Record this drive" switch that does.

What it can miss, and what it cannot:

- It sees every position that one thread hands out, however fast: a
  plain callback, a coroutine that sets a hundred in one go, or a
  source that sets two for each fix. It listens right where a
  position is handed out, before the source does anything else.
  `RightThere` in `drive/DriveRecorder.kt` says why "unconfined" was
  not enough.
- **One limit is left, and it is the flow's.** A `StateFlow` holds
  only its newest value. When two threads hand out positions at the
  very same moment, one can be gone before anyone could look. No
  source does that today. A source that ever does must offer a flow
  that keeps a few values back, and the recorder takes that flow as
  it is.
- `drive/CarPositionSource.kt` has no member for "what to record."
  Until it does, whoever makes the recorder picks the flow by hand.

Where the files go:

- In the app's own storage, in `files/drives/`. That needs no
  permission, and no other app can read it. Nothing is sent anywhere.
- A recording is named for the moment it began, in UTC, such as
  `drive-2027-01-01-143005.csv`. If that name is taken, it gets `-2`
  at the end, then `-3`. Nothing is ever written over.
- A new file holds the line of column names at once, so a recording
  is a drive from its first moment.
- **Each line is handed to Android at once, and Android puts it on the
  disk a little later.** An app that is killed or crashes loses
  nothing. If the power is cut outright, the last few seconds of the
  drive can be lost: after a hard kill of a whole emulator, a file of
  43 positions held 40. The recorder does not force each line onto
  the disk, because that is a write to the flash chip every second of
  every drive. What the head unit loses when the car is switched off
  is not known yet.
- Nothing deletes old recordings, and nothing copies one off the unit
  yet. Both are in ROADMAP.md as known gaps.
- **A recording says where someone has been.** Never commit one, and
  never paste lines from one into a pull request. The repo holds
  made-up drives only.

On an emulator, the `debug` build lets you read a recording. The `car`
build does not, because it is not debuggable.

```bash
"$SDK/platform-tools/adb" -s emulator-5556 shell \
  run-as app.repaved.launcher.debug ls files/drives

"$SDK/platform-tools/adb" -s emulator-5556 exec-out \
  run-as app.repaved.launcher.debug \
  cat files/drives/drive-2027-01-01-143005.csv > /tmp/drive.csv
```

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
  Android 10 with no Google, set to 1280x480 at 160 dpi. The recipe is
  below.
- Unit tests read `../scenarios/` and never touch the internet.
- Record a drive once and replay it. Include tracks in Berlin, London,
  Sydney and Tokyo.
- Five made-up drives are in `../scenarios/drives/`: Berlin, London,
  Sydney, Tokyo and Naples, Florida. Each has turns, a wait at a light
  and a stretch with no fixes. `TestTracks.kt` in the tests reads them.
- A sixth, `berlin-corner`, is a miss that became a test. Its car
  takes a corner far too fast on purpose. The tests play all six
  through `SteadyCar`. A replay in the app does not go through it, so
  feed a drive through GPS to see what `SteadyCar` does with it.
- The emulator proves that it works. Only the head unit proves that it
  is smooth. Never report a speed from an emulator as if it were the
  car's.

### The emulator

Make one of your own, named after your branch, on a free port. Pass its
serial to every `adb` command. Below, the branch is `app/map` and the
port is 5556.

The SDK must already hold three parts: `emulator`, `platform-tools` and
`system-images;android-29;default;x86_64`. If one is missing, ask Niko
before you install it. Google's `sdkmanager`, `avdmanager` and
`android` tools collect usage data, and the first one installs a second
tool in `~/.android/`. Pass `--no-metrics` every time, or do not run
them at all.

This recipe needs none of them. The emulator is described by two small
files that you write by hand, in a folder of your own on a disk. Name
it after your branch. Do not put it under `/tmp`: on some machines
`/tmp` is memory, and an emulator's files start at a quarter of a
gigabyte and grow.

```bash
SDK=$HOME/Android/Sdk
export ANDROID_HOME=$SDK ANDROID_SDK_ROOT=$SDK
export ANDROID_AVD_HOME=/var/tmp/repaved-app-map/avd

mkdir -p "$ANDROID_AVD_HOME/app-map.avd"

cat > "$ANDROID_AVD_HOME/app-map.ini" <<EOF
avd.ini.encoding=UTF-8
path=$ANDROID_AVD_HOME/app-map.avd
target=android-29
EOF

cat > "$ANDROID_AVD_HOME/app-map.avd/config.ini" <<EOF
avd.ini.encoding=UTF-8
image.sysdir.1=system-images/android-29/default/x86_64/
tag.id=default
abi.type=x86_64
hw.cpu.arch=x86_64
hw.cpu.ncore=4
hw.ramSize=2048
hw.lcd.width=1280
hw.lcd.height=480
hw.lcd.density=160
hw.keyboard=yes
hw.dPad=yes
hw.gpu.enabled=yes
hw.gpu.mode=host
EOF

"$SDK/emulator/emulator" -avd app-map -port 5556 -memory 2048 \
  -no-window -no-audio -no-snapshot -gpu host -no-metrics
```

The emulator gets 2 GB. The head unit has 3.6 GB, but several
emulators share one computer, and the map runs in 2. The recipe used
to set the data partition to 2 GB as well. That line did nothing: the
partition comes out at 5.8 GB with it or without it.

The last command runs until the emulator stops, so start it in the
background. The emulator is up after 10 to 25 seconds, when this prints
1:

```bash
"$SDK/platform-tools/adb" -s emulator-5556 shell getprop sys.boot_completed
```

**Call `adb` by its full path, every time,** as the commands here do. A
machine can hold two versions of `adb`. A bare `adb` of the other
version restarts the server that every agent shares.

```bash
# The other size, and back.
"$SDK/platform-tools/adb" -s emulator-5556 shell wm size 1920x720
"$SDK/platform-tools/adb" -s emulator-5556 shell wm size 1280x480

# Night, and day. This image lets only root switch, so become root
# once.
"$SDK/platform-tools/adb" -s emulator-5556 root
"$SDK/platform-tools/adb" -s emulator-5556 shell cmd uimode night yes
"$SDK/platform-tools/adb" -s emulator-5556 shell cmd uimode night no

# A picture with no system bars. Hide them once, start the app, wait
# about 10 seconds for the tiles, then take it.
"$SDK/platform-tools/adb" -s emulator-5556 shell \
  settings put global policy_control "immersive.full=*"
"$SDK/platform-tools/adb" -s emulator-5556 exec-out screencap -p > map.png

# Stop the emulator when you are done.
"$SDK/platform-tools/adb" -s emulator-5556 emu kill
```

- **Use `-gpu host`.** With the software renderer,
  `-gpu swiftshader_indirect`, MapLibre logs `std::bad_alloc` and draws
  no labels and no icons, with our style or any other. A machine with
  no graphics card cannot check the map's labels this way.
- **About 1 start in 27 shows nothing.** The whole screen stays one
  flat gray, `#303030`, and never recovers. It is the emulator's
  graphics driver, not the app. MapLibre's drawing thread and Android's
  own wait on the same lock while the map's surface is made. One
  agent counted 3 in 80 starts. Any script that takes pictures must
  check for a flat screen, stop the app and start it again. Nobody
  knows yet whether the head unit's driver can do the same.
- **Compare pictures with a tolerance, not a count.** Two starts of one
  build are never the same pixel for pixel. At 1280x480, up to about
  40 pixels differ, and none by more than 8 levels of color out of
  255. So ignore any pixel that moved by 8 levels or less, and look at
  what is left. A count of pixels that differ tells you nothing.
- Stop the emulator whenever you are not checking something, and
  look at the computer's free memory before you start it.
- After the emulator has stopped, delete `/var/tmp/repaved-app-map`,
  and the one file that the emulator leaves in the home folder,
  `~/.android/modem-nv-ram-5556`.

### A drive, from a computer

The map follows GPS now, so a test needs fixes that move and turn.

`adb emu geo fix` cannot do it. It sets a place and a speed but never
a heading, and the emulator then hands Android that same fix again
every second, with a heading of 0. The emulator's gRPC port takes a
heading as well. Start the emulator with two more options, and a port
of your own:

```bash
"$SDK/emulator/emulator" -avd app-map -port 5556 -memory 2048 \
  -grpc 8556 -grpc-use-token \
  -no-window -no-audio -no-snapshot -gpu host -no-metrics
```

Keep `-grpc-use-token`. With `-grpc` alone, the emulator listens on
every network address and checks nobody. With the token it listens on
this computer only.

This sends one fix: latitude, longitude, speed in meters a second and
heading in degrees. It needs only `python3` and `curl`. Change the
name and the port to your own.

```bash
python3 - 52.5163 13.3777 12 90 <<'FIX'
import glob, os, struct, subprocess, sys
AVD, PORT = "app-map", 8556
fix = [float(number) for number in sys.argv[1:5]]
message = b"".join(
    bytes([(field << 3) | 1]) + struct.pack("<d", number)
    for field, number in zip((2, 3, 4, 5), fix))
running = glob.glob("/run/user/%d/avd/running/pid_*.ini" % os.getuid())
mine = next(f for f in running if "avd.name=%s\n" % AVD in open(f).read())
token = next(line.split("=", 1)[1].strip()
             for line in open(mine) if line.startswith("grpc.token="))
read, write = os.pipe()
os.write(write, b"authorization: Bearer " + token.encode())
os.close(write)
subprocess.run(
    ["curl", "-s", "--http2-prior-knowledge",
     "-H", "content-type: application/grpc", "-H", "te: trailers",
     "-H", "@/dev/fd/%d" % read, "--data-binary", "@-", "-o", "/dev/null",
     "http://127.0.0.1:%d/android.emulation.control.EmulatorController"
     "/setGps" % PORT],
    input=b"\0" + struct.pack(">I", len(message)) + message,
    pass_fds=[read], check=True)
FIX
```

- Send one fix a second along real streets in a public city center.
- Android gets each fix twice: once when you send it, and once more
  at the emulator's own tick, which comes every second. `dumpsys
  location` shows when each fix arrived, after `et=`. Send yours just
  before the tick and the two land together.
- The emulator cannot be told to stop sending. For a tunnel, switch
  location off in Android and on again:
  `settings put secure location_mode 0`, then `3`.
- To see how evenly the map moves, count the frames that were shown:
  `dumpsys SurfaceFlinger --latency` with the name of the map's
  layer. `dumpsys SurfaceFlinger --list` shows the names. The map's
  starts with `SurfaceView`.
- Several emulators on one computer slow each other down. The same
  drag drew between 1 and 15 frames a second while four were running.
  Never compare two ways of drawing unless the computer is quiet.
- A busy computer also brings the flat gray start far more often
  than 1 in 27. With four emulators running, a build of `main` from
  before step 3 showed it in 4 of 30 starts.
- A fresh install asks for location before it reads GPS. A script
  that wants no card grants it first, with `pm grant` and
  `android.permission.ACCESS_FINE_LOCATION`. A test build started at
  a typed spot reads no GPS, so it never asks. It does show the car's
  arrow at that spot.

### Another spot, from a computer

A test build can start somewhere else, so you can look at another city
without a new build. The release build ignores this.

```bash
"$SDK/platform-tools/adb" -s emulator-5556 shell \
  am force-stop app.repaved.launcher.debug

"$SDK/platform-tools/adb" -s emulator-5556 shell am start \
  -n app.repaved.launcher.debug/app.repaved.launcher.MainActivity \
  --es at "52.5170,13.3889" --es turn "90" --es driver "right"
```

`at` is latitude and longitude. `turn` is the heading in degrees. With
no `turn`, the spot has no heading, and the map faces north. `driver`
puts the controls on the right. The first command stops the app, so
that it starts fresh.

### A replay, from a computer

A test build can start with a drive to replay. The release build
ignores this too.

```bash
"$SDK/platform-tools/adb" -s emulator-5556 shell \
  am force-stop app.repaved.launcher.debug

"$SDK/platform-tools/adb" -s emulator-5556 shell am start \
  -n app.repaved.launcher.debug/app.repaved.launcher.MainActivity \
  --es replay "berlin" --es speed "8"
```

- `replay` is the name of a drive, with or without `.csv`. Both test
  builds carry `berlin`, `london`, `sydney`, `tokyo`, `naples` and
  `berlin-corner`, straight from `scenarios/drives/`. The name of a recording that was
  made on the unit works too, and is looked for first.
- `speed` is how many times faster than the drive to play it. Leave it
  out for normal speed. At normal speed the shortest drive, London,
  takes 2 minutes 25 seconds, and the longest, Sydney, takes 3 minutes
  6 seconds. The first lines of each file say when the car waits at
  the light and when the fixes stop.
- A replay wins over `at`, `turn` and GPS. `driver` still works.
- The drive is read off the main thread. The map has no position
  until that is done, which is a blink for the made-up drives.
- When the drive is missing or bad, the map shows the spot from `at`,
  or the usual start spot, and one line in logcat says why. It does
  not fall back to GPS: the source is picked before the file is read.

```bash
"$SDK/platform-tools/adb" -s emulator-5556 logcat -d -s 'Repaved:*'
```

- Until step 3 lands, the map jumps to each new position, about once
  a second at normal speed. It does not glide.

To replay a file of your own, it has to get into the app's storage.
Only the `debug` build lets a computer put it there:

```bash
"$SDK/platform-tools/adb" -s emulator-5556 shell \
  run-as app.repaved.launcher.debug mkdir -p files/drives

"$SDK/platform-tools/adb" -s emulator-5556 shell \
  run-as app.repaved.launcher.debug \
  sh -c "'cat > files/drives/my-drive.csv'" < my-drive.csv
```

Then start the app with `--es replay "my-drive"`.

- **The `car` build has no way in.** It is not debuggable, so `run-as`
  is refused. It can replay the five drives it carries and the
  recordings it made itself, and nothing else.
- A made-up drive that every build should carry goes in
  `scenarios/drives/`. That folder's guide says how. Never put a real
  drive there.

## Done means

- The checks pass from a clean clone, and on GitHub.
- Pictures at both sizes are in the pull request, next to the drawing.
- It works with the keyboard alone, offline, and in another country.
- The pull request lists what only a test in the car can settle.
