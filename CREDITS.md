# Credits

Other people's work that ships with Repaved. Add a line in the same
commit that brings it in.

## Code

| Project | License | What we took | Where it is |
| --- | --- | --- | --- |
| [Kotlin](https://kotlinlang.org), [Jetpack Compose](https://developer.android.com/compose) and AndroidX | Apache-2.0 | The language and the screen toolkit, as libraries | `gradle/libs.versions.toml` |
| [MapLibre Native](https://github.com/maplibre/maplibre-native) | BSD-2-Clause | The map engine, as a library | `gradle/libs.versions.toml` |
| [OkHttp](https://github.com/square/okhttp) and [Okio](https://github.com/square/okio) | Apache-2.0 | Downloads for the map engine, as libraries that it brings in | Inside the app |
| [Gson](https://github.com/google/gson) | Apache-2.0 | Reads map data for the map engine, as a library that it brings in | Inside the app |
| [Timber](https://github.com/JakeWharton/timber) | Apache-2.0 | Logging for the map engine, as a library that it brings in | Inside the app |
| [Gradle wrapper](https://github.com/gradle/gradle) | Apache-2.0 | The small program that fetches Gradle. It builds the app and does not ship in it. | `gradlew`, `gradlew.bat`, `gradle/wrapper/` |

## Data and services

| Source | Terms | Used for |
| --- | --- | --- |
| [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors | Open Database License 1.0 | The map's data |
| [OpenMapTiles](https://openmaptiles.org/schema/) | CC BY 4.0 | The layout of the map tiles |
| [OpenFreeMap](https://openfreemap.org) | Free with no key. [Terms](https://openfreemap.org/tos/) | Serves the map tiles |

## Fonts

| Font | License | Used for |
| --- | --- | --- |
| [DINish](https://github.com/playbeing/dinish) Medium and Bold, version 4.007 | SIL Open Font License 1.1 | Labels on the map |
| [Figtree](https://github.com/erikdkennedy/figtree), version 2.001 | SIL Open Font License 1.1 | The launcher's own screens |
