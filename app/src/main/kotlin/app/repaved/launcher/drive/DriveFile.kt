package app.repaved.launcher.drive

import java.io.IOException
import java.io.InputStream
import java.math.BigDecimal

// A drive is kept as plain text, with one position on each line:
//
//     elapsed,time,latitude,longitude,heading,speed,accuracy
//     95214,1791969160000,52.516411,13.38197,,0.0,3.7
//
// A value that was not measured is left empty. The rules are in
// app/AGENTS.md, under "The drive file". Change both together.

/** The line that names the columns. Every drive file holds it. */
const val DRIVE_HEADER =
    "elapsed,time,latitude,longitude,heading,speed,accuracy"

/**
 * The most a drive file may hold, in bytes. At one fix a second that
 * is about two days of driving without a stop. A file past it is not
 * read, and the recorder ends a recording before it gets there.
 */
const val DRIVE_FILE_LIMIT = 16L * 1024 * 1024

private const val TOO_BIG =
    "The file is larger than 16 MB. That is too big to be a drive."

private const val COMMENT_MARK = "#"

private const val SEPARATOR = ","

// A spreadsheet may put this unseen mark at the very start of a file.
private const val BYTE_ORDER_MARK = "\uFEFF"

private const val COLUMNS = 7

private const val LATITUDE_LIMIT = 90.0

private const val LONGITUDE_LIMIT = 180.0

private const val FULL_TURN = 360.0

// A number in a drive file is plain: digits, with a minus sign in
// front if it needs one, and for a decimal a period and more digits.
// No plus sign, no exponent, no letters, and only the digits 0 to 9.
// Kotlin's own readers take far more than that, so these go first.
private val WHOLE_NUMBER = Regex("-?[0-9]+")

private val DECIMAL_NUMBER = Regex("-?[0-9]+(\\.[0-9]+)?")

// How much of a file's own text a message may quote. A file that is
// not a drive at all can hold anything, at any length.
private const val QUOTE_LIMIT = 40

private const val CUT_MARK = "..."

private const val UNREADABLE_MARK = '?'

// What Kotlin puts where bytes were not text.
private const val NOT_TEXT = '\uFFFD'

/** What reading a drive file gave: the drive, or why there is none. */
sealed interface DriveRead

/** A drive that was read, oldest position first. It may be empty. */
data class Drive(
    val positions: List<CarPosition>,
) : DriveRead

/** A file that is not a drive. `problem` says why, in plain words. */
data class BadDrive(
    val problem: String,
) : DriveRead

// One thing wrong with one line. It never leaves this file: the
// reader catches it and hands back a BadDrive instead.
private class BadLine(
    val problem: String,
) : Exception(problem)

// A piece of the file, made safe to put in a message: short, and
// with nothing in it that a log cannot show.
private fun quoted(text: String): String {
    val short =
        text.take(QUOTE_LIMIT).map { letter ->
            if (letter.isISOControl() || letter == NOT_TEXT) {
                UNREADABLE_MARK
            } else {
                letter
            }
        }

    if (text.length > QUOTE_LIMIT) {
        return short.joinToString("") + CUT_MARK
    }

    return short.joinToString("")
}

private fun wholeNumber(
    text: String,
    name: String,
): Long? {
    if (text.isEmpty()) {
        return null
    }

    if (!WHOLE_NUMBER.matches(text)) {
        throw BadLine("the $name is not a whole number: ${quoted(text)}")
    }

    return text.toLongOrNull()
        ?: throw BadLine("the $name is too large: ${quoted(text)}")
}

private fun number(
    text: String,
    name: String,
): Double? {
    if (text.isEmpty()) {
        return null
    }

    if (!DECIMAL_NUMBER.matches(text)) {
        throw BadLine("the $name is not a plain number: ${quoted(text)}")
    }

    val value = text.toDouble()

    if (!value.isFinite()) {
        throw BadLine("the $name is too large: ${quoted(text)}")
    }

    return value
}

// The time since the unit started. It must be there, and it cannot
// be below zero.
private fun elapsedTime(text: String): Long {
    val name = "elapsed time"
    val value = wholeNumber(text, name) ?: throw BadLine("the $name is missing")

    if (value < 0) {
        throw BadLine("the $name is below zero: ${quoted(text)}")
    }

    return value
}

// A place must be there, and it must be on Earth.
private fun place(
    text: String,
    name: String,
    limit: Double,
): Double {
    val value = number(text, name) ?: throw BadLine("the $name is missing")

    if (value !in -limit..limit) {
        throw BadLine("the $name is not on Earth: ${quoted(text)}")
    }

    return value
}

// A speed or an accuracy may be unknown, but never below zero.
private fun amount(
    text: String,
    name: String,
): Double? {
    val value = number(text, name) ?: return null

    if (value < 0) {
        throw BadLine("the $name is below zero: ${quoted(text)}")
    }

    return value
}

// Brings a heading into one full turn, from 0 up to 360. The reader
// and the writer both use it, so a heading reads back as written.
private fun oneTurn(heading: Double): Double {
    val turned = heading.mod(FULL_TURN)

    // A heading a hair below north comes out of the math as a full
    // turn, and north itself can come out as a zero with a minus
    // sign. Both are north.
    if (turned >= FULL_TURN) {
        return 0.0
    }

    if (turned == 0.0) {
        return 0.0
    }

    return turned
}

private fun positionFrom(line: String): CarPosition {
    val values = line.split(SEPARATOR).map { it.trim() }

    if (values.size != COLUMNS) {
        throw BadLine("it has ${values.size} values and needs $COLUMNS")
    }

    return CarPosition(
        elapsed = elapsedTime(values[0]),
        time = wholeNumber(values[1], "clock time"),
        latitude = place(values[2], "latitude", LATITUDE_LIMIT),
        longitude = place(values[3], "longitude", LONGITUDE_LIMIT),
        // Any heading is brought into one full turn, as a typed one is.
        heading = number(values[4], "heading")?.let(::oneTurn),
        speed = amount(values[5], "speed"),
        accuracy = amount(values[6], "accuracy"),
    )
}

// A line that counts, with its place in the file for the messages.
private data class NumberedLine(
    val number: Int,
    val text: String,
)

// The text of one line, ready to be read. Only the very first line
// of a file can start with the unseen mark.
private fun numbered(
    index: Int,
    line: String,
): NumberedLine {
    if (index == 0) {
        return NumberedLine(1, line.removePrefix(BYTE_ORDER_MARK).trim())
    }

    return NumberedLine(index + 1, line.trim())
}

// Blank lines and comments do not count. The lines are looked at one
// at a time, so a long file is never held in memory as a whole.
private fun linesThatCount(lines: Sequence<String>): Iterator<NumberedLine> =
    lines
        .mapIndexed(::numbered)
        .filter { it.text.isNotEmpty() }
        .filter { !it.text.startsWith(COMMENT_MARK) }
        .iterator()

private fun driveFrom(lines: Sequence<String>): DriveRead {
    val counted = linesThatCount(lines)

    if (!counted.hasNext()) {
        return BadDrive(
            "The file has no line that names the columns, as " +
                "\"$DRIVE_HEADER\".",
        )
    }

    val header = counted.next()

    if (header.text != DRIVE_HEADER) {
        return BadDrive(
            "Line ${header.number} should name the columns, as " +
                "\"$DRIVE_HEADER\". It says \"${quoted(header.text)}\".",
        )
    }

    val positions = mutableListOf<CarPosition>()

    for (line in counted) {
        val position =
            try {
                positionFrom(line.text)
            } catch (bad: BadLine) {
                return BadDrive("Line ${line.number}: ${bad.problem}.")
            }

        val before = positions.lastOrNull()?.elapsed ?: position.elapsed

        if (position.elapsed < before) {
            return BadDrive(
                "Line ${line.number}: the elapsed time runs backward, " +
                    "from $before to ${position.elapsed}.",
            )
        }

        positions.add(position)
    }

    return Drive(positions)
}

/**
 * Reads a drive from the text of a drive file. It never throws. A file
 * that breaks a rule gives a BadDrive that names the line and says
 * what is wrong with it. So does a text past `DRIVE_FILE_LIMIT`.
 */
fun readDrive(text: String): DriveRead {
    if (text.length > DRIVE_FILE_LIMIT) {
        return BadDrive(TOO_BIG)
    }

    return driveFrom(text.lineSequence())
}

// Says that a file went past the limit while it was being read.
private class TooBig : IOException()

// Hands on what a file holds, up to the limit, and not one byte more.
// Without it, a file of any size would be read into memory, and a big
// enough one would end the app.
private class UpToLimit(
    private val stream: InputStream,
) : InputStream() {
    private var left = DRIVE_FILE_LIMIT

    private fun count(bytes: Int) {
        left -= bytes

        if (left < 0) {
            throw TooBig()
        }
    }

    override fun read(): Int {
        val byte = stream.read()

        if (byte >= 0) {
            count(1)
        }

        return byte
    }

    override fun read(
        buffer: ByteArray,
        offset: Int,
        length: Int,
    ): Int {
        val bytes = stream.read(buffer, offset, length)

        if (bytes > 0) {
            count(bytes)
        }

        return bytes
    }

    override fun close() {
        stream.close()
    }
}

/**
 * Reads a drive from an open file, and closes it. It never throws. A
 * file that cannot be read to its end gives a BadDrive, and so does
 * one past `DRIVE_FILE_LIMIT`. Reading a long drive takes a while, so
 * keep it off the main thread.
 */
fun readDrive(stream: InputStream): DriveRead =
    try {
        UpToLimit(stream).bufferedReader().use { reader ->
            driveFrom(reader.lineSequence())
        }
    } catch (big: TooBig) {
        BadDrive(TOO_BIG)
    } catch (failure: IOException) {
        val reason = quoted(failure.message ?: "no reason was given")

        BadDrive("The file could not be read: $reason.")
    }

// Whether a latitude or a longitude is a real one.
private fun onEarth(
    degrees: Double,
    limit: Double,
): Boolean = degrees in -limit..limit

// A heading as a file can hold it. One that is not a number is not
// known.
private fun headingForFile(heading: Double?): Double? {
    if (heading == null) {
        return null
    }

    if (!heading.isFinite()) {
        return null
    }

    return oneTurn(heading)
}

// A speed or an accuracy as a file can hold it. One that is not a
// number, or is below zero, was not measured, whatever the receiver
// claims. Adding 0.0 turns a zero with a minus sign into a plain one.
private fun amountForFile(amount: Double?): Double? {
    if (amount == null) {
        return null
    }

    if (!amount.isFinite()) {
        return null
    }

    if (amount < 0) {
        return null
    }

    return amount + 0.0
}

/**
 * A position as a drive file holds it, which is exactly what reading
 * its line gives back.
 *
 * A receiver can hand over a value that makes no sense, such as a
 * speed below zero. One bad value must not cost the driver the whole
 * recording, so the fix is kept and that value becomes "not
 * measured." A heading is brought into one full turn.
 *
 * It is null for a position that is nowhere on Earth, and for one
 * from before the unit started. There is nothing left to keep of
 * such a fix.
 */
fun positionForFile(position: CarPosition): CarPosition? {
    if (position.elapsed < 0) {
        return null
    }

    if (!onEarth(position.latitude, LATITUDE_LIMIT)) {
        return null
    }

    if (!onEarth(position.longitude, LONGITUDE_LIMIT)) {
        return null
    }

    return position.copy(
        latitude = position.latitude + 0.0,
        longitude = position.longitude + 0.0,
        heading = headingForFile(position.heading),
        speed = amountForFile(position.speed),
        accuracy = amountForFile(position.accuracy),
    )
}

// Writes a number in full, with no exponent, so that it reads back as
// the very same number and a person can still read it. A value that
// is not known is left empty.
private fun plain(value: Double?): String {
    if (value == null) {
        return ""
    }

    return BigDecimal.valueOf(value).toPlainString()
}

/**
 * One position as one line of a drive file, with no line ending. The
 * line holds what `positionForFile` gives, so the reader always takes
 * it. It is null for a position that is nowhere on Earth.
 */
fun driveLine(position: CarPosition): String? {
    val fit = positionForFile(position) ?: return null

    return listOf(
        fit.elapsed.toString(),
        fit.time?.toString().orEmpty(),
        plain(fit.latitude),
        plain(fit.longitude),
        plain(fit.heading),
        plain(fit.speed),
        plain(fit.accuracy),
    ).joinToString(SEPARATOR)
}

/**
 * Makes the lines of one drive file, as positions arrive. It leaves
 * out what the reader would refuse: a position that is nowhere on
 * Earth, and one that is older than the position before it. Use a
 * new one for each file.
 */
class DriveLines {
    private var newest = Long.MIN_VALUE

    /** The line for this position, or null when it is left out. */
    fun next(position: CarPosition): String? {
        if (position.elapsed < newest) {
            return null
        }

        val line = driveLine(position) ?: return null

        newest = position.elapsed

        return line
    }
}

/**
 * A whole drive as the text of a drive file. Whatever it is given,
 * `readDrive` reads the text back.
 */
fun writeDrive(positions: List<CarPosition>): String {
    val lines = DriveLines()
    val written = listOf(DRIVE_HEADER) + positions.mapNotNull(lines::next)

    return written.joinToString(separator = "\n", postfix = "\n")
}
