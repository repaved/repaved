# The app

`app.repaved.launcher`, a home screen for cars.

**Built so far:** the project, and our map on the screen at a fixed
spot in day and night colors. That is steps 1 and 2 of 0.1. It is a
plain app, not a home screen yet. Nothing has run on a head unit.

Step 4 is built too: a drive can be recorded to a file and replayed.
Nothing on a screen starts a recording yet. That switch is step 5's.

It also keeps a log of itself, measures the map, writes down a crash,
and has a Diagnostics screen. That is step 5. See "The log" below.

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

| File | What it does | Who changes it in 0.1 |
| --- | --- | --- |
| `MainActivity.kt` | Starts the app and lists where positions can come from | Steps 3 and 4 each add one line to that list, under the comment that names their source. |
| `Screens.kt` | Everything the app shows: the map, Diagnostics on top of it, and what a key does when no control used it | Step 5, for Diagnostics and the way to open it |
| `TestStart.kt` | Reads a test build's start settings, below | Step 4, to start a replay |
| `RepavedApp.kt` | Runs before any screen. Starts the log, which catches crashes first. | Step 5, for the crash record |
| `map/MapScreen.kt` | The map with the credit on top | Step 3, for zoom and Recenter |
| `map/MapCanvas.kt` | Puts the map's parts together | Shared. One line for each new part, such as step 5's frame timer. |
| `map/MapCameraEffect.kt` | Keeps the camera on the car | Step 3 |
| `map/MapCamera.kt` | Zoom, tilt, scale, and the padding that places the car | Step 3 |
| `map/MapNight.kt` | Says whether the map wears night colors. It asks `look/ColorMode.kt`. | Step 5, for the switch |
| `map/MapEngine.kt` | Makes MapLibre's view and sets its options | Step 6, for the letters that DINish lacks |
| `map/MapStyle.kt` | Loads the style and its icons from the app's files | Step 6 |
| `map/MapLifecycle.kt` | Tells the map when the screen starts and stops | Nobody |
| `map/MapCredit.kt` | The credit line | Nobody |
| `drive/CarPosition.kt` | One moment of a drive: two times, place, heading, speed, accuracy. What is not known is null. | Nobody. Steps 3 and 4 both build on it. |
| `drive/CarPositionSource.kt` | What the map reads positions from. It may have none yet. | Nobody. GPS and replay each implement it. |
| `drive/FixedSpot.kt` | A source that never moves, the start spot, and the reader for a typed spot | Nobody |
| `drive/DriveFile.kt` | Reads and writes a drive as a text file | Nobody. The format is under "Recording and replay". |
| `drive/Replay.kt` | A source that plays a drive back as if it were live | Nobody |
| `drive/DriveRecorder.kt` | Writes what a source gives out to a file on the unit | Nobody. Step 5 calls it from Diagnostics. |
| `look/Palette.kt`, `Sizes.kt`, `Type.kt` | Colors, named sizes and text styles | Shared. Add, do not reorder. |
| `look/ColorMode.kt` | The Day, Night and Follow system setting, and the palette for right now | Step 5 |
| `look/FocusRing.kt`, `Buttons.kt`, `Arrows.kt` | The focus ring, two kinds of button, and which way an arrow key points | Shared. Use them. Do not draw a second ring. |
| `look/UnitFormat.kt` | The one formatter for every number with a unit | Shared. Add a unit here, never on a screen. |
| `log/AppLog.kt` | The log as the rest of the app uses it | Step 5 |
| `log/LogEvent.kt`, `LogStore.kt`, `LogBook.kt` | One event, the files, and the thread that writes them | Step 5 |
| `log/CrashRecord.kt`, `RunMark.kt` | The crash record, and the note that tells a run that ended with no record | Step 5 |
| `log/MapLog.kt`, `MapWatch.kt` | Hooks the log up to the map, and counts what the map does | Step 5 |
| `log/FrameMeter.kt`, `TouchMeter.kt`, `FillMeter.kt`, `Tally.kt` | Frame times, touch to movement, time to fill an area | Step 5 |
| `log/Memory.kt`, `Internet.kt` | Memory held, and when a connection comes and goes | Step 5 |
| `log/Report.kt`, `SaveReport.kt` | The report's text, and where it is saved | Step 5 |
| `log/Diagnostics.kt` and its three parts, `LogWords.kt`, `RingRoom.kt` | Screen 14, and the words for each event | Step 5. Step 4 adds its row where `DiagnosticsTools.kt` says. |
| `log/DiagnosticsDoor.kt`, `CrashNotice.kt` | The button on the map that opens Diagnostics, and the note after a crash | Step 5 |
| `log/LogTestStart.kt` | A test build's start settings for the log, below | Step 5 |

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
  `night.json`, `icons/` and `fonts/`. Font licenses are in
  `app/src/main/assets/licenses/`.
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
- **DINish covers less of the world than it seems to.** The two files
  hold every Western and Central European letter and the Russian
  alphabet. Vietnamese has 102 letters that Western European languages
  do not share, and the files hold 22 of them, about a fifth. They
  hold one Greek letter, and no Arabic, Hebrew, Thai, Korean, Chinese
  or Japanese at all.
- MapLibre drops each letter that the font lacks and draws the rest,
  and logs nothing. So Hanoi reads "Đng Trần Quang Khi", Athens reads
  "α Ααα", and Seoul, Cairo and Tokyo show little more than digits and
  icons. Berlin, London, Sydney and Moscow draw right. Step 6 of 0.1
  decides what fills in. The gap is far wider than Tokyo.
- The map is a place that focus steps into and out of. It fills the
  screen, so no arrow points from a control "to the map," and once it
  has focus it uses every arrow itself to move. So `Screens.kt` hands
  focus to the map when an arrow has no control to go to, and Back
  hands it to the Diagnostics button. Keys that a control or the map
  used never reach that code. Step 3 owns the map's keys and may
  replace this.
- Android's stock focus highlight is switched off for the map view in
  `map/MapEngine.kt`, because it laid a pale haze over the whole map.
  So nothing shows that the map has focus. The launcher's own ring for
  the map is step 3's work.
- Icons are added from `assets/map/icons/` by file name. They are drawn
  at twice their size, and the style's `icon-size` scales them.
- The `sky` setting does not exist on Android yet. Draw the far edge
  some other way if it shows.
- The built-in cache starts at 50 MB and can be raised.
- Credit "© OpenStreetMap contributors, OpenMapTiles, OpenFreeMap" on
  the map.

## The log

The app keeps its own log, because Android 10 keeps nothing and the
owner will not read a computer's log in his car. It is what brings the
numbers back from a test drive.

- It is text files in the app's own storage, one for each run of the
  app, in the part that can be read before the unit is unlocked:
  `/data/user_de/0/<app ID>/files/log/`. Nothing is sent anywhere.
- **Never decide what is old by a date.** A head unit often starts
  with a wrong clock. Runs are numbered in the order they happen, and
  the log keeps the runs of the last 16 different days they name, at
  most 400 runs. That is two weeks of daily driving with two days to
  spare. The crash record lasts as long as the run that found it, and
  its note until someone closes it. None of this reads the clock.
- Write to it from any thread. Before the app has started it, every
  call does nothing, so a unit test needs no fake.

```kotlin
AppLog.write(LogKind.ERROR, mapOf(Fact.WHAT to "..."))
AppLog.error("The weather did not load", reason.toString())
AppLog.firstGps(accuracyInMeters)
```

- **`AppLog.firstGps` is the hook for step 3.** Call it for every GPS
  fix. Only the first of a run is written, with how long it took.
- **Never write for every frame or every GPS fix.** Count in memory
  and let `AppLog` write once a minute, as `log/MapWatch.kt` does. One
  frame costs the watch about 300 nanoseconds on a desktop. A frame
  lasts 16.7 million.
- **The log must never stop the app.** Storage that fails is dropped
  without a word. The one thing that speaks up is a report that could
  not be saved, because someone asked for it.
- `AppLog.error` takes what failed in plain English, for the report.
  The screen shows "Something failed" and the system's own reason. To
  put your own words on the screen, add a kind and its strings.
- **No place goes in an event unless the driver asked for it.** "Mark
  a problem now" writes where the map was looking. Nothing else does.
  A map error can still hold a tile's address, so a saved report says
  in plain words that it can show where the car was.
- The words in the files, `LogKind.code` and the names in `Fact`,
  never change. Old files on a unit still use them.
- A new kind of event needs its words in `log/LogWords.kt` and in
  `strings.xml`. A kind that is only numbers has `shown = false` and
  appears in the report alone.

### What is measured, and how

| Number | How |
| --- | --- |
| Frame times | The time from one finished frame to the next, while the camera keeps moving, whoever moves it. A move must last three frames. If the camera did not move for two turns of the screen after a frame, the map was waiting, and the move is over. So a held arrow key, which steps 20 times a second, drops nothing. A stall in the middle of a move counts in full. |
| Dropped frames | How many more frames the screen could have shown in the same time, at its own rate |
| By touch, by app | A move that a finger started is counted apart. A key counts as the app. |
| Touch to movement | From Android's time stamp on the finger move to the end of the first frame that began after it. A frame that was already being drawn cannot show the move. The screen's own delay is not in it. |
| Time to fill an area | From the first frame with something missing to the next complete one, with how many pieces came from the internet and how many from the cache |
| Memory | What Linux says the app holds, once a minute. It includes shared memory. Android's slower, exact count is taken only for a report. |

- On the emulator, six drags were measured this way and by Android's
  own compositor at once. They agreed each time: 27 frames against 30
  in one drag of 1.8 seconds, with middle gaps of 55 and 50
  milliseconds, and 75 dropped frames against 77. The log counts a
  few frames fewer, because a move's first frames have no frame
  before them. The compositor's gaps come in whole turns of the
  screen. Its command is `dumpsys SurfaceFlinger --latency` with the
  name of the map's layer.
- If the map is ever held to a lower frame rate on purpose, give that
  rate to `MapWatch`. Dropped frames are counted against 60 a second,
  or whatever the screen says.
- **A glide counts every gap.** While the map moves by itself, with
  no finger on it, nothing is "waiting." That covers the app sending
  the camera after the car and the glide after a drag. The watch
  knows a glide by the map engine's own words: a move that was
  announced and has not yet gone idle. So a stall of the thread that
  draws the screens shows up as dropped frames while the map follows
  the car. Whoever moves the camera must do it with `easeCamera` or
  `animateCamera`, which announce the move. A camera set by hand for
  every frame is not announced, and a stall would then pass for a
  wait.
- If that thread stalls while a finger is down, the frame numbers do
  not show it, because the finger's moves wait in the same line.
  Touch to movement shows it.
- Each line of numbers says whether it was counted in day or night
  colors, and a report keeps the two apart.
- "Memory" on the screen and in the report includes memory shared
  with other apps. It read 240 MB where Android's own count said 131.
  Never compare the two.
- A connection gets two lines: one when it comes up, and one when
  Android finds that it reaches the internet. The second is the wait
  that matters for the map. A unit that never checks writes only the
  first.
- The numbers are written once a minute. A crash or a power cut
  loses the last minute of them.

### Diagnostics

- It is screen 14. It opens from the small button on the map, pressed
  twice, until the bar and About exist.
- The row "Record this drive" is left out until the recorder exists.
  Its place is marked in `log/DiagnosticsTools.kt`.
- Save report opens Android's own "save" screen, where a USB stick
  shows up. A unit without that screen gets the file in Download.
- A focus ring sticks out 8 dp. Anything that scrolls cuts it off, so
  give a list that much padding inside, as `DiagnosticsEvents.kt`
  does. Arrow keys scroll only far enough to show the control, not
  its ring, so a control in a list also needs `ringStaysInView()`
  from `log/RingRoom.kt`.

### Read a crash from the car build

The `car` and `release` builds are optimized. **Do not believe a raw
trace from one.** The optimizer merges classes and moves code, so a
frame can name a class that had nothing to do with the crash. One
crash in our own start code read `okhttp3.internal.Util` and
`kotlin.UnsignedKt`. Only the table that the build wrote gives the
real names, files and lines.

**Keep `app/build/outputs/mapping/car/mapping.txt` with every car
build that is handed over.** Without it, a crash from that build can
only be guessed at.

1. Take the table that was kept with the build. If it is lost, find
   `commit=` in the report, check that commit out and run
   `./gradlew :app:assembleCar`. On this machine the same commit made
   the same table in two folders. Do not count on that elsewhere.
2. The report's trace has `r8-map-id-` and a long number. The same
   number must be at the top of the table, after `pg_map_id`. **This
   is the only check there is.** The tool takes any table without a
   warning, and a table from another build gives wrong names and
   wrong lines that look right.
3. Put the trace in a file and run R8's own tool on it. The jar is in
   Gradle's cache, under `com.android.tools/r8/`.

```bash
java -cp r8.jar com.android.tools.r8.retrace.Retrace \
  app/build/outputs/mapping/car/mapping.txt trace.txt
```

A commit that ends in `+changes` was built with work that was in no
commit. Its table cannot be made again. Never hand out such a build.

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
files that you write by hand, in a folder under `/tmp`.

```bash
SDK=$HOME/Android/Sdk
export ANDROID_HOME=$SDK ANDROID_SDK_ROOT=$SDK
export ANDROID_AVD_HOME=/tmp/repaved-app-map/avd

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
hw.ramSize=3600
disk.dataPartition.size=2G
hw.lcd.width=1280
hw.lcd.height=480
hw.lcd.density=160
hw.keyboard=yes
hw.dPad=yes
hw.gpu.enabled=yes
hw.gpu.mode=host
EOF

"$SDK/emulator/emulator" -avd app-map -port 5556 \
  -no-window -no-audio -no-snapshot -gpu host -no-metrics
```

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
- After the emulator has stopped, delete `/tmp/repaved-app-map`, and
  the one file that the emulator leaves in the home folder,
  `~/.android/modem-nv-ram-5556`.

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

Two more settings are for the log. `--es show "diagnostics"` starts on
Diagnostics. `--es crash "now"` crashes the app on purpose after three
seconds, so that the next start shows the note about it.

```bash
# The log of a test build on your own emulator, as it is on disk.
"$SDK/platform-tools/adb" -s emulator-5556 root
"$SDK/platform-tools/adb" -s emulator-5556 shell \
  'cat /data/user_de/0/app.repaved.launcher.debug/files/log/log-*.txt'
```

A log can name a place. Never paste one from a private spot.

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
  builds carry `berlin`, `london`, `sydney`, `tokyo` and `naples`,
  straight from `scenarios/drives/`. The name of a recording that was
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
