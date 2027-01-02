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

private const val COMMENT_MARK = "#"

private const val SEPARATOR = ","

// A spreadsheet may put this unseen mark at the very start of a file.
private const val BYTE_ORDER_MARK = "\uFEFF"

private const val COLUMNS = 7

private const val LATITUDE_LIMIT = 90.0

private const val LONGITUDE_LIMIT = 180.0

private const val FULL_TURN = 360.0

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

private fun wholeNumber(
    text: String,
    name: String,
): Long? {
    if (text.isEmpty()) {
        return null
    }

    return text.toLongOrNull()
        ?: throw BadLine("the $name is not a whole number: $text")
}

private fun number(
    text: String,
    name: String,
): Double? {
    if (text.isEmpty()) {
        return null
    }

    val value = text.toDoubleOrNull()

    if (value == null) {
        throw BadLine("the $name is not a number: $text")
    }

    if (!value.isFinite()) {
        throw BadLine("the $name is not a number: $text")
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
        throw BadLine("the $name is not on Earth: $text")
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
        throw BadLine("the $name is below zero: $text")
    }

    return value
}

private fun positionFrom(line: String): CarPosition {
    val values = line.split(SEPARATOR).map { it.trim() }

    if (values.size != COLUMNS) {
        throw BadLine("it has ${values.size} values and needs $COLUMNS")
    }

    val elapsed =
        wholeNumber(values[0], "elapsed time")
            ?: throw BadLine("the elapsed time is missing")

    return CarPosition(
        elapsed = elapsed,
        time = wholeNumber(values[1], "clock time"),
        latitude = place(values[2], "latitude", LATITUDE_LIMIT),
        longitude = place(values[3], "longitude", LONGITUDE_LIMIT),
        // Any heading is brought into one full turn, as a typed one is.
        heading = number(values[4], "heading")?.mod(FULL_TURN),
        speed = amount(values[5], "speed"),
        accuracy = amount(values[6], "accuracy"),
    )
}

// A line that counts, with its place in the file for the messages.
private data class NumberedLine(
    val number: Int,
    val text: String,
)

// Blank lines and comments do not count.
private fun linesThatCount(text: String): List<NumberedLine> =
    text
        .removePrefix(BYTE_ORDER_MARK)
        .lineSequence()
        .mapIndexed { index, line -> NumberedLine(index + 1, line.trim()) }
        .filter { it.text.isNotEmpty() }
        .filter { !it.text.startsWith(COMMENT_MARK) }
        .toList()

/**
 * Reads a drive from the text of a drive file. It never throws. A file
 * that breaks a rule gives a BadDrive that names the line and says
 * what is wrong with it.
 */
fun readDrive(text: String): DriveRead {
    val lines = linesThatCount(text)

    val header =
        lines.firstOrNull()
            ?: return BadDrive(
                "The file has no line that names the columns, as " +
                    "\"$DRIVE_HEADER\".",
            )

    if (header.text != DRIVE_HEADER) {
        return BadDrive(
            "Line ${header.number} should name the columns, as " +
                "\"$DRIVE_HEADER\". It says \"${header.text}\".",
        )
    }

    val positions = mutableListOf<CarPosition>()

    for (line in lines.drop(1)) {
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
 * Reads a drive from an open file, and closes it. It never throws. A
 * file that cannot be read to its end gives a BadDrive too.
 */
fun readDrive(stream: InputStream): DriveRead {
    val text =
        try {
            stream.use { it.readBytes().toString(Charsets.UTF_8) }
        } catch (failure: IOException) {
            return BadDrive("The file could not be read: ${failure.message}.")
        }

    return readDrive(text)
}

// Writes a number in full, with no exponent, so that it reads back as
// the very same number and a person can still read it. A value that
// is not known, or is not a number at all, is left empty.
private fun plain(value: Double?): String {
    if (value == null) {
        return ""
    }

    if (!value.isFinite()) {
        return ""
    }

    return BigDecimal.valueOf(value).toPlainString()
}

/**
 * One position as one line of a drive file, with no line ending. It
 * is null for a position whose place is not a number, because such a
 * line could never be read back.
 */
fun driveLine(position: CarPosition): String? {
    if (!position.latitude.isFinite()) {
        return null
    }

    if (!position.longitude.isFinite()) {
        return null
    }

    return listOf(
        position.elapsed.toString(),
        position.time?.toString().orEmpty(),
        plain(position.latitude),
        plain(position.longitude),
        plain(position.heading),
        plain(position.speed),
        plain(position.accuracy),
    ).joinToString(SEPARATOR)
}

/** A whole drive as the text of a drive file. */
fun writeDrive(positions: List<CarPosition>): String {
    val lines = listOf(DRIVE_HEADER) + positions.mapNotNull(::driveLine)

    return lines.joinToString(separator = "\n", postfix = "\n")
}
