# Decisions

What is settled, and why, so nobody argues it twice. Changing one is
fine. Bring evidence against the reason, not a preference.

- **Niko** at the end means the owner decided it. Only he changes it.
- **Agent** means an agent picked it while planning. Any agent may
  change it with a good reason, in the same pull request as the code.
- Dates run from Dec. 29, 2026, to Jan. 2, 2027.
- "After 1.0" and "later" mean logged, not scheduled.

Add new entries at the end of their section. When one replaces another,
edit the old entry and say what it used to be.

## The product

**The first version only has to replace the launcher Niko drives with
today.** That is a live map, a music card, our own weather card, a left
bar with favorites, a plain app grid, place search, saved places,
directions with on-screen turns, map look settings and a backup file.
Anything more has to earn its place. *Niko, Dec. 29.*

**It is made to be given away.** Any owner of an Android head unit
should be able to install it, in any country. Never plan around terms
that allow personal use only. *Niko, Dec. 29.*

**No setup work for anyone.** No files built on a desktop, no copying to
the unit, no required keys. *Niko, Dec. 29.*

**Worldwide.** The United States is the main region, not the only one.
*Niko, Jan. 1.*

**A new app that borrows, not a fork.** Navigation, location, voice and
offline maps come from Vela's open parts. Launcher parts come from Femto
Car Launcher. *Niko, Dec. 29.*

**The license is GPLv3.** The code we borrow from Vela requires it.
*Niko, Dec. 29.*

**The package ID is `app.repaved.launcher`.** Niko owns repaved.app. The
ID can never change after the first release. *Niko, Jan. 1.*

**Test builds are `app.repaved.launcher.debug`,** so one can sit beside
the real app. Not `.test`, because Android's build tools already use
that ending. *Agent, Jan. 1.*

**The name does not promise privacy.** GPS plus an internet connection
can never be fully private. The app gets as close as it can and lists
what it sends. *Niko, Dec. 30.*

**No special support for any car's knob.** The app is simply accessible:
a clear focus ring, and arrow keys and Enter that make sense. *Niko,
Dec. 29.*

**Left out on purpose:** phone and calls, messages, an assistant button,
parked games and video, radio and podcast tabs, and a separate Now
Playing screen. *Niko, Dec. 29.*

## Home screen and cards

**The map is the home screen.** It runs edge to edge with cards floating
on top, after the December 2026 Android Auto redesign. It is always
tilted and turned the way the car is heading, with or without a route.
*Niko, Dec. 29.*

**Cards sit in fixed places.** There is no free-form grid to arrange.
*Agent, Dec. 29.*

**Each extra is Auto, Show or Hide.** Auto keeps it hidden until it is
set up and has something to say. Wi-Fi status stays on. Battery and
mobile signal start hidden. *Niko, Dec. 29.*

**No pop-ups over the map** for "no internet" or "finding GPS." A car
can take a minute to get online at each start, so show the saved map,
weather and last song quietly. *Niko, Dec. 29.*

**No showpiece effects.** No neon themes, spinning 3D cars, animated
gauges or theme packs. *Niko, Dec. 29.*

**The left bar holds the clock, Wi-Fi, map, favorites and the app grid
button.** There is no music button. *Niko, Dec. 29.* There is room for
three favorites. *Agent, Dec. 30.*

**The controls sit on the driver's side.** The side belongs to the car,
not the country: driving from England to France must not flip the
screen. The app guesses once at first start, asks, and then only the
driver changes it. People import cars with the wheel on the other side,
so the setting always exists. *Niko, Jan. 1.*

**The music card mirrors the now-playing notification.** It shows
whatever app is playing, with that app's artwork and buttons. Tapping it
opens that app. It has a simple look and one with big artwork. The
launcher does not sort audio into types. *Niko, Dec. 29.*

**The weather card is ours,** and it refreshes by itself when Wi-Fi
comes back. Open-Meteo is the default. The National Weather Service
covers the United States and adds warnings. AccuWeather is out. *Niko,
Dec. 29.*

**A blank temperature is never shown as a number.** Weather stations
sometimes send none. Use Open-Meteo's instead. *Agent, Dec. 29.*

**Weather warnings hide where there is no source for them.** *Agent,
Jan. 1.*

## App grid

**A to Z, and always what is installed.** Apps appear by themselves. An
app that is uninstalled leaves the grid and the left bar at once, and
never leaves a broken icon. *Niko, Dec. 29.*

**Pin, rename and hide are in the first version.** Each is a small
setting for one app. *Agent, Dec. 29.*

**Dragging, folders and custom icons wait.** A custom order needs saved
positions, rules for new and removed apps, and a way to do it with arrow
keys. *Agent, Dec. 29.* Niko wants as many of the usual launcher options
as possible over time.

**Every icon keeps its own art, cut to one shape.** The shape is set for
all apps at once. Android hands a launcher each icon as two uncut layers
and lets the launcher cut them. *Niko, Dec. 29.*

## Map

**MapLibre Native draws it.** Vela uses it, and Vela felt polished when
Niko tried it on the head unit. *Niko, Dec. 29.*

**The style is our own.** The stock OpenFreeMap style is not good enough
to ship. Day is the "Brighter" set and night is ours. *Niko, Dec. 29.*

**Online first, saved as you go, with region packs as the fallback.**
This holds only if the online map is never blurry and answers a touch
right away on the head unit. If either fails in 0.1, packs come first.
*Niko, Dec. 29.*

**Tiles come from OpenFreeMap.** It needs no key, and its terms allow a
download that the user starts, up to 3,000 tiles and 50 MB each.
*Agent, Dec. 29.*

**Tapping Start saves the map along the route.** Long drives save less
street detail between cities. *Agent, Dec. 29.*

**Traffic is never drawn on the map.** It may be used later to improve
the arrival time. The first version has none. *Niko, Dec. 29.*

**Font, capitals, weight and label size are settings,** and the preview
is the real map. Three presets: DINish in mixed case, medium, normal
size; Roboto in capitals, semibold, small; Google Sans in capitals,
semibold, small. *Niko, Dec. 29.* The default is the DINish one. *Agent,
Dec. 29.*

**Day, Night and Follow system** set the colors. *Niko, Dec. 29.*

**Road numbers wear each country's own style,** and street words are
shortened by language or not at all. The first draft handled only the
United States. *Agent, Jan. 1.*

**The app draws the map credit itself,** as a line that is always
there, in words from the string file. MapLibre's own credit is a button
that opens a dialog in the library's words, so it is off, and so is
its logo. *Agent, Jan. 1.*

**On a bigger screen, the extra room goes to the map.** The room kept
for the bar and the cards stays the same in dp, and the car keeps its
share of the height. The drawings cover only 1280x480. *Agent, Jan. 1.*

## Search and places

These rules were tested on 34 searches in one city and on trips across
the country. The cases are in `scenarios/`.

1. Words for a kind of place ("gas," "coffee," "ATM") return the nearest
   ones, never a match on the name.
2. An address in that country's own order is looked up as an address
   first. Germany puts the house number last, and Japan uses blocks.
3. An exact name nearby wins, nearest first.
4. Otherwise fix the spelling against nearby names, and also ask Photon.
5. Results past about 50 kilometers (30 miles) are dropped, unless they
   are a town, airport, park, beach or attraction.
6. If nothing is close, show the single nearest match with its distance,
   clearly far away.
7. For towns, match the whole name, read short forms such as NYC, then
   prefer cities over towns, then the nearest. Nearest wins across a
   border.

**When the map has no good match, look it up online.** Search Wikipedia,
then check Wikidata: drop places that are gone, and turn a team into its
home stadium. Show a short list. Never start driving to a guess.
Remember the choice on the unit. *Niko, Dec. 29.*

## Directions

**Valhalla plans the route online,** on the public server run by
FOSSGIS. It takes one request a second and no more than 1,500 kilometers
in one. Longer trips split near halfway, and the app suggests a stop for
the night. *Agent, Dec. 29.*

**On-screen turns are enough for the first version.** Spoken directions
come later, with a choice between Piper for speed and Kokoro for
quality. *Niko, Dec. 29.*

**The active route is saved from the first day directions exist,** so it
can come back after the car turns off. A failed request never deletes
it. *Agent, Dec. 29.*

**A bad route is fixed by naming the road.** "Take I-75 to I-4" adds
pass-through points for our own engine. This comes later. *Niko,
Dec. 29.*

**Nothing is copied from Google Maps.** Its terms bar using its content
for navigation in another product. Reading the stops in a link that the
driver shares is a later idea. *Agent, Dec. 29.*

**A speed limit that the map does not know is hidden,** never guessed.
*Agent, Dec. 29.*

## Roadbase and region packs

**The offline engine is its own piece, named Roadbase.** It lives in
`roadbase/` at 0.7, moves to its own repo once it works in a car, and is
then offered to Vela's developer. The name has no tie to Vela, so
nothing changes here if the answer is no. *Niko, Jan. 1.*

**It never imports launcher code and never names Vela.** The address of
the list of packs is passed in, so another app can use its own. *Niko,
Jan. 1.*

**Packs are Vela's files, reached through a list that we control.** We
host no maps. If the files move, one list changes and no app update is
needed. *Niko, Jan. 1.*

**Turn-by-turn guidance stays out of Roadbase.** Open kits for that
exist, and Vela's guidance code changes daily and is tangled with
Google's data. *Agent, Jan. 1.*

## Start-up

**No splash screen.** A loading icon the size of one app icon, with the
center line of the R being painted. *Niko, Dec. 30.*

**The details:** 80 pixels, on the map's own background color, shown
only after about a third of a second, and it ends by shrinking into the
car's arrow. Android 12 and later always show a splash, so give it the
same small icon and background. *Agent, Dec. 30.*

## Country signs

**The turn sign, speed limit, distances and our own icon follow the
country.** Map colors, cards and layout never do. GPS picks by default,
and the driver can keep a favorite. *Niko, Dec. 30.*

**The sign changes 2 kilometers (1 mile) past a border,** so a road that
follows the line does not make it flicker. With no GPS yet, it keeps the
last country. *Agent, Dec. 30.*

**`signs/*.json` is the only place** for a country's colors, shapes,
units and time zones. The app and the site both read it. *Agent,
Jan. 1.*

**The home screen entry never moves.** `CATEGORY_HOME` stays on one
permanent activity. Only `CATEGORY_LAUNCHER` aliases may be switched,
and only when the driver taps. Android can forget the default home app
when a home entry changes. *Agent, Dec. 30.*

## Brand

**A road-shaped R on a green highway sign,** with a white border and a
long flat shadow. The name is set in Overpass Bold. The app's own
screens use Figtree. *Niko, Dec. 30.*

**The tagline is "A new surface for the screen you already have."**
*Niko, Dec. 30.*

**Nods to road signs, not pictures of them.** Show the real product,
large. *Niko, Dec. 30.*

## How the app is built

**Kotlin and Jetpack Compose.** Vela and Femto use both, and we reuse
their code. *Agent, Jan. 1.* To undo: this is hard to change after 0.1,
so object early.

**The OpenGL build of MapLibre,** `org.maplibre.gl:android-sdk-opengl`.
The plain `android-sdk` switched to Vulkan at 13.0.0. Vela shipped the
OpenGL build at 13.6.1 when it ran well on the head unit. *Agent,
Jan. 1.* To undo: swap the artifact and measure both in the car.

**One app module, split by feature,** plus `roadbase/` from 0.7. Agents
can then work side by side without a maze of modules. *Agent, Jan. 1.*

**Test builds share one throwaway key that lives in the repo,** so any
agent's build can update another's. It protects nothing. The release key
is Niko's and never comes near the repo. *Agent, Jan. 1.*

**The app keeps two of the map library's five permissions:** internet,
and network state, which the library reads before it tries a download.
Android grants both at install and never asks. The two location
permissions and Wi-Fi state are taken out of the manifest. Location
comes back when the map follows the car. AndroidX adds a third
permission of its own, the app's ID followed by
`.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. It is signature-level, so
only the app itself can hold it, and the driver never sees it. *Niko,
Jan. 1.* It was an agent's pick until he confirmed it.

**Spotless with ktlint checks the format,** at 80 columns from
`.editorconfig`. It is told which files to check, so it does not depend
on how the Android plugin lays out its folders. *Agent, Jan. 1.*

**Services are plug-ins.** Search, routes, weather and the pack list
each sit behind a small interface with a fake for tests. *Agent,
Dec. 29.*

**Sizes come from one set of named values.** A screen never holds a raw
number. *Agent, Dec. 29.*

**Debugging on the unit is planned from the start.** *Niko, Dec. 29.*
The app keeps its own log and crash record, because Android 10 cannot
say why an app last died. The log stays on the unit, and a "Mark a
problem now" button flags a moment. *Agent, Dec. 29.*

**A recorded drive is a CSV file,** with one position on a line and an
empty value for what was not measured. A person can read it, a
spreadsheet can make one, and it needed no new library. GPX was the
other choice. It has no place for a clock that never jumps, and its
current version dropped heading and speed. The rules are in
`app/AGENTS.md`. *Agent, Jan. 1.*

**Recorded drives stay in the app's own storage.** That needs no
permission, and no other app can read it. A drive says where someone
has been, so nothing sends one anywhere. *Agent, Jan. 1.*

**A faster replay shortens the waits and leaves the positions as they
were recorded.** A filter that does its math on elapsed time then sees
the same drive at any speed. The cost: in a faster replay, a position's
elapsed time runs ahead of the unit's clock. *Agent, Jan. 1.* To undo:
squeeze the elapsed times instead, and scale the speeds to match.

**A value from a receiver that makes no sense is recorded as "not
measured,"** and the fix is kept. A speed below zero is an example. A
fix is left out whole only when it is nowhere on Earth, or older than
the fix before it. One bad value must not make a whole recording
unreadable, and the writer never writes a line that the reader
refuses. *Agent, Jan. 2.*

**A drive file may hold 16 MB,** about two days of driving without a
stop. The reader refuses more, so no file can use up the unit's
memory, and a recording ends by itself when it gets there. *Agent,
Jan. 2.*

**Both test builds carry the made-up drives** from `scenarios/drives/`,
44 KB in all, so a replay needs no file copied to the unit. The release
build carries none. *Agent, Jan. 1.*

**The log is plain text on the unit, one file for each run of the
app.** It sits in the app's own storage, in the part that can be read
before the unit is unlocked, so an early start can write to it. It
needs no permission and is never sent. *Agent, Jan. 1.* It was one
file a day until Jan. 2.

**The log never deletes anything because of its date.** A head unit
often starts with a wrong clock, years behind or ahead, until GPS
sets it. The first version judged age by the date and could delete
the first start of a test drive. Now runs are numbered in the order
they happen, which no clock can change. The log keeps every run of
the last 16 different days that its runs name, and never more than
400 runs. For a car driven daily that is two weeks and two days to
spare. A car driven once a week keeps 16 weeks. *Agent, Jan. 2.*

**Diagnostics opens from one small button on the map, pressed twice.**
The bar and the About screen that lead to it in the drawing arrive
later. Two presses work the same by touch and with Enter, and a stray
tap only shows "Press again to open Diagnostics." It is not a long
hold, because nobody knows whether the car's knob can send one.
*Agent, Jan. 1.* To undo: remove the button when About exists.

**The map is a place that focus steps into and out of.** The map
fills the screen, so no arrow points "to the map," and once it has
focus it uses every arrow to move. An arrow with no control to go to
hands focus to the map. Back hands it to the Diagnostics button.
*Agent, Jan. 1.* Step 3 of 0.1 owns the map's keys and may replace
this.

**Save report opens Android's own "save" screen.** The driver picks a
USB stick or a folder there, so the file leaves the unit without a
computer, and the app needs no permission. A unit with no such screen
gets the file in its Download folder. The drawing says "Save report to
USB or Wi-Fi." The button says "Save report," because nothing sends
over Wi-Fi yet. *Agent, Jan. 1.*

**A report can show where the car was, and the screen says so before
it is saved.** "Mark a problem now" writes down where the map was
looking, because "it looked wrong here" is no use without the place.
A map error can hold a tile's address too. *Agent, Jan. 1.*

**A crash record is kept as long as the log holds the run that found
it, and its note stays until someone closes it.** Neither looks at
the clock, which can be wrong when the app crashes and when it starts
again. *Agent, Jan. 2.*

**The crash record covers our own code. The map engine's crashes only
leave a gap.** Catching a crash in native code needs a build tool the
project does not use. So the app also notes whether it was on screen,
and says at the next start when a run "ended without a record." A
power cut looks the same, and a car cuts the power every night, so
that is a line in the log and not a notice. *Agent, Jan. 1.*

**A crash in an optimized build is read with that build's own
table. Every build knows its commit.** The optimizer merges classes,
so a raw trace can name a class that had nothing to do with the
crash. Only the table that the build wrote, `mapping.txt`, gives the
real names, files and lines, and it is kept with every car build that
is handed over. The builds also leave names unshortened, which keeps
the kind of error readable and costs about 0.3 MB. It does not make a
raw trace true. Keeping our own code whole would name our own
methods rightly, for 0.13 MB more, but it stops the optimizer from
working on that code, and nobody could measure what that costs in
speed. So it is not done. *Agent, Jan. 2.* It said "optimized builds
keep real names" until a checker found a trace that named the wrong
classes. To undo the unshortened names: delete
`app/proguard-rules.pro`.

**Dropped frames are counted only while the map moves, against the
screen's own rate.** A still map draws nothing. A move must last three
frames to count. A map that waits for its next step, as between the
20 steps a second of a held arrow key, is not dropping frames. A map
that glides by itself, as when it follows the car, has nothing to
wait for, so every gap in a glide counts in full. Touch
to movement runs from Android's time stamp on the finger to the end
of the first frame that began after it. Memory is the count
Linux keeps, which includes shared memory and reads higher than
Android's, because Android's own count is slow enough to cause the
stutter it would then measure. *Agent, Jan. 1.*

**Units follow the unit's region setting until the app knows the
country.** Android knows which regions sign roads in miles, so the app
keeps no list. From 0.3 the country comes from GPS and `signs/`. The
12-hour clock shows no AM or PM, as in the drawings. *Agent, Jan. 1.*

**The focus ring is white on night colors and near-black on day
colors.** The drawing shows it only at night, and white cannot be seen
on a light panel. The red of an error title is darker by day for the
same reason. *Agent, Jan. 1.*

## Publishing

**Our own F-Droid repo first,** at `fdroid.repaved.app`, on free GitHub
Pages from `repaved/fdroid`. The main F-Droid comes no sooner than
July 1, 2027, six months after the work went public. *Niko, Jan. 1.*

**Built apps never go in this repo.** *Niko, Jan. 1.*

**IzzyOnDroid is out.** Its policy opposes apps made with generative AI.
*Niko, Dec. 29.*

**Work happens in public.** *Niko, Jan. 1.*

## Website

**It lives here and is built from the same Markdown that GitHub shows,**
with Eleventy and markdown-it-comment-blocks. Every page must read well
on GitHub. *Niko, Jan. 1.*

**It hosts its own fonts** and loads nothing from another site. *Agent,
Jan. 1.*

**Niko switches repaved.app to it himself.** Until then it lives at
`https://repaved.github.io/repaved/`. *Niko, Jan. 1.*

**The repo beats the drawings.** Once a page or screen is merged, it
changes here and is never copied back. *Agent, Jan. 1.*

## Checked and ruled out

| What | Why |
| --- | --- |
| Google Maps and its data | Its terms bar use with another product for navigation |
| Mapbox | Use in a vehicle needs a paid license, even for testing |
| TomTom | Its terms leave out automotive and navigation use, including gear added later |
| Apple's map server | Limited to Apple-branded products |
| OsmAnd's pack service | Its terms bar building it into another app without consent |
| Vela's Google features | They read Google's web pages without an account, which breaks its terms |
| One Photon setting for everything | None passed all the searches. Rules are needed. |
| Speaking with Kokoro on the spot | About 3 seconds a line. Prepare lines early instead. |

## Not decided

Do not build these. Bring them to Niko if your work runs into one.

- An AI assistant that uses the driver's own key.
- Live crash and roadwork data.
- Whether the sign border follows the icon shape the driver picks.
- Where Map look sits in the menus.
- The split of work between 0.1 and 0.9. It is in use, but still marked
  as proposed.
