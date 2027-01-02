package app.repaved.launcher.log

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.gestures.MoveGestureDetector
import org.maplibre.android.gestures.StandardScaleGestureDetector
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMap.OnCameraMoveStartedListener
import org.maplibre.android.maps.MapView
import org.maplibre.android.tile.TileOperation
import java.util.Locale

private const val MILLIS_IN_SECOND = 1_000.0

private fun cameraFacts(camera: CameraPosition): Map<String, String> {
    // The map can say it is turned by "minus zero" degrees. Adding
    // zero makes that a plain zero.
    val turn = camera.bearing + 0.0

    val facts =
        mutableMapOf(
            Fact.ZOOM to "%.2f".format(Locale.ROOT, camera.zoom),
            Fact.TURN to "%.1f".format(Locale.ROOT, turn),
            Fact.TILT to "%.1f".format(Locale.ROOT, camera.tilt),
        )

    val target = camera.target ?: return facts

    facts[Fact.LATITUDE] = "%.5f".format(Locale.ROOT, target.latitude)
    facts[Fact.LONGITUDE] = "%.5f".format(Locale.ROOT, target.longitude)

    return facts
}

private fun pieceArrived(
    watch: MapWatch,
    step: TileOperation,
) {
    when (step) {
        TileOperation.LoadFromNetwork -> watch.pieceFromInternet()
        TileOperation.LoadFromCache -> watch.pieceFromSaved()
        TileOperation.Error -> watch.pieceFailed()
        else -> Unit
    }
}

/**
 * Hooks the watch up to the map view. The map engine calls into the
 * app after every frame and for every piece of map, whether anyone
 * listens or not. Listening adds only what `MapWatch` does with the
 * call, which is a little counting.
 */
@Composable
private fun WatchTheView(
    mapView: MapView,
    watch: MapWatch,
) {
    DisposableEffect(mapView, watch) {
        val onFrame =
            MapView.OnDidFinishRenderingFrameWithStatsListener {
                complete,
                cost,
                ->
                watch.frame(
                    nowNanos = System.nanoTime(),
                    nowMillis = SystemClock.uptimeMillis(),
                    complete = complete,
                    drawMillis =
                        (cost.encodingTime + cost.renderingTime) *
                            MILLIS_IN_SECOND,
                )
            }

        val onBegan =
            MapView.OnWillStartRenderingFrameListener { watch.frameBegan() }

        val onChanging =
            MapView.OnCameraIsChangingListener {
                watch.cameraMoved(System.nanoTime())
            }

        val onChanged =
            MapView.OnCameraDidChangeListener {
                watch.cameraMoved(System.nanoTime())
            }

        val onPiece =
            MapView.OnTileActionListener { step, _, _, _, _, _, _ ->
                pieceArrived(watch, step)
            }

        val onFailed =
            MapView.OnDidFailLoadingMapListener { why ->
                watch.failed(why.orEmpty(), SystemClock.uptimeMillis())
            }

        val onRenderError =
            MapView.OnRenderErrorListener {
                watch.failed(RENDER_FAILED, SystemClock.uptimeMillis())
            }

        mapView.addOnWillStartRenderingFrameListener(onBegan)
        mapView.addOnDidFinishRenderingFrameListener(onFrame)
        mapView.addOnCameraIsChangingListener(onChanging)
        mapView.addOnCameraDidChangeListener(onChanged)
        mapView.addOnTileActionListener(onPiece)
        mapView.addOnDidFailLoadingMapListener(onFailed)
        mapView.addOnRenderErrorListener(onRenderError)

        onDispose {
            mapView.removeOnWillStartRenderingFrameListener(onBegan)
            mapView.removeOnDidFinishRenderingFrameListener(onFrame)
            mapView.removeOnCameraIsChangingListener(onChanging)
            mapView.removeOnCameraDidChangeListener(onChanged)
            mapView.removeOnTileActionListener(onPiece)
            mapView.removeOnDidFailLoadingMapListener(onFailed)
            mapView.removeOnRenderErrorListener(onRenderError)
            watch.rest()
        }
    }
}

/**
 * Hooks the watch up to the map's camera and fingers, once the map is
 * ready. The time of a touch is the one Android stamped on it, so the
 * wait inside the app before the map hears of it is counted too.
 */
@Composable
private fun WatchTheMoves(
    map: MapLibreMap?,
    watch: MapWatch,
) {
    DisposableEffect(map, watch) {
        val ready = map ?: return@DisposableEffect onDispose { }

        val onStarted =
            OnCameraMoveStartedListener { reason ->
                val fromTouch =
                    reason == OnCameraMoveStartedListener.REASON_API_GESTURE

                watch.moveBegan(fromTouch)
            }

        val onIdle = MapLibreMap.OnCameraIdleListener { watch.moveEnded() }

        val onDrag =
            object : MapLibreMap.OnMoveListener {
                override fun onMoveBegin(detector: MoveGestureDetector) {
                    watch.dragBegan()
                }

                override fun onMove(detector: MoveGestureDetector) {
                    detector.currentEvent?.let { watch.touched(it.eventTime) }
                }

                override fun onMoveEnd(detector: MoveGestureDetector) {
                    watch.dragEnded()
                }
            }

        val onPinch =
            object : MapLibreMap.OnScaleListener {
                override fun onScaleBegin(
                    detector: StandardScaleGestureDetector,
                ) {
                    watch.dragBegan()
                }

                override fun onScale(detector: StandardScaleGestureDetector) {
                    detector.currentEvent?.let { watch.touched(it.eventTime) }
                }

                override fun onScaleEnd(
                    detector: StandardScaleGestureDetector,
                ) {
                    watch.dragEnded()
                }
            }

        ready.addOnCameraMoveStartedListener(onStarted)
        ready.addOnCameraIdleListener(onIdle)
        ready.addOnMoveListener(onDrag)
        ready.addOnScaleListener(onPinch)

        watch.lookingAt = { cameraFacts(ready.cameraPosition) }

        onDispose {
            ready.removeOnCameraMoveStartedListener(onStarted)
            ready.removeOnCameraIdleListener(onIdle)
            ready.removeOnMoveListener(onDrag)
            ready.removeOnScaleListener(onPinch)
            watch.lookingAt = null
        }
    }
}

/**
 * Lets the log watch the map: frame times while it moves, the wait
 * from a touch to the move, the time to fill an area, and errors. It
 * draws nothing. It works the same whoever moves the map: a finger, a
 * key, or the app as it follows the car.
 */
@Composable
fun MapLog(
    mapView: MapView,
    map: MapLibreMap?,
) {
    val watch = AppLog.mapWatch ?: return

    WatchTheView(mapView, watch)
    WatchTheMoves(map, watch)
}
