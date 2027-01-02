package app.repaved.launcher.drive

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

// How often to ask the receiver for a fix, in milliseconds. Car
// receivers give one a second.
private const val FIX_EVERY = 1000L

// Ask for every fix, however little the car moved. The filter needs
// the ones from a standing car too.
private const val FIX_EVERY_METERS = 0f

// With no fix for this long, in milliseconds, the position is old.
// In a tunnel the car is no longer where the map shows it.
private const val OLD_AFTER = 5000L

private const val NANOSECONDS_IN_A_MILLISECOND = 1_000_000L

// One GPS source for the whole app. Android may build the screen a
// second time, and a second listener would be left running.
private var shared: GpsSource? = null

/**
 * A fix as Android gives it, in our own record. What the receiver did
 * not measure stays null.
 */
private fun carPositionFrom(location: Location): CarPosition =
    CarPosition(
        elapsed =
            location.elapsedRealtimeNanos / NANOSECONDS_IN_A_MILLISECOND,
        time = location.time,
        latitude = location.latitude,
        longitude = location.longitude,
        heading =
            if (location.hasBearing()) {
                location.bearing.toDouble()
            } else {
                null
            },
        speed =
            if (location.hasSpeed()) {
                location.speed.toDouble()
            } else {
                null
            },
        accuracy =
            if (location.hasAccuracy()) {
                location.accuracy.toDouble()
            } else {
                null
            },
    )

/**
 * The car's position from the unit's own GPS receiver. It asks
 * Android's location manager directly and uses no Google service.
 *
 * It listens while the app is on the screen, and only once the driver
 * has allowed location. Until the first fix, `positions` holds the
 * place where Android last saw the car, marked old, or null when
 * Android has none. Nothing it reads is sent anywhere.
 *
 * `positions` is steadied for the map. `fixes` holds the same fixes
 * as the receiver gave them, for a recording. Both get one value for
 * each fix, on the main thread.
 *
 * On a unit with no GPS receiver, it never listens and never has a
 * position. The map then shows no car, because nobody knows where
 * the car is. `hasReceiver` says which kind of unit this is.
 */
class GpsSource internal constructor(
    private val app: Application,
    private val manager: LocationManager?,
) : CarPositionSource,
    CarPositionAge {
    /** False on a unit that has no GPS receiver at all. */
    val hasReceiver: Boolean =
        manager
            ?.allProviders
            ?.contains(LocationManager.GPS_PROVIDER) == true

    private val steady = MutableStateFlow<CarPosition?>(null)
    private val raw = MutableStateFlow<CarPosition?>(null)
    private val gray = MutableStateFlow(true)

    override val positions: StateFlow<CarPosition?> = steady

    val fixes: StateFlow<CarPosition?> = raw

    override val old: StateFlow<Boolean> = gray

    private val car = SteadyCar()
    private val handler = Handler(Looper.getMainLooper())
    private val goOld = Runnable { gray.value = true }

    private var listening = false

    private fun take(location: Location) {
        val fix = carPositionFrom(location)

        raw.value = fix
        steady.value = car.take(fix)
        gray.value = false

        handler.removeCallbacks(goOld)
        handler.postDelayed(goOld, OLD_AFTER)
    }

    // Android 10 calls all four of these, so each one is written out.
    // Newer versions fill in the last three by themselves.
    private val listener =
        object : LocationListener {
            override fun onLocationChanged(location: Location) {
                take(location)
            }

            override fun onProviderEnabled(provider: String) {
                return
            }

            override fun onProviderDisabled(provider: String) {
                return
            }

            @Deprecated("Android 10 still calls it.")
            override fun onStatusChanged(
                provider: String?,
                status: Int,
                extras: Bundle?,
            ) {
                return
            }
        }

    private fun allowed(): Boolean {
        val answer =
            app.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)

        return answer == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Shows where Android last saw the car, so the map opens in the
     * right town before the first fix. It stays marked old.
     */
    @SuppressLint("MissingPermission")
    private fun showLastKnown(receiver: LocationManager) {
        if (steady.value != null) {
            return
        }

        val last =
            receiver.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: return

        steady.value = carPositionFrom(last).copy(heading = null)
    }

    /**
     * Starts listening, if the driver has allowed it. It is safe to
     * call again and again. The app calls it each time its screen
     * comes back, which is also right after the driver answers the
     * location question.
     */
    @SuppressLint("MissingPermission")
    internal fun start() {
        if (listening) {
            return
        }

        if (!hasReceiver) {
            return
        }

        if (!allowed()) {
            return
        }

        val receiver = manager ?: return

        showLastKnown(receiver)

        receiver.requestLocationUpdates(
            LocationManager.GPS_PROVIDER,
            FIX_EVERY,
            FIX_EVERY_METERS,
            listener,
            Looper.getMainLooper(),
        )

        listening = true
    }

    /** Stops listening while the app is off the screen. */
    internal fun stop() {
        if (!listening) {
            return
        }

        manager?.removeUpdates(listener)
        handler.removeCallbacks(goOld)

        gray.value = true
        listening = false
    }
}

/**
 * Starts and stops GPS with the app's screen. Android makes us write
 * all seven of these. Only two have something to do.
 */
private class GpsWatcher(
    private val source: GpsSource,
) : Application.ActivityLifecycleCallbacks {
    override fun onActivityResumed(activity: Activity) {
        source.start()
    }

    override fun onActivityStopped(activity: Activity) {
        source.stop()
    }

    override fun onActivityCreated(
        activity: Activity,
        savedInstanceState: Bundle?,
    ) {
        return
    }

    override fun onActivityStarted(activity: Activity) {
        return
    }

    override fun onActivityPaused(activity: Activity) {
        return
    }

    override fun onActivitySaveInstanceState(
        activity: Activity,
        outState: Bundle,
    ) {
        return
    }

    override fun onActivityDestroyed(activity: Activity) {
        return
    }
}

/**
 * The GPS source. There is one for the whole app, however often this
 * is called. A unit with no GPS receiver gets one too. It never has
 * a position, so the map shows no car there.
 */
fun gpsSource(context: Context): GpsSource {
    val existing = shared

    if (existing != null) {
        return existing
    }

    val app = context.applicationContext as Application
    val manager = app.getSystemService(LocationManager::class.java)
    val source = GpsSource(app, manager)

    app.registerActivityLifecycleCallbacks(GpsWatcher(source))
    shared = source

    return source
}
