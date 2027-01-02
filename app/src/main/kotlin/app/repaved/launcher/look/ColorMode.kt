package app.repaved.launcher.look

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

private const val SETTINGS_FILE = "look"

private const val COLOR_MODE_KEY = "colors"

/**
 * The three ways to pick day or night colors. `code` is the word that
 * is saved. Never change one, or a unit forgets its setting.
 */
enum class ColorMode(
    val code: String,
) {
    DAY("day"),
    NIGHT("night"),
    FOLLOW_SYSTEM("system"),
}

/**
 * The color setting: Day, Night or Follow system. The map and every
 * screen read it, and it is saved as soon as it changes.
 *
 * It is kept in the part of the app's storage that can be read before
 * the unit is unlocked, because the first picture after a cold start
 * already needs to know its colors.
 */
class ColorModeSetting(
    private val saved: SharedPreferences,
) {
    private fun read(): ColorMode {
        val code = saved.getString(COLOR_MODE_KEY, null)

        return ColorMode.entries.find { it.code == code }
            ?: ColorMode.FOLLOW_SYSTEM
    }

    var mode by mutableStateOf(read())
        private set

    fun choose(choice: ColorMode) {
        mode = choice
        saved.edit().putString(COLOR_MODE_KEY, choice.code).apply()
    }
}

@Volatile
private var theSetting: ColorModeSetting? = null

/** The one color setting of the app. */
fun colorModeSetting(context: Context): ColorModeSetting {
    theSetting?.let { return it }

    val saved =
        context
            .applicationContext
            .createDeviceProtectedStorageContext()
            .getSharedPreferences(SETTINGS_FILE, Context.MODE_PRIVATE)

    val setting = ColorModeSetting(saved)

    theSetting = setting

    return setting
}

/** The color setting, for a screen. */
@Composable
fun rememberColorModeSetting(): ColorModeSetting {
    val context = LocalContext.current

    return remember(context) { colorModeSetting(context) }
}

/**
 * Whether the app wears its night colors right now. Day and Night
 * say so outright. Follow system asks Android.
 */
@Composable
fun isNight(): Boolean {
    val mode = rememberColorModeSetting().mode
    val systemIsDark = isSystemInDarkTheme()

    if (mode == ColorMode.DAY) {
        return false
    }

    if (mode == ColorMode.NIGHT) {
        return true
    }

    return systemIsDark
}

/** The launcher's colors for right now. */
@Composable
fun currentPalette(): Palette {
    if (isNight()) {
        return NightPalette
    }

    return DayPalette
}
