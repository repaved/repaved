package app.repaved.launcher.look

import android.content.Context
import android.icu.util.LocaleData
import android.icu.util.ULocale
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import app.repaved.launcher.R
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.util.Locale

private const val CLOCK_OF_12 = "h:mm:ss"

private const val CLOCK_OF_24 = "H:mm:ss"

// What Android is asked for to get a short date, such as "Dec 27" in
// the United States and "27. Dez." in Germany, and the same with its
// year.
private const val SHORT_DATE = "MMMd"

private const val SHORT_DATE_WITH_YEAR = "yMMMd"

private const val MILLIS_IN_SECOND = 1_000L

private const val MILLIS_IN_MINUTE = 60_000L

private const val MILLIS_IN_HOUR = 3_600_000L

// Below this, a time is given in milliseconds, and above it in
// seconds.
private const val SECONDS_START = 1_000L

// Below this, seconds get one decimal place.
private const val WHOLE_SECONDS_START = 10_000L

// From here on a time is given in minutes, and then in hours.
private const val MINUTES_START = 120_000L

private const val HOURS_START = 7_200_000L

private const val BYTES_IN_MEGABYTE = 1_048_576.0

private const val PERCENT = 100.0

// Below this many percent, a share gets one decimal place.
private const val WHOLE_PERCENT_START = 10.0

private const val METERS_IN_MILE = 1_609.344

private const val METERS_IN_FOOT = 0.3048

private const val METERS_IN_KILOMETER = 1_000.0

// A distance shorter than a tenth of a mile is given in feet.
private const val MILES_START = 0.1

// From this many miles or kilometers on, there is no decimal place.
private const val WHOLE_DISTANCE_START = 10.0

/** Road distances come in miles or in kilometers. */
enum class DistanceUnit {
    MILES,
    KILOMETERS,
}

/**
 * The words that go around a number, from the string file. Each one
 * has a single place for the number, so a translator can move it.
 */
data class UnitWords(
    val milliseconds: String,
    val seconds: String,
    val minutes: String,
    val hours: String,
    val megabytes: String,
    val percent: String,
    val feet: String,
    val miles: String,
    val meters: String,
    val kilometers: String,
)

/**
 * Turns every number that has a unit into words for the screen. It
 * knows miles and kilometers, a 12-hour and a 24-hour clock, and how
 * the country writes numbers and dates. A screen never puts a unit
 * beside a number by itself. It asks here.
 *
 * Short distances are in feet wherever roads are signed in miles. The
 * United Kingdom signs them in yards. That waits for the field that
 * `signs/AGENTS.md` plans for 0.6.
 */
class UnitFormat(
    private val locale: Locale,
    private val distance: DistanceUnit,
    private val clockOf24: Boolean,
    private val zone: ZoneId,
    private val datePattern: String,
    private val dateWithYearPattern: String,
    private val words: UnitWords,
) {
    private fun number(
        value: Double,
        decimals: Int,
    ): String {
        val format = NumberFormat.getNumberInstance(locale)

        format.minimumFractionDigits = decimals
        format.maximumFractionDigits = decimals

        return format.format(value)
    }

    private fun timeText(
        time: Long,
        pattern: String,
    ): String =
        DateTimeFormatter
            .ofPattern(pattern, locale)
            .withDecimalStyle(DecimalStyle.of(locale))
            .withZone(zone)
            .format(Instant.ofEpochMilli(time))

    /**
     * The time of day to the second, such as 4:35:12 or 16:35:12. The
     * 12-hour clock has no AM or PM, as in the drawings.
     */
    fun clock(time: Long): String {
        if (clockOf24) {
            return timeText(time, CLOCK_OF_24)
        }

        return timeText(time, CLOCK_OF_12)
    }

    /** The day without the year, such as Dec 27. */
    fun day(time: Long): String = timeText(time, datePattern)

    /**
     * When something happened, as a list shows it: the time of day for
     * something that happened today, and the day for anything else.
     * A day in another year shows its year. A unit whose clock was
     * wrong can stamp a line with a day years away, and a bare "Jan 1"
     * would pass for this year's.
     */
    fun moment(
        time: Long,
        now: Long,
    ): String {
        val thatDay = Instant.ofEpochMilli(time).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()

        if (thatDay == today) {
            return clock(time)
        }

        if (thatDay.year != today.year) {
            return timeText(time, dateWithYearPattern)
        }

        return day(time)
    }

    /** How long something took, such as 38 ms, 2.1 s, 48 s or 5 min. */
    fun duration(millis: Long): String {
        if (millis < SECONDS_START) {
            return words.milliseconds.format(number(millis.toDouble(), 0))
        }

        val seconds = millis.toDouble() / MILLIS_IN_SECOND

        if (millis < WHOLE_SECONDS_START) {
            return words.seconds.format(number(seconds, 1))
        }

        if (millis < MINUTES_START) {
            return words.seconds.format(number(seconds, 0))
        }

        val minutes = millis.toDouble() / MILLIS_IN_MINUTE

        if (millis < HOURS_START) {
            return words.minutes.format(number(minutes, 0))
        }

        val hours = millis.toDouble() / MILLIS_IN_HOUR

        return words.hours.format(number(hours, 0))
    }

    /** How much memory, such as 214 MB. */
    fun megabytes(bytes: Long): String =
        words.megabytes.format(number(bytes / BYTES_IN_MEGABYTE, 0))

    /** A share of a whole, such as 0.8% for 0.008. */
    fun percent(share: Double): String {
        val percent = share * PERCENT

        if (percent < WHOLE_PERCENT_START) {
            return words.percent.format(number(percent, 1))
        }

        return words.percent.format(number(percent, 0))
    }

    private fun long(
        amount: Double,
        word: String,
    ): String {
        if (amount < WHOLE_DISTANCE_START) {
            return word.format(number(amount, 1))
        }

        return word.format(number(amount, 0))
    }

    private fun inMiles(meters: Double): String {
        val miles = meters / METERS_IN_MILE

        if (miles < MILES_START) {
            return words.feet.format(number(meters / METERS_IN_FOOT, 0))
        }

        return long(miles, words.miles)
    }

    private fun inKilometers(meters: Double): String {
        if (meters < METERS_IN_KILOMETER) {
            return words.meters.format(number(meters, 0))
        }

        return long(meters / METERS_IN_KILOMETER, words.kilometers)
    }

    /** A distance, such as 12 ft, 0.3 mi, 4 m or 1.2 km. */
    fun distance(meters: Double): String {
        if (distance == DistanceUnit.MILES) {
            return inMiles(meters)
        }

        return inKilometers(meters)
    }
}

/**
 * Whether this place signs its roads in miles. Android knows which
 * countries do, so the app keeps no list of its own. From 0.3, the
 * country comes from GPS and the files in `signs/`, not from the
 * unit's language setting.
 */
private fun distanceUnit(locale: Locale): DistanceUnit {
    val system = LocaleData.getMeasurementSystem(ULocale.forLocale(locale))

    if (system == LocaleData.MeasurementSystem.US) {
        return DistanceUnit.MILES
    }

    if (system == LocaleData.MeasurementSystem.UK) {
        return DistanceUnit.MILES
    }

    return DistanceUnit.KILOMETERS
}

private fun unitWords(context: Context): UnitWords =
    UnitWords(
        milliseconds = context.getString(R.string.unit_milliseconds),
        seconds = context.getString(R.string.unit_seconds),
        minutes = context.getString(R.string.unit_minutes),
        hours = context.getString(R.string.unit_hours),
        megabytes = context.getString(R.string.unit_megabytes),
        percent = context.getString(R.string.unit_percent),
        feet = context.getString(R.string.unit_feet),
        miles = context.getString(R.string.unit_miles),
        meters = context.getString(R.string.unit_meters),
        kilometers = context.getString(R.string.unit_kilometers),
    )

/**
 * The formatter for this unit as it is set up now: its language, its
 * region, its time zone, and the 12-hour or 24-hour clock that was
 * picked in Android's settings.
 */
fun unitFormat(context: Context): UnitFormat {
    val locale = context.resources.configuration.locales[0]

    return UnitFormat(
        locale = locale,
        distance = distanceUnit(locale),
        clockOf24 = DateFormat.is24HourFormat(context),
        zone = ZoneId.systemDefault(),
        datePattern = DateFormat.getBestDateTimePattern(locale, SHORT_DATE),
        dateWithYearPattern =
            DateFormat.getBestDateTimePattern(locale, SHORT_DATE_WITH_YEAR),
        words = unitWords(context),
    )
}

/** The formatter for a screen. It is made again when a setting changes. */
@Composable
fun rememberUnitFormat(): UnitFormat {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current

    return remember(context, configuration) { unitFormat(context) }
}
