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

**With keys, the map is one stop, and moving it is a mode.** When the
arrow keys reach the map, it shows the focus ring at the edge of the
screen and one line that says what to press. Enter starts moving the
map, the arrows move it, and Enter or Back ends it. If the arrows
moved the map whenever it held the focus, they could never leave it to
reach a button. Vela's D-pad rules record that mistake. After a drag,
Back goes back to following the car. *Agent, Jan. 1.*

**The focus ring is white at night, as drawn, and dark by day.** The
drawings show it only at night. A white ring cannot be seen around a
white button on a light map. It shows only while the driver uses keys,
and is gone from the next touch on. *Agent, Jan. 1.*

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

**Names are drawn in the local script, every script at one size.** The
label font has Latin and Russian letters and little else. Chinese,
Japanese and Korean come from the device's own font, which the map
engine can draw by itself. Twenty-two more scripts, such as Greek,
Thai, Hindi and the rest of Vietnamese, come from the fonts that
Android keeps on every device, so they add nothing to the app. Only
Arabic and Hebrew ship, from Noto Sans, because the engine can put
right-to-left letters in order only from its own letter files. All of
it added about 0.6 MB to a build of 69 MB. A device that lacks a
script's font does not draw names in that script at all, and the app
logs it. What the engine would leave of such a name is stray digits
that read as road numbers. *Agent, Jan. 1.* It said until Jan. 2 that
the device loses those letters. To undo: ship letter files for a
script, and take it off the device list in `app/map/make.style.mjs`.

**The label font ships as letter files, not font files.** The first
build read two font files. On that path the map engine never wraps a
long name, so place names ran wide where the drawing has two lines,
and it took every letter, so the device's fonts were never asked.
Letter files are the engine's older path and do not have those
limits. This replaces the choice made in step 2 of 0.1. *Agent,
Jan. 1.*

**A road's country comes from where it is.** The map's tiles do not
name the country, and the look of a number is not enough: France
writes "A 13" the way Germany writes "A 100". The style holds rough
shapes of five countries and asks whether a road lies inside one.
Each land border is nudged out by about 4 kilometers (2.5 miles), so
a town that sits on the line is in. Two borders are nudged in by
about 2 kilometers (1 mile) instead: Germany's with France and
Luxembourg, which write numbers the same way, and the United
Kingdom's with Ireland, so that no Irish road gets the United
Kingdom's signs. A town right on such a line gets plain plates.
*Agent, Jan. 1.* Until Jan. 2 the borders were not nudged, and eight
American downtowns fell outside.

**Five countries have road signs of their own:** the United States,
Germany, the United Kingdom, Australia and Japan. Any other road
number sits on a plain white plate, as written. The signs are simple
takes on the real ones, with no words in the picture. *Agent, Jan. 1.*

**Outside the United States a road's name is placed before its
number, and the biggest roads show the two in turn.** A sign goes
only on a road that is signed on the ground: motorway, trunk,
primary, secondary or tertiary. The first take put a plate on
anything with a number, and the plates pushed most names off London's
main streets and sat on the platforms of Tokyo Station. The second
put every name first, and then a main road's name filled the road
and its number never showed. Three ways were weighed. Signs first
but far apart would cost a short street its only name. Name and sign
as one label cannot be drawn: the number is text on a picture, and
the engine cannot lay a picture under part of a label. So it is
fewer repeats of the name: on a motorway, trunk or primary road with
a number, the name is placed half as often, a sign takes the place
between, and the name fills any place a sign left. Trying signs more
often was tried and dropped, because a wide gap then takes two or
three. A stretch of road with one place still shows a name or a
sign, not both. A main road's name still comes before a small
street's, so the signs that take turns do too. Every other sign is
placed after every name. *Agent, Jan. 2.*

**The lab's three American signs are left as the lab drew them,** on
every kind of road and above the street names. U.S. roads look as
they did before step 6, apart from a plain plate on state roads.
*Agent, Jan. 2.*

**English street words are shortened only in the United States, the
United Kingdom, Ireland, Australia and New Zealand. German ones are
shortened anywhere.** French and Spanish names end in some of the
same words as English ones, so English needs the place. No other
language ends a name in "straße". Every other language is left as
written until it has a list of its own. *Agent, Jan. 1.* Ireland and
New Zealand were added on Jan. 2. Canada and other places with
English on the street signs are still left long.

**Before GPS knows where the car is, the map says so with a gray
arrow, or with no arrow.** Until the first fix, it shows the place
where Android last saw the car, with the arrow in gray, as on screen 4.
With no fix for 5 seconds, as in a tunnel, the arrow stands still and
turns gray again. When no place is known at all, when the driver
refuses location, and on a unit with no GPS receiver, the map rests on
the start spot, a public city center, with no car on it. Nothing else
says that GPS is missing. *Agent, Jan. 1.* The unit with no receiver
was added on Jan. 2. It used to get a car at the start spot.

**The car is the arrow from screen 5,** with a white edge and a soft
circle. The map lab's pictures show a white disc with a blue arrow
instead. The brief names screen 5 for following the car, and only the
arrow has a gray form. By day the blue is the deeper one from the lab,
because the pale blue of the night drawings is weak on a light map.
The app draws the arrow over the map. It is not a layer of the map
style. *Agent, Jan. 1.* To undo: while the map is dragged, the arrow
and the map are drawn by two threads, and the arrow can run ahead of
the map's picture. If that shows in the car, make the arrow a layer
of the style.

**The map turns only when the car moves faster than 3 meters a
second,** about 11 km/h (7 mph), **and only when two fixes in a row
agree.** Slower than that, a GPS heading is mostly noise, so the last
good heading is kept. One wild heading turns nothing. The number is
Vela's. *Agent, Jan. 1.* The second fix was added on Jan. 2. To undo:
if the map fails to turn in a parking lot, derive the heading from the
last few meters driven before lowering the number.

**The car drives unless there is proof that it stands.** The two
mistakes do not cost the same. A parked car that is drawn a few meters
off is a blemish. A map that stops while the car drives is useless,
and the driver cannot fix it. So when in doubt, the map follows the
GPS. There are two tests:

- The speed. Two fixes in a row that report less than half a meter a
  second, and the car stands. Two in a row that report more, and it
  drives.
- The place, which has the last word. Three fixes in a row farther
  from the spot where the car is held than 15 meters, and than three
  times their accuracy, end any stand, whatever the speed says. So a
  parked car gives way to a leap: three fixes in a row 60 meters away
  move it there.

A heading is never asked. A heading that swings is what a corner looks
like. A receiver that reports no speed is held only after twelve fixes
in a row within 10 meters of their middle, which a car at 10 km/h
never gives. A car that stands is drawn where it stopped, with the
heading it had. *Agent, Jan. 2.* It replaces a rule from earlier that
day, under which the car stood unless its fixes agreed that it drove.
That rule took a sharp turn for a parked receiver. It then took the
car's own speed for noise and believed nothing under twice that, so
one corner stopped the map for the rest of a drive. To undo: what this
gives up is in `ROADMAP.md` under known gaps. A parked car whose
receiver reports a speed that is not there, or no speed, is followed,
and drifts. Read the unit's motion sensor to fix that. Do not bring
back a rule that lets a heading, or a noise level that the code
learned, stop the map.

**A fix that arrives late is dropped whole.** A fix that is no newer
than the last one says nothing about where the car is now. *Agent,
Jan. 2.*

**The drawn car trails the real one by about a second.** The map
glides from each GPS position to the next and never guesses ahead. A
guess overshoots every stop and is wrong through a bend. Each glide
lasts 1.15 times the longest of the last five gaps between positions,
so a receiver that runs late now and then does not leave the car
standing. *Agent, Jan. 1.* The longest gap replaced a running average
on Jan. 2. To undo: guess ahead along the road once there is a route
to follow.

**MapLibre moves the camera between positions by itself.** Each new
position is one order: move there in about a second. The app's own
code runs once for each position, not once for each frame. MapLibre
still works out every frame of the move on the main thread, so a busy
main thread makes the map stutter. *Agent, Jan. 1.* The last sentence
was added on Jan. 2. This entry never said otherwise, but a comment in
the code did, and a second check proved it wrong. The same day, a
check found the third sentence untrue after Recenter on a drive: each
new position pushed on the end of the camera's way back, so the app
drew every frame until the car stopped. The way back now lasts its
400 milliseconds and no longer, and the sentence holds from then on.

**A drag stops the following, and two fingers cannot tilt or turn the
map.** The map is always tilted and turned the way the car heads, and
neither gesture could be done with keys. A pinch zooms. Recenter puts
the zoom back. *Agent, Jan. 1.*

**Recenter sits just above the map credit,** 18 higher than on screen
5. The drawing has no credit, and the button would cover half of it.
The zoom buttons are where the drawing has them, by the middle of the
pair. *Agent, Jan. 1.*

**Location is asked with our own card first, once.** It is the
Location card from screen 33, with its words. Allow brings up
Android's own question. "Skip to the map" and Back put the card away.
Either way the app never asks again, and Android's own settings are
the place to change the answer until a settings screen exists. The
asking itself is the brief's. *Agent, Jan. 1.* The way out was called
"Not now" until Jan. 2. That promised a later that this version does
not have.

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
Jan. 1.* Two things on the map are kept apart from it: road-number
signs, whose pictures and rules live in `app/map/`, and street words,
which follow the language of the street. *Agent, Jan. 2.*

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

**The app holds four permissions.** Two are internet, and network
state, which the map library reads before it tries a download. Android
grants both at install and never asks. *Niko, Jan. 1.* It was an
agent's pick until he confirmed it. The other two are location,
precise and approximate, so that the map can follow the car. The 0.1
brief decides them: "Ask for location, once, in plain words." Android
12 and later ignore a request for the precise one alone, so both are
listed, and the driver sees one question. *The 0.1 brief, Jan. 1.*
Wi-Fi state, which the map library also lists, stays out of the
manifest. AndroidX adds a permission of its own, the app's ID followed
by `.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. It is signature-level,
so only the app itself can hold it, and the driver never sees it. This
entry used to say that the app kept two permissions, and that location
would come back when the map follows the car.

**Spotless with ktlint checks the format,** at 80 columns from
`.editorconfig`. It is told which files to check, so it does not depend
on how the Android plugin lays out its folders. *Agent, Jan. 1.*

**GPS comes straight from Android's location manager,** with no
Google Play services, and only while the app is on the screen. Each fix
goes through Vela's position filter, cut down to a car's tuning.
*Agent, Jan. 1.*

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
