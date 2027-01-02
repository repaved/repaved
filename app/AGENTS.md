# The app

`app.repaved.launcher`, a home screen for cars.

**Built so far:** the project, and our map on the screen at a fixed
spot in day and night colors. That is steps 1 and 2 of 0.1. It is a
plain app, not a home screen yet. Nothing has run on a head unit.

## Commands

Run these from the top of the repo. GitHub runs the same ones on every
pull request, from `.github/workflows/app.yml`. It adds
`--no-build-cache`, so that nothing is reused from an earlier run.

```bash
./gradlew spotlessCheck
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug :app:assembleCar :app:assembleRelease
```

- `./gradlew spotlessApply` fixes most of what the format check finds.
  It does not shorten a long line for you.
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

| File | What it does |
| --- | --- |
| `MainActivity.kt` | Opens the map screen. Reads the test-build extras below. |
| `map/MapScreen.kt` | The map with the credit on top. Follows the system's day or night. |
| `map/MapCanvas.kt` | Wraps MapLibre's view for Compose and sets the camera |
| `map/MapCamera.kt` | Zoom, tilt, scale, and the padding that places the car |
| `map/MapStyle.kt` | Loads the style and its icons from the app's files |
| `map/MapCredit.kt` | The credit line |
| `drive/CarPosition.kt` | Where the car is and where it points. A fixed spot for now. |
| `look/Palette.kt`, `Sizes.kt`, `Type.kt` | Colors, named sizes and text styles |

- `log` has no file yet. Make the folder when you write the first one.
- The map's files are in `app/src/main/assets/map/`: `day.json`,
  `night.json`, `icons/` and `fonts/`. Font licenses are in
  `app/src/main/assets/licenses/`.
- The manifest, `strings.xml`, the Gradle files and the three `look`
  files are shared. Several agents add to them at once. Add your lines
  in a commit of their own, keep it small, and do not reorder what is
  there.
- The start spot in `drive/CarPosition.kt` is a public city center.
  Never put a place where someone tests or lives in a tracked file, a
  test or a commit message. Pass it when you start the app instead.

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

## Map

- The style that ships is in `app/src/main/assets/map/`. Change it
  there. The target pictures and a working browser version are in
  `.scratch/designs/map/`.
- The pixel ratio is 0.67 times the screen's density. The lab draws at
  1920x720 and shrinks by a third, and this matches it.
- Camera padding is in screen pixels. MapLibre 13.6.1 does not scale
  it by the pixel ratio. Measured on the emulator, the car lands 543
  across and 350 down at 1280x480, and 863 across and 525 down at
  1920x720.
- MapLibre cannot use the system's fonts. The app ships DINish, and the
  style names the two files in `font-faces`. That works on an Android
  10 emulator with MapLibre 13.6.1, so there are no letter files.
- DINish covers Latin, Cyrillic and Vietnamese letters. In Tokyo, a
  label in Japanese was not drawn at all, and nothing was logged. Step
  6 of 0.1 decides what fills in.
- Icons are added from `assets/map/icons/` by file name. They are drawn
  at twice their size, and the style's `icon-size` scales them.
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
  Android 10 with no Google, set to 1280x480 at 160 dpi. The recipe is
  below.
- Unit tests read `../scenarios/` and never touch the internet.
- Record a drive once and replay it. Include tracks in Berlin, London,
  Sydney and Tokyo.
- The emulator proves that it works. Only the head unit proves that it
  is smooth. Never report a speed from an emulator as if it were the
  car's.

### The emulator

Make one of your own, named after your branch. `$SDK` is your Android
SDK folder. Pick a free port, and pass its serial to every `adb`
command.

```bash
$SDK/cmdline-tools/latest/bin/sdkmanager \
  "emulator" "platform-tools" "system-images;android-29;default;x86_64"

$SDK/cmdline-tools/latest/bin/avdmanager create avd -n app-map \
  -k "system-images;android-29;default;x86_64" -d pixel
```

The newest `sdkmanager` hands the work to Google's Android CLI. It
downloads that tool into `~/.android/` the first time, and the tool
says that it collects usage data unless it is run with `--no-metrics`.

Then set these lines in the new `app-map.avd/config.ini`, and start it
without a window:

```ini
hw.lcd.width=1280
hw.lcd.height=480
hw.lcd.density=160
hw.keyboard=yes
hw.dPad=yes
```

```bash
$SDK/emulator/emulator -avd app-map -port 5556 \
  -no-window -no-audio -no-snapshot -gpu host
```

- **Use `-gpu host`.** With the software renderer,
  `-gpu swiftshader_indirect`, MapLibre logs `std::bad_alloc` and draws
  no labels and no icons, with our style or any other. A machine with
  no graphics card cannot check the map's labels this way.
- The other size: `adb -s emulator-5556 shell wm size 1920x720`. Go
  back with `wm size 1280x480`.
- Night: this image lets only root switch it. Run
  `adb -s emulator-5556 root` once, then
  `adb -s emulator-5556 shell cmd uimode night yes`, or `no`.
- For a picture, hide the system bars once, start the app, wait about
  10 seconds for the tiles, and take it:

  ```bash
  adb -s emulator-5556 shell settings put global policy_control \
    "immersive.full=*"
  adb -s emulator-5556 exec-out screencap -p > map.png
  ```

- When you are done, stop it with `adb -s emulator-5556 emu kill` and
  delete the AVD.

### Another spot, from a computer

A test build can start somewhere else, so you can look at another city
without a new build. The release build ignores this.

```bash
adb -s emulator-5556 shell am start \
  -n app.repaved.launcher.debug/app.repaved.launcher.MainActivity \
  --es at "52.5170,13.3889" --es turn "90" --es driver "right"
```

`at` is latitude and longitude. `turn` is the heading in degrees, and
`driver` puts the controls on the right. Stop the app first with
`am force-stop app.repaved.launcher.debug`, so that it starts fresh.

## Done means

- The checks pass from a clean clone, and on GitHub.
- Pictures at both sizes are in the pull request, next to the drawing.
- It works with the keyboard alone, offline, and in another country.
- The pull request lists what only a test in the car can settle.
