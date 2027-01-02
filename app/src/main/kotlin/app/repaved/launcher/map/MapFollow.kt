package app.repaved.launcher.map

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.repaved.launcher.drive.CarPosition
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap

// How long Recenter takes to bring the map back, in milliseconds.
private const val RETURN_LASTS = 400

// How long one press of a zoom button or an arrow key takes.
private const val ZOOM_LASTS = 200L

private const val LOOK_LASTS = 150L

private const val FULL_TURN = 360.0

/**
 * Where to draw the car's arrow: a point on the screen in pixels,
 * and how far the arrow is turned from straight up, in degrees
 * clockwise.
 */
data class CarOnScreen(
    val x: Float,
    val y: Float,
    val turn: Float,
)

private fun toCameraPosition(
    view: CameraView,
    padding: MapPadding,
): CameraPosition =
    CameraPosition
        .Builder()
        .target(LatLng(view.latitude, view.longitude))
        .zoom(view.zoom)
        .tilt(view.tilt)
        .bearing(view.bearing)
        .padding(
            padding.left,
            padding.top,
            padding.right,
            padding.bottom,
        ).build()

private fun toCameraView(position: CameraPosition): CameraView {
    val target = position.target ?: LatLng()

    return CameraView(
        latitude = target.latitude,
        longitude = target.longitude,
        zoom = position.zoom,
        tilt = position.tilt,
        bearing = position.bearing,
    )
}

/**
 * Whether the map follows the car, and everything that changes it.
 *
 * The map starts out following: the car stays at its place on the
 * screen, and the map moves and turns under it. A drag, a pinch or a
 * press of a map key stops that and leaves the map where the driver
 * put it. Recenter goes back.
 *
 * Touch and keys both come through here, so they always do the same
 * thing. The screen reads `following` to show or hide its controls,
 * and `car` to draw the arrow.
 *
 * While it follows, each new position is one order to MapLibre: move
 * there in about a second. MapLibre then moves the camera on its own
 * drawing thread, frame by frame, and this app's main thread does
 * nothing in between. So the map keeps moving evenly even when the
 * main thread is busy, and a parked car costs nothing at all.
 */
class MapFollow {
    /** False after a drag, until Recenter. */
    var following by mutableStateOf(true)
        private set

    /** Where the arrow goes, or null when there is no car to draw. */
    var car by mutableStateOf<CarOnScreen?>(null)
        private set

    private var map: MapLibreMap? = null
    private var padding: MapPadding? = null

    private val glide = CarGlide()
    private var aimed: CarPosition? = null
    private var place: CarPlace? = null

    // The view that the camera was last sent to, so that nothing is
    // sent twice. Null means that the camera has to be sent again.
    private var sent: CameraView? = null

    // The way the map faces while it follows the car. A car with no
    // heading yet is drawn facing this way.
    private var facing = 0.0

    // Set by Recenter. The next frame brings the map back.
    private var returning = false

    // Until this time, the camera is on its way back to the car, and
    // the arrow is not at its usual place yet.
    private var settlesAt = 0L

    private fun stopFollowing() {
        following = false
        returning = false
        settlesAt = 0L
    }

    /**
     * Works out where the car is on the screen. While the map follows
     * the car, that is always the same point. After a drag, and on
     * the way back from one, the map is asked where the car's place
     * now falls.
     */
    private fun drawCar(settled: Boolean) {
        val ready = map
        val room = padding
        val spot = place

        if (ready == null ||
            room == null ||
            spot == null
        ) {
            car = null
            return
        }

        if (settled) {
            val point = carOnScreen(ready.width, ready.height, room)

            car = CarOnScreen(point.x, point.y, turn = 0f)
            return
        }

        val target = LatLng(spot.latitude, spot.longitude)

        // A place beyond the far edge of a tilted map has no honest
        // point on the screen.
        if (!ready.projection.visibleRegion.latLngBounds
                .contains(target)
        ) {
            car = null
            return
        }

        val point = ready.projection.toScreenLocation(target)
        val heading = spot.heading ?: facing
        val turn = (heading - ready.cameraPosition.bearing).mod(FULL_TURN)

        car = CarOnScreen(point.x, point.y, turn.toFloat())
    }

    private val onMoveStarted =
        MapLibreMap.OnCameraMoveStartedListener { reason ->
            val byHand =
                reason ==
                    MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE

            if (byHand) {
                stopFollowing()
            }
        }

    private val onMove =
        MapLibreMap.OnCameraMoveListener {
            if (!following) {
                drawCar(settled = false)
            }
        }

    /** Hooks up a map that is ready. */
    internal fun attach(ready: MapLibreMap) {
        map = ready
        sent = null

        // The map is always tilted and turned the way the car heads,
        // so two fingers cannot lay it flat or turn it. Neither
        // gesture has a way to do it with keys either.
        ready.uiSettings.isTiltGesturesEnabled = false
        ready.uiSettings.isRotateGesturesEnabled = false

        ready.addOnCameraMoveStartedListener(onMoveStarted)
        ready.addOnCameraMoveListener(onMove)
    }

    internal fun detach() {
        map?.removeOnCameraMoveStartedListener(onMoveStarted)
        map?.removeOnCameraMoveListener(onMove)
        map = null
    }

    /** The room to keep clear at the edges, which places the car. */
    internal fun place(room: MapPadding) {
        padding = room
        sent = null
    }

    /**
     * Takes the newest position. It returns how long the car takes
     * to glide there, in milliseconds, or 0 when it goes straight
     * there or has not moved.
     */
    private fun aim(
        position: CarPosition?,
        now: Long,
    ): Long {
        if (position == aimed) {
            return 0L
        }

        aimed = position

        if (position == null) {
            glide.clear()
            return 0L
        }

        val target =
            CarPlace(
                latitude = position.latitude,
                longitude = position.longitude,
                heading = position.heading,
            )

        return glide.aim(target, now)
    }

    /**
     * Brings the map back to the car after Recenter: smoothly when
     * the car is near, and at once when it is far.
     */
    private fun comeBack(
        ready: MapLibreMap,
        camera: CameraPosition,
        view: CameraView,
        now: Long,
    ) {
        returning = false

        if (!closeEnoughToGlide(toCameraView(ready.cameraPosition), view)) {
            ready.moveCamera(CameraUpdateFactory.newCameraPosition(camera))
            return
        }

        ready.easeCamera(
            CameraUpdateFactory.newCameraPosition(camera),
            RETURN_LASTS,
        )

        settlesAt = now + RETURN_LASTS
    }

    /**
     * Sends the camera after the car. `lasts` is how long the move
     * takes, in milliseconds, and 0 means at once.
     */
    private fun followCar(
        now: Long,
        lasts: Long,
    ) {
        val ready = map ?: return
        val room = padding ?: return

        // The camera heads for the newest position, not for where
        // the arrow is drawn right now. With no position at all, it
        // rests on the start spot.
        val target = glide.aim
        val view = target?.let { spot -> followView(spot, facing) }
        val next = view ?: restView()

        if (next == sent) {
            return
        }

        val camera = toCameraPosition(next, room)
        val first = sent == null

        sent = next
        facing = next.bearing

        if (returning) {
            comeBack(ready, camera, next, now)
            return
        }

        if (first ||
            lasts <= 0L
        ) {
            ready.moveCamera(CameraUpdateFactory.newCameraPosition(camera))
            return
        }

        // A steady move with no easing in or out, so that one move
        // runs into the next without a pause.
        ready.easeCamera(
            CameraUpdateFactory.newCameraPosition(camera),
            lasts.toInt(),
            false,
        )

        // A position that arrives on the way back from a drag takes
        // over the move, so the arrow settles when this one ends.
        if (now < settlesAt) {
            settlesAt = now + lasts
        }
    }

    /**
     * One frame of the screen. It takes the newest position, sends
     * the camera after the car if the map follows it, and places the
     * arrow. It returns true while the arrow is still moving across
     * the screen, so the caller knows to come back for the next
     * frame. While the map follows the car, the arrow stands still
     * and no frames are needed.
     */
    internal fun frame(
        position: CarPosition?,
        now: Long,
    ): Boolean {
        val lasts = aim(position, now)

        place = glide.at(now)

        if (following) {
            followCar(now, lasts)
        }

        val comingBack = now < settlesAt

        val settled =
            following &&
                !comingBack

        drawCar(settled)

        if (following) {
            return comingBack
        }

        return glide.moving(now)
    }

    /** Goes back to following the car. */
    fun recenter() {
        val ready = map ?: return

        if (following) {
            return
        }

        ready.cancelTransitions()

        returning = true
        sent = null
        following = true
    }

    /**
     * Zooms in by `levels`, or out when it is negative, around the
     * middle of the clear part of the map. Like a pinch, it stops the
     * following.
     */
    fun zoomBy(levels: Double) {
        val ready = map ?: return
        val camera = ready.cameraPosition
        val middle = camera.target ?: return

        stopFollowing()

        ready.setZoom(
            camera.zoom + levels,
            ready.projection.toScreenLocation(middle),
            ZOOM_LASTS,
        )
    }

    /**
     * Looks farther across or down the map, by a share of the
     * screen. Like a drag, it stops the following. This is how the
     * arrow keys drag the map.
     */
    fun lookBy(
        across: Float,
        down: Float,
    ) {
        val ready = map ?: return

        stopFollowing()

        ready.scrollBy(
            -ready.width * across,
            -ready.height * down,
            LOOK_LASTS,
        )
    }
}
