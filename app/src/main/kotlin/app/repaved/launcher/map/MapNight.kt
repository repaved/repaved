package app.repaved.launcher.map

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable

/**
 * Whether the map wears its night colors. For now it follows the
 * system. The Day, Night and Follow system switch decides here when it
 * arrives.
 */
@Composable
fun mapIsNight(): Boolean = isSystemInDarkTheme()
