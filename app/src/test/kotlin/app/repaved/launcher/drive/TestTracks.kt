package app.repaved.launcher.drive

import java.io.File

// The made-up drives that tests replay. They are scenario data, in
// the repo's scenarios folder. Gradle runs unit tests from app/, so
// that folder is one level up. Nothing here touches the internet.
private const val TRACK_FOLDER = "../scenarios/drives"

/**
 * A test track and the public city center it must stay near. The
 * centers are landmarks that any map shows, on purpose. Never add a
 * place where someone tests or lives.
 */
data class TestTrack(
    val name: String,
    val centerLatitude: Double,
    val centerLongitude: Double,
)

val TEST_TRACKS =
    listOf(
        // Unter den Linden at Friedrichstraße.
        TestTrack("berlin", 52.5170, 13.3889),
        // Charing Cross.
        TestTrack("london", 51.5074, -0.1278),
        // Martin Place.
        TestTrack("sydney", -33.8678, 151.2100),
        // Tokyo Station.
        TestTrack("tokyo", 35.6812, 139.7671),
        // The app's own start spot, downtown on U.S. 41.
        TestTrack(
            "naples",
            START_POSITION.latitude,
            START_POSITION.longitude,
        ),
        // A miss that became a test: the corner of Friedrichstraße
        // and Unter den Linden, taken too fast on purpose.
        TestTrack("berlin-corner", 52.5170, 13.3889),
    )

fun trackFile(track: TestTrack): File = File(TRACK_FOLDER, track.name + ".csv")

/** The positions of a test track. A track that is bad fails the test. */
fun positionsOf(track: TestTrack): List<CarPosition> {
    val read = readDrive(trackFile(track).inputStream())

    check(read is Drive) { "${track.name}: $read" }

    return read.positions
}
