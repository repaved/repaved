package app.repaved.launcher

import android.app.Application
import app.repaved.launcher.log.AppLog

/**
 * Android makes this before any screen. It starts the app's own log,
 * and the log's first act is to catch crashes, so that a crash at any
 * point after this is written down before the app dies.
 */
class RepavedApp : Application() {
    override fun onCreate() {
        super.onCreate()

        AppLog.start(this)
    }
}
