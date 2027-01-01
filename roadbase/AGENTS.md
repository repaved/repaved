# Roadbase

The offline map engine. It lists regions, downloads and updates them,
and answers with an offline map, offline directions and offline search.

**Empty until 0.7.** The one exception: if the online map is slow or
blurry in 0.1, the map part moves up to 0.2. Do not start early because
it looks interesting.

## The wall

Roadbase will leave this repo and become a project of its own. So:

- It is its own Gradle module and package, `app.repaved.roadbase`.
- It never imports `app.repaved.launcher` or anything in `app/`.
- It never names Vela, in code, comments shown to users, or file names.
  The notices that the license requires stay.
- The address of the pack list is passed in. It is never built in.
- It has no screens, and no words for a driver to read.
- It has no turn-by-turn guidance, no voice, no traffic and nothing from
  Google.

## Where packs come from

The files are Vela's, on GitHub Releases. Our repo holds a small list of
links, and the app reads only our list.

| Pack | Regions | All of them | Rebuilt |
| --- | --- | --- | --- |
| Map (`basemap-tiles`) | 452 | 93 GB | Every 30 days |
| Directions (`obf-regions`) | 447 | 19 GB | Every 90 days |
| Search (`poi-packs`) | 462 | 24 GB | Every 30 days |
| Extra listings (`places-overlays`) | 452 | 51 GB | Weekly |

One region, all four packs: Berlin 134 MB, New South Wales 652 MB, the
Tokyo area 1.2 GB, Florida 1.3 GB, England 2.9 GB. The middle region is
about 240 MB. The search file roughly doubles once it is unpacked.
Counted Jan. 1, 2027.

- The map files open without an account and draw in our style. Berlin,
  England, New South Wales and the Tokyo area were tried in a desktop
  browser. They use the same layout as OpenFreeMap (OpenMapTiles).
- **Not tested:** the directions and search files, and anything on
  Android.
- There are no checksums. A daily GitHub job checks the links, records
  checksums and opens an issue when a link fails. Run it once by hand
  before anyone trusts it.
- The app asks before a download, shows the size first and defaults to
  Wi-Fi.
- Packs never go in this repo or in the F-Droid repo.

## Where the code comes from

Start with Vela's `app/src/main/java/app/vela/offline/`, 28 files and
about 4,500 lines. None of them import Google's libraries. Five mention
Google, so read those first. Its offline router is a thin layer on
OsmAnd's router.

Online directions come from Valhalla and offline ones from OsmAnd's
router, so the same trip can get two answers. Test both on the same
drives.
