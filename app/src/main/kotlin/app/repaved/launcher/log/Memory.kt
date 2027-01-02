package app.repaved.launcher.log

import android.app.ActivityManager
import android.content.Context
import android.system.Os
import android.system.OsConstants
import java.io.File

// Linux keeps this small file for each program. Its second number is
// how many pages of memory the program holds right now.
private const val OWN_MEMORY_FILE = "/proc/self/statm"

private const val HELD_PAGES_FIELD = 1

/**
 * Reads how much memory a program holds from the text of its `statm`
 * file. It returns null when the text is not what Linux writes.
 */
fun heldBytes(
    statm: String,
    pageBytes: Long,
): Long? {
    val pages =
        statm
            .trim()
            .split(' ')
            .getOrNull(HELD_PAGES_FIELD)
            ?.toLongOrNull()
            ?: return null

    return pages * pageBytes
}

/**
 * How much memory the app holds, and how much the unit has left.
 *
 * Android's own count of an app's memory walks through every piece of
 * it and can take a tenth of a second on a slow unit, which would
 * show up as a stutter in the very numbers this log collects. So the
 * app reads one line that Linux already keeps. That count includes
 * memory shared with other apps, so it reads higher than Android's.
 * The full count is taken only when a report is saved.
 */
class MemoryReader(
    context: Context,
) {
    private val manager =
        context.getSystemService(ActivityManager::class.java)

    private val pageBytes = Os.sysconf(OsConstants._SC_PAGESIZE)

    /** What the app holds now, in bytes, or null if it cannot tell. */
    fun held(): Long? {
        val statm = runCatching { File(OWN_MEMORY_FILE).readText() }

        return heldBytes(statm.getOrNull().orEmpty(), pageBytes)
    }

    /** What the whole unit has left, in bytes. */
    fun unitFree(): Long {
        val info = ActivityManager.MemoryInfo()

        manager.getMemoryInfo(info)

        return info.availMem
    }
}
