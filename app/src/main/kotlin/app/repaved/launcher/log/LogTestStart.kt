package app.repaved.launcher.log

import android.content.Intent
import android.os.Handler
import android.os.Looper
import app.repaved.launcher.BuildConfig

// A test build can be started on Diagnostics, or told to crash, from
// a computer:
//
//     adb -s emulator-5556 shell am start \
//       -n app.repaved.launcher.debug/app.repaved.launcher.MainActivity \
//       --es show "diagnostics"
//
//     ... --es crash "now"
//
// The release build ignores these.
private const val EXTRA_SHOW = "show"

private const val SHOW_DIAGNOSTICS = "diagnostics"

private const val EXTRA_CRASH = "crash"

private const val CRASH_NOW = "now"

// Long enough for the map to draw first, so the crash record has a
// real run before it.
private const val CRASH_AFTER_MILLIS = 3_000L

/** What a test build was asked to do with the log when it started. */
data class LogTestStart(
    val showDiagnostics: Boolean,
    val crash: Boolean,
)

/**
 * Reads the log's test settings from the intent that started the app.
 * The release build gets the plain answer whatever the intent holds.
 */
fun logTestStart(intent: Intent?): LogTestStart {
    if (!BuildConfig.TEST_BUILD || intent == null) {
        return LogTestStart(showDiagnostics = false, crash = false)
    }

    val crash = intent.getStringExtra(EXTRA_CRASH) == CRASH_NOW

    // The setting is used up, so that the app does not crash again if
    // Android brings this screen back with the same intent.
    intent.removeExtra(EXTRA_CRASH)

    return LogTestStart(
        showDiagnostics =
            intent.getStringExtra(EXTRA_SHOW) == SHOW_DIAGNOSTICS,
        crash = crash,
    )
}

/**
 * Crashes the app in a few seconds, on the thread that draws. It is
 * how a test build proves that a crash is written down and shown at
 * the next start.
 */
fun crashOnPurpose() {
    Handler(Looper.getMainLooper()).postDelayed(
        { error("A test build was asked to crash.") },
        CRASH_AFTER_MILLIS,
    )
}
