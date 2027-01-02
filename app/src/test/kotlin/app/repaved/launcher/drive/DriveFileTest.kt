package app.repaved.launcher.drive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.io.InputStream
import kotlin.random.Random

// A fix with everything measured.
private val FULL =
    CarPosition(
        elapsed = 95214,
        time = 1791969160000,
        latitude = 52.516411,
        longitude = 13.38197,
        heading = 83.1,
        speed = 1.65,
        accuracy = 3.7,
    )

// A fix that knows its place and nothing more, one second later.
private val BARE =
    CarPosition(
        elapsed = 96214,
        time = null,
        latitude = -33.8688,
        longitude = 151.2093,
        heading = null,
        speed = null,
        accuracy = null,
    )

// One second after FULL, and two.
private val SECOND = FULL.copy(elapsed = FULL.elapsed + 1_000)

private val THIRD = FULL.copy(elapsed = FULL.elapsed + 2_000)

// Values that a broken receiver, or broken code, could hand over.
private val ODD_NUMBERS =
    listOf(
        Double.NaN,
        Double.POSITIVE_INFINITY,
        Double.NEGATIVE_INFINITY,
        -0.0,
        0.0,
        -0.1,
        -1e-20,
        1e-20,
        -1e300,
        1e300,
        Double.MIN_VALUE,
        Double.MAX_VALUE,
        90.0,
        -90.0,
        180.0,
        -180.0,
        360.0,
        359.99999999999994,
        -10.0,
    )

private const val FUZZ_SEED = 20270102L

private const val FUZZ_FIXES = 5_000

private const val DAY_OF_FIXES = 24 * 60 * 60

private const val TOO_BIG =
    "The file is larger than 16 MB. That is too big to be a drive."

private fun fileOf(vararg lines: String): String =
    (listOf(DRIVE_HEADER) + lines).joinToString("\n")

private fun positionsIn(text: String): List<CarPosition> {
    val read = readDrive(text)

    assertTrue("Expected a drive, but got $read", read is Drive)

    return (read as Drive).positions
}

private fun problemWith(text: String): String {
    val read = readDrive(text)

    assertTrue("Expected a bad drive, but got $read", read is BadDrive)

    return (read as BadDrive).problem
}

// A number for the fuzz test: mostly one from the range it belongs
// to, now and then an odd one, now and then any number at all.
private fun Random.anyNumber(limit: Double): Double {
    val roll = nextInt(10)

    if (roll == 0) {
        return ODD_NUMBERS[nextInt(ODD_NUMBERS.size)]
    }

    if (roll == 1) {
        return Double.fromBits(nextLong())
    }

    return nextDouble(-limit, limit)
}

private fun Random.anyNumberOrNone(limit: Double): Double? {
    if (nextInt(6) == 0) {
        return null
    }

    return anyNumber(limit)
}

private fun Random.anyPosition(): CarPosition =
    CarPosition(
        elapsed = 0,
        time = if (nextBoolean()) nextLong() else null,
        latitude = anyNumber(90.0),
        longitude = anyNumber(180.0),
        heading = anyNumberOrNone(720.0),
        speed = anyNumberOrNone(60.0),
        accuracy = anyNumberOrNone(30.0),
    )

// A file with no end. Reading all of it would use up all memory.
private class EndlessStream : InputStream() {
    var bytesGiven = 0L

    override fun read(): Int {
        bytesGiven += 1

        return '7'.code
    }
}

// A file that breaks while it is read, as a pulled USB stick would.
private class BrokenStream : InputStream() {
    override fun read(): Int = throw IOException("the stick is gone")
}

class DriveFileTest {
    @Test
    fun `a drive reads back as written`() {
        val drive = listOf(FULL, BARE)

        assertEquals(drive, positionsIn(writeDrive(drive)))
    }

    @Test
    fun `writes one plain line for each position`() {
        val text = writeDrive(listOf(FULL, BARE))

        val expected =
            DRIVE_HEADER + "\n" +
                "95214,1791969160000,52.516411,13.38197,83.1,1.65,3.7\n" +
                "96214,,-33.8688,151.2093,,,\n"

        assertEquals(expected, text)
    }

    @Test
    fun `what is not known stays not known`() {
        val read = positionsIn(fileOf("5,,1.5,2.5,,,")).single()

        assertNull(read.time)
        assertNull(read.heading)
        assertNull(read.speed)
        assertNull(read.accuracy)
    }

    @Test
    fun `north and standing still are not the same as not known`() {
        val read = positionsIn(fileOf("5,0,1.5,2.5,0,0,0")).single()

        assertEquals(0L, read.time)
        assertEquals(0.0, read.heading)
        assertEquals(0.0, read.speed)
        assertEquals(0.0, read.accuracy)
    }

    @Test
    fun `keeps every digit of a number`() {
        // Numbers this small and this long are where a careless
        // writer rounds, or switches to an exponent.
        val exact =
            FULL.copy(
                latitude = 0.00001234,
                longitude = -0.1277583333333333,
                heading = 359.99999999999994,
                speed = 12.300000190734863,
            )

        val text = writeDrive(listOf(exact))

        assertTrue("An exponent got into: $text", !text.contains("E"))
        assertEquals(listOf(exact), positionsIn(text))
    }

    @Test
    fun `an empty drive is still a drive`() {
        assertEquals(DRIVE_HEADER + "\n", writeDrive(emptyList()))
        assertEquals(emptyList<CarPosition>(), positionsIn(DRIVE_HEADER))
    }

    @Test
    fun `skips comments and blank lines`() {
        val text =
            "# Made by hand.\n" +
                "\n" +
                DRIVE_HEADER + "\n" +
                "# The first fix.\n" +
                "5,,1.5,2.5,,,\n" +
                "\n"

        assertEquals(1, positionsIn(text).size)
    }

    @Test
    fun `reads a file that a spreadsheet saved`() {
        // Such a file may start with an unseen mark, end its lines
        // the Windows way and put spaces around values.
        val text = "\uFEFF" + DRIVE_HEADER + "\r\n" + "5, , 1.5, 2.5, 90, ,\r\n"

        val read = positionsIn(text).single()

        assertEquals(1.5, read.latitude, 0.0)
        assertEquals(90.0, read.heading)
        assertNull(read.speed)
    }

    @Test
    fun `brings any heading into one full turn`() {
        val read = positionsIn(fileOf("5,,1,2,-90,,", "6,,1,2,360,,"))

        assertEquals(270.0, read[0].heading)
        assertEquals(0.0, read[1].heading)
    }

    @Test
    fun `two fixes may share one moment`() {
        assertEquals(2, positionsIn(fileOf("5,,1,2,,,", "5,,1,2,,,")).size)
    }

    @Test
    fun `a position that is not a place is left out when writing`() {
        val nowhere = FULL.copy(latitude = Double.NaN)

        assertNull(driveLine(nowhere))
        assertEquals(
            listOf(BARE),
            positionsIn(writeDrive(listOf(nowhere, BARE))),
        )
    }

    @Test
    fun `a measurement that is not a number is written as not known`() {
        val odd = FULL.copy(heading = Double.NaN, speed = Double.NaN)

        val read = positionsIn(writeDrive(listOf(odd))).single()

        assertNull(read.heading)
        assertNull(read.speed)
    }

    @Test
    fun `one bad speed does not cost the whole drive`() {
        // A receiver handed over a speed below zero. The fix is kept,
        // and the speed becomes "not measured."
        val bad = SECOND.copy(speed = -0.1)

        val read = positionsIn(writeDrive(listOf(FULL, bad, THIRD)))

        assertEquals(listOf(FULL, SECOND.copy(speed = null), THIRD), read)
    }

    @Test
    fun `one bad accuracy does not cost the whole drive`() {
        val bad = SECOND.copy(accuracy = -0.5)

        val read = positionsIn(writeDrive(listOf(FULL, bad, THIRD)))

        assertEquals(listOf(FULL, SECOND.copy(accuracy = null), THIRD), read)
    }

    @Test
    fun `a fix that is nowhere on Earth is left out and the rest kept`() {
        val drive =
            listOf(
                FULL,
                SECOND.copy(latitude = 91.0),
                SECOND.copy(longitude = -181.0),
                SECOND.copy(latitude = Double.NaN),
                SECOND.copy(longitude = Double.POSITIVE_INFINITY),
                THIRD,
            )

        assertEquals(listOf(FULL, THIRD), positionsIn(writeDrive(drive)))
    }

    @Test
    fun `a heading outside one turn is written inside it`() {
        val cases =
            mapOf(
                360.0 to 0.0,
                -10.0 to 350.0,
                725.0 to 5.0,
                // A hair below north is north, not a full turn.
                -1e-20 to 0.0,
                -0.0 to 0.0,
            )

        for ((given, written) in cases) {
            val read =
                positionsIn(writeDrive(listOf(FULL.copy(heading = given))))

            assertEquals("$given", written, read.single().heading)
        }
    }

    @Test
    fun `a fix older than the one before is left out when writing`() {
        val drive = listOf(SECOND, FULL, THIRD)

        assertEquals(listOf(SECOND, THIRD), positionsIn(writeDrive(drive)))
    }

    @Test
    fun `a good position is written as it is`() {
        assertEquals(FULL, positionForFile(FULL))
        assertEquals(BARE, positionForFile(BARE))
    }

    @Test
    fun `whatever is written reads back`() {
        // Thousands of fixes, many with values that make no sense,
        // and with times that now and then run backward. The reader
        // must take every line the writer makes, and give back
        // exactly what the writer says it kept.
        val dice = Random(FUZZ_SEED)
        var elapsed = 0L

        val drive =
            List(FUZZ_FIXES) {
                elapsed += dice.nextLong(-500, 2_000)
                dice.anyPosition().copy(elapsed = elapsed)
            }

        val kept = mutableListOf<CarPosition>()

        for (position in drive) {
            val fit = positionForFile(position) ?: continue
            val newest = kept.lastOrNull()?.elapsed ?: fit.elapsed

            if (fit.elapsed >= newest) {
                kept.add(fit)
            }
        }

        val text = writeDrive(drive)

        assertTrue("Too few fixes were kept", kept.size > FUZZ_FIXES / 4)
        assertTrue("Every fix was kept", kept.size < FUZZ_FIXES)
        assertEquals(kept, positionsIn(text))
        assertEquals(text, writeDrive(positionsIn(text)))
    }

    @Test
    fun `an empty file says that the column names are missing`() {
        val problem = "The file has no line that names the columns"

        assertTrue(problemWith("").startsWith(problem))
        assertTrue(problemWith("# Only a comment.\n").startsWith(problem))
    }

    @Test
    fun `a file of another kind says what its first line is`() {
        val problem = problemWith("<gpx version=\"1.1\">\n</gpx>\n")

        assertEquals(
            "Line 1 should name the columns, as \"$DRIVE_HEADER\". " +
                "It says \"<gpx version=\"1.1\">\".",
            problem,
        )
    }

    @Test
    fun `a bad line is named by its number in the file`() {
        val text =
            "# A comment counts as a line.\n" +
                DRIVE_HEADER + "\n" +
                "5,,1.5,2.5,,,\n" +
                "6,,north,2.5,,,\n"

        assertEquals(
            "Line 4: the latitude is not a plain number: north.",
            problemWith(text),
        )
    }

    @Test
    fun `says which value is wrong and why`() {
        val cases =
            mapOf(
                "5,,1.5,2.5,," to
                    "Line 2: it has 6 values and needs 7.",
                "5,,1.5,2.5,,,,7" to
                    "Line 2: it has 8 values and needs 7.",
                ",,1.5,2.5,,," to
                    "Line 2: the elapsed time is missing.",
                "5.5,,1.5,2.5,,," to
                    "Line 2: the elapsed time is not a whole number: 5.5.",
                "5,noon,1.5,2.5,,," to
                    "Line 2: the clock time is not a whole number: noon.",
                "5,,,2.5,,," to
                    "Line 2: the latitude is missing.",
                "5,,1.5,,,," to
                    "Line 2: the longitude is missing.",
                "5,,91,2.5,,," to
                    "Line 2: the latitude is not on Earth: 91.",
                "5,,1.5,-181,,," to
                    "Line 2: the longitude is not on Earth: -181.",
                "5,,NaN,2.5,,," to
                    "Line 2: the latitude is not a plain number: NaN.",
                "5,,1.5,2.5,east,," to
                    "Line 2: the heading is not a plain number: east.",
                "5,,1.5,2.5,,Infinity," to
                    "Line 2: the speed is not a plain number: Infinity.",
                "5,,1.5,2.5,,-1," to
                    "Line 2: the speed is below zero: -1.",
                "5,,1.5,2.5,,,-0.5" to
                    "Line 2: the accuracy is below zero: -0.5.",
                "5,,\"1.5\",2.5,,," to
                    "Line 2: the latitude is not a plain number: \"1.5\".",
            )

        for ((line, problem) in cases) {
            assertEquals(problem, problemWith(fileOf(line)))
        }
    }

    @Test
    fun `takes only plain numbers`() {
        // Kotlin's own readers take every one of these. The format
        // does not, so that a drive means one thing to every tool.
        val plain = "is not a plain number"
        val whole = "is not a whole number"

        val cases =
            mapOf(
                "5,,1e1,2.5,,," to "the latitude $plain: 1e1",
                "5,,1.5,2.5,,1E-3," to "the speed $plain: 1E-3",
                "5,,0x1p3,2.5,,," to "the latitude $plain: 0x1p3",
                "5,,52f,2.5,,," to "the latitude $plain: 52f",
                "5,,1.5,2.5,,,3d" to "the accuracy $plain: 3d",
                "5,,+1.5,2.5,,," to "the latitude $plain: +1.5",
                "5,,.5,2.5,,," to "the latitude $plain: .5",
                "5,,5.,2.5,,," to "the latitude $plain: 5.",
                "5,,1.5,2.5,1 0,," to "the heading $plain: 1 0",
                "5,,\u0661.\u0665,2.5,,," to
                    "the latitude $plain: \u0661.\u0665",
                "+5,,1.5,2.5,,," to "the elapsed time $whole: +5",
                "\u0665,,1.5,2.5,,," to "the elapsed time $whole: \u0665",
                "5,1e3,1.5,2.5,,," to "the clock time $whole: 1e3",
            )

        for ((line, problem) in cases) {
            assertEquals("Line 2: $problem.", problemWith(fileOf(line)))
        }
    }

    @Test
    fun `a number too large to hold says so`() {
        val digits = "9".repeat(400)

        assertEquals(
            "Line 2: the elapsed time is too large: " +
                "9".repeat(40) + "....",
            problemWith(fileOf("$digits,,1.5,2.5,,,")),
        )

        assertEquals(
            "Line 2: the speed is too large: " + "9".repeat(40) + "....",
            problemWith(fileOf("5,,1.5,2.5,,$digits,")),
        )
    }

    @Test
    fun `an elapsed time below zero is not a time since the start`() {
        assertEquals(
            "Line 2: the elapsed time is below zero: -5.",
            problemWith(fileOf("-5,,1.5,2.5,,,")),
        )
    }

    @Test
    fun `a fix from before the unit started is left out when writing`() {
        val early = FULL.copy(elapsed = -1)

        assertNull(positionForFile(early))
        assertEquals(
            listOf(SECOND),
            positionsIn(writeDrive(listOf(early, SECOND))),
        )
    }

    @Test
    fun `a clock time from before 1970 is still a clock time`() {
        val read = positionsIn(fileOf("5,-1000,1.5,2.5,,,")).single()

        assertEquals(-1000L, read.time)
    }

    @Test
    fun `a heading a hair below north reads as north`() {
        val hair = "-0." + "0".repeat(19) + "1"

        val read = positionsIn(fileOf("5,,1.5,2.5,$hair,,")).single()

        assertEquals(0.0, read.heading)
    }

    @Test
    fun `a message quotes only a little of a bad file`() {
        // A file of another kind can hold anything, at any length.
        // None of it may flood a log or put a bell in it.
        val junk = "\u0007\u0000\uFFFD".repeat(2_000)

        val asHeader = problemWith(junk)
        val asValue = problemWith(fileOf("5,,$junk,2.5,,,"))

        for (problem in listOf(asHeader, asValue)) {
            assertTrue(problem, problem.length < 250)
            assertTrue(problem, problem.none { it.isISOControl() })
            assertTrue(problem, problem.contains("???..."))
        }
    }

    @Test
    fun `a drive whose elapsed time runs backward is not a drive`() {
        val problem = problemWith(fileOf("9000,,1,2,,,", "8000,,1,2,,,"))

        assertEquals(
            "Line 3: the elapsed time runs backward, from 9000 to 8000.",
            problem,
        )
    }

    @Test
    fun `a file that breaks while it is read gives a plain message`() {
        val read = readDrive(BrokenStream())

        assertEquals(
            BadDrive("The file could not be read: the stick is gone."),
            read,
        )
    }

    @Test
    fun `a file too big to be a drive says so and is not read to its end`() {
        val endless = EndlessStream()

        val read = readDrive(endless)

        assertEquals(BadDrive(TOO_BIG), read)

        // It stopped soon after the limit, and did not read on.
        assertTrue(endless.bytesGiven < DRIVE_FILE_LIMIT + 100_000)
    }

    @Test
    fun `a text too big to be a drive says so`() {
        val text = "#".repeat(DRIVE_FILE_LIMIT.toInt() + 1)

        assertEquals(BadDrive(TOO_BIG), readDrive(text))
    }

    @Test
    fun `a whole day of driving reads back`() {
        // One fix a second for 24 hours is far below the limit.
        val day =
            List(DAY_OF_FIXES) { second ->
                FULL.copy(elapsed = second * 1_000L, heading = second % 360.0)
            }

        val text = writeDrive(day)

        assertTrue(text.length < DRIVE_FILE_LIMIT / 2)
        assertEquals(Drive(day), readDrive(text.byteInputStream()))
    }

    @Test
    fun `only the very first line may start with the unseen mark`() {
        val problem = problemWith(fileOf("\uFEFF5,,1.5,2.5,,,"))

        assertEquals(
            "Line 2: the elapsed time is not a whole number: \uFEFF5.",
            problem,
        )
    }

    @Test
    fun `reads from an open file`() {
        val stream = writeDrive(listOf(FULL, BARE)).byteInputStream()

        assertEquals(Drive(listOf(FULL, BARE)), readDrive(stream))
    }

    @Test
    fun `text that is not text at all fails with a plain message`() {
        val junk = ByteArray(64) { index -> (index * 37).toByte() }

        val read = readDrive(junk.inputStream())

        assertTrue("Expected a bad drive, but got $read", read is BadDrive)

        val problem = (read as BadDrive).problem

        assertTrue(problem, problem.length < 250)
        assertTrue(problem, problem.none { it.isISOControl() })
    }
}
