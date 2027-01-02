package app.repaved.launcher.log

import java.io.File

private const val ON_SCREEN = "on-screen"

private const val OFF_SCREEN = "off-screen"

private const val BREAK = '\t'

/**
 * A note the app leaves for its next start: whether it was on screen,
 * and when it last said so.
 *
 * Android 10 does not say why an app ended. A crash in our own code
 * leaves a crash record. A crash inside the map engine, or Android
 * ending the app, leaves nothing. So does the unit losing power, which
 * a car does every night. If the note still says "on screen" at the
 * next start and there is no crash record, the run ended without a
 * reason, and the log says so.
 */
class RunMark(
    private val file: File,
) {
    /** Writes the note. Call it off the thread that draws. */
    fun write(
        onScreen: Boolean,
        now: Long,
    ) {
        val word = if (onScreen) ON_SCREEN else OFF_SCREEN

        file.parentFile?.mkdirs()
        file.writeText("$word$BREAK$now")
    }

    /**
     * When the run before was last known to be on screen. It is null
     * when that run left the screen in the usual way, or when there
     * was no run before.
     */
    fun lastSeenOnScreen(): Long? {
        if (!file.exists()) {
            return null
        }

        val parts = file.readText().split(BREAK)

        if (parts.firstOrNull() != ON_SCREEN) {
            return null
        }

        return parts.getOrNull(1)?.toLongOrNull()
    }
}
