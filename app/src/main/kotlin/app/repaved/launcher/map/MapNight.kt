package app.repaved.launcher.map

import androidx.compose.runtime.Composable
import app.repaved.launcher.look.isNight

/**
 * Whether the map wears its night colors. The Day, Night and Follow
 * system setting decides, and the map changes with the rest of the
 * app. The setting itself lives in `look`, because every screen reads
 * it. Diagnostics has the switch for now.
 */
@Composable
fun mapIsNight(): Boolean = isNight()
