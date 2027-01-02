package app.repaved.launcher.drive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.io.InputStream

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
            "Line 4: the latitude is not a number: north.",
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
                    "Line 2: the latitude is not a number: NaN.",
                "5,,1.5,2.5,east,," to
                    "Line 2: the heading is not a number: east.",
                "5,,1.5,2.5,,Infinity," to
                    "Line 2: the speed is not a number: Infinity.",
                "5,,1.5,2.5,,-1," to
                    "Line 2: the speed is below zero: -1.",
                "5,,1.5,2.5,,,-0.5" to
                    "Line 2: the accuracy is below zero: -0.5.",
                "5,,\"1.5\",2.5,,," to
                    "Line 2: the latitude is not a number: \"1.5\".",
            )

        for ((line, problem) in cases) {
            assertEquals(problem, problemWith(fileOf(line)))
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
    fun `reads from an open file`() {
        val stream = writeDrive(listOf(FULL, BARE)).byteInputStream()

        assertEquals(Drive(listOf(FULL, BARE)), readDrive(stream))
    }

    @Test
    fun `text that is not text at all fails with a plain message`() {
        val junk = ByteArray(64) { index -> (index * 37).toByte() }

        val read = readDrive(junk.inputStream())

        assertTrue("Expected a bad drive, but got $read", read is BadDrive)
    }
}
