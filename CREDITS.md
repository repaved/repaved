# Credits

Other people's work that ships with Repaved. Add a line in the same
commit that brings it in.

## Code

| Project | License | What we took | Where it is |
| --- | --- | --- | --- |
| [hermes-onsite](https://github.com/saxby-tools/hermes-onsite), commit `9e305ce` | AGPL-3.0-or-later. Its owner also owns Repaved and reuses it here under GPL-3.0. | The site's build: the Eleventy config, the link and mark plugins, the layouts' outline, the design page's test and samples, and the workflow | `site/` and `.github/workflows/pages.yml` |
| [Vela](https://github.com/PimpinPumpkin/Vela), commit `e61b188` | GPL-3.0 | The filter that steadies GPS positions, from its `core/src/main/java/app/vela/core/location/PositionFilter.kt`, cut down to a car's tuning, with two numbers from `Stillness.kt` beside it. The rule for which fixes to trust, from `DotFix.kt` and `StartFix.kt` in the same folder. | `PositionFilter.kt` and `SteadyCar.kt` in `app/src/main/kotlin/app/repaved/launcher/drive/` |
| [Kotlin](https://kotlinlang.org), [Jetpack Compose](https://developer.android.com/compose) and AndroidX | Apache-2.0 | The language and the screen toolkit, as libraries | `gradle/libs.versions.toml` |
| [MapLibre Native](https://github.com/maplibre/maplibre-native) | BSD-2-Clause | The map engine, as a library | `gradle/libs.versions.toml` |
| [OkHttp](https://github.com/square/okhttp) and [Okio](https://github.com/square/okio) | Apache-2.0 | Downloads for the map engine, as libraries that it brings in | Inside the app |
| [Gson](https://github.com/google/gson) | Apache-2.0 | Reads map data for the map engine, as a library that it brings in | Inside the app |
| [Timber](https://github.com/JakeWharton/timber) | Apache-2.0 | Logging for the map engine, as a library that it brings in | Inside the app |
| [Gradle wrapper](https://github.com/gradle/gradle) | Apache-2.0 | The small program that fetches Gradle. It builds the app and does not ship in it. | `gradlew`, `gradlew.bat`, `gradle/wrapper/` |
| [sdf_font_tools](https://github.com/stadiamaps/sdf_font_tools), `build_pbf_glyphs` 1.5.1 | BSD-3-Clause | Nothing is copied. It turns the map's fonts into letter files, and does not ship. | `app/map/make.glyphs.sh` runs it |

## Data and services

| Source | Terms | Used for |
| --- | --- | --- |
| [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors | Open Database License 1.0 | The map's data |
| [OpenMapTiles](https://openmaptiles.org/schema/) | CC BY 4.0 | The layout of the map tiles |
| [OpenFreeMap](https://openfreemap.org) | Free with no key. [Terms](https://openfreemap.org/tos/) | Serves the map tiles |
| [Natural Earth](https://www.naturalearthdata.com), 1:10m countries | Public domain | The land borders of Germany, the United Kingdom and the United States, thinned out, so the map can tell which country's road signs and street words a road gets |
| [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors, through [Valhalla](https://github.com/valhalla/valhalla) on the [FOSSGIS server](https://valhalla1.openstreetmap.de) and through [Overpass](https://overpass-api.de) | Open Database License 1.0 | The street shapes and the traffic lights that the made-up test drives in `scenarios/drives/` follow. Test builds carry the drives. |

## Fonts

The license texts sit beside the font files in `site/static/fonts/`.
The app's are in `app/src/main/assets/licenses/`.

| Font | License | Used for |
| --- | --- | --- |
| [Overpass](https://github.com/RedHatOfficial/Overpass), by The Overpass Project Authors | SIL Open Font License 1.1 | Headings on the site |
| [Overpass Mono](https://github.com/RedHatOfficial/Overpass), by The Overpass Project Authors | SIL Open Font License 1.1 | Code on the site |
| [Figtree](https://github.com/erikdkennedy/figtree), by The Figtree Project Authors | SIL Open Font License 1.1 | Reading text on the site, and the drawings of the app's screens |
| [DINish](https://github.com/playbeing/dinish) Medium and Bold, version 4.007 | SIL Open Font License 1.1 | Labels on the map |
| [Figtree](https://github.com/erikdkennedy/figtree), version 2.001 | SIL Open Font License 1.1 | The launcher's own screens |
| [Noto Sans Arabic](https://github.com/notofonts/arabic) Medium, version 2.013, and [Noto Sans Hebrew](https://github.com/notofonts/hebrew) Medium, version 3.001, by The Noto Project Authors | SIL Open Font License 1.1 | Arabic and Hebrew names on the map |
