package app.repaved.launcher.log

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** The kind of file a report is: plain text. */
const val REPORT_FILE_TYPE = "text/plain"

/** Where a report went: a place the driver picked, or Download. */
const val PLACE_PICKED = "picked"

const val PLACE_DOWNLOADS = "downloads"

private const val FILE_START = "repaved-report-"

private const val FILE_END = ".txt"

private const val FILE_TIME = "yyyyMMdd-HHmmss"

private const val REPORT_NOT_SAVED = "A report could not be saved"

/**
 * The name for a report made now, such as
 * `repaved-report-20270101-163512.txt`. The time is in it so that two
 * reports never share a name.
 */
fun reportFileName(
    now: Long,
    zone: ZoneId,
): String {
    val time =
        DateTimeFormatter
            .ofPattern(FILE_TIME)
            .withZone(zone)
            .format(Instant.ofEpochMilli(now))

    return "$FILE_START$time$FILE_END"
}

// The name the file has where it was saved. Someone may have changed
// it on the way.
private fun nameOf(
    context: Context,
    file: Uri,
): String? {
    val columns = arrayOf(OpenableColumns.DISPLAY_NAME)

    return context.contentResolver
        .query(file, columns, null, null, null)
        ?.use { found ->
            if (!found.moveToFirst()) {
                return null
            }

            found.getString(0)
        }
}

// Runs on the log's thread.
private fun write(
    context: Context,
    file: Uri,
    place: String,
    text: String,
) {
    val written =
        runCatching {
            val out =
                context.contentResolver.openOutputStream(file)
                    ?: error("Android gave no file to write to.")

            out.use { it.write(text.toByteArray()) }
        }

    val failure = written.exceptionOrNull()

    if (failure != null) {
        AppLog.error(REPORT_NOT_SAVED, failure.toString())
        return
    }

    AppLog.write(
        LogKind.REPORT_SAVED,
        mapOf(
            Fact.FILE to nameOf(context, file).orEmpty(),
            Fact.PLACE to place,
        ),
    )
}

/**
 * Writes a report into the file that the driver just picked in
 * Android's own "save" screen. That screen can reach a USB stick, so
 * the file leaves the unit without a computer. The app needs no
 * permission for it, because the driver chose the file.
 */
fun saveReportTo(
    context: Context,
    file: Uri,
) {
    val app = context.applicationContext

    AppLog.withReport { text -> write(app, file, PLACE_PICKED, text) }
}

/**
 * Writes a report into the unit's Download folder. This is for a unit
 * that has no "save" screen. Android lets an app add its own file
 * there without a permission. Any file manager can then copy it.
 */
fun saveReportInDownloads(
    context: Context,
    name: String,
) {
    val app = context.applicationContext

    AppLog.withReport { text ->
        val details =
            ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, REPORT_FILE_TYPE)
                put(
                    MediaStore.Downloads.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS,
                )
            }

        val file =
            runCatching {
                app.contentResolver.insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    details,
                )
            }.getOrNull()

        if (file == null) {
            AppLog.error(REPORT_NOT_SAVED, "Download would not take it.")
            return@withReport
        }

        write(app, file, PLACE_DOWNLOADS, text)
    }
}
