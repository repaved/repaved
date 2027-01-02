package app.repaved.launcher.look

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

// The words as the English string file has them.
private val ENGLISH =
    UnitWords(
        milliseconds = "%1\$s ms",
        seconds = "%1\$s s",
        minutes = "%1\$s min",
        hours = "%1\$s h",
        megabytes = "%1\$s MB",
        percent = "%1\$s%%",
        feet = "%1\$s ft",
        miles = "%1\$s mi",
        meters = "%1\$s m",
        kilometers = "%1\$s km",
    )

private val NEW_YORK = ZoneId.of("America/New_York")

private val BERLIN = ZoneId.of("Europe/Berlin")

private val TOKYO = ZoneId.of("Asia/Tokyo")

private const val BYTES_IN_MEGABYTE = 1_048_576L

private fun inMiles() =
    UnitFormat(
        locale = Locale.US,
        distance = DistanceUnit.MILES,
        clockOf24 = false,
        zone = NEW_YORK,
        datePattern = "MMM d",
        dateWithYearPattern = "MMM d, y",
        words = ENGLISH,
    )

private fun inKilometers() =
    UnitFormat(
        locale = Locale.GERMANY,
        distance = DistanceUnit.KILOMETERS,
        clockOf24 = true,
        zone = BERLIN,
        datePattern = "d. MMM",
        dateWithYearPattern = "d. MMM y",
        words = ENGLISH,
    )

private fun at(
    zone: ZoneId,
    day: Int,
    hour: Int,
): Long =
    ZonedDateTime
        .of(2026, 12, day, hour, 35, 12, 0, zone)
        .toInstant()
        .toEpochMilli()

class UnitFormatTest {
    @Test
    fun `a short distance in a miles country is in feet`() {
        assertEquals("12 ft", inMiles().distance(3.7))
        assertEquals("499 ft", inMiles().distance(152.0))
    }

    @Test
    fun `a longer distance in a miles country is in miles`() {
        assertEquals("0.1 mi", inMiles().distance(161.0))
        assertEquals("0.3 mi", inMiles().distance(500.0))
        assertEquals("1.0 mi", inMiles().distance(1_609.344))
        assertEquals("9.9 mi", inMiles().distance(16_000.0))
        assertEquals("31 mi", inMiles().distance(50_000.0))
    }

    @Test
    fun `a short distance in a kilometer country is in meters`() {
        assertEquals("4 m", inKilometers().distance(3.7))
        assertEquals("999 m", inKilometers().distance(999.4))
    }

    @Test
    fun `a longer distance in a kilometer country is in kilometers`() {
        // Germany writes the decimal point as a comma.
        assertEquals("1,0 km", inKilometers().distance(1_000.0))
        assertEquals("1,2 km", inKilometers().distance(1_234.0))
        assertEquals("50 km", inKilometers().distance(50_000.0))
    }

    @Test
    fun `the same stretch reads right in both units`() {
        // 932 miles is 1,500 kilometers, the longest trip in one
        // request for directions.
        assertEquals("932 mi", inMiles().distance(1_500_000.0))
        assertEquals("1.500 km", inKilometers().distance(1_500_000.0))
    }

    @Test
    fun `the clock has 12 hours or 24`() {
        val afternoonInNewYork = at(NEW_YORK, 27, 16)
        val afternoonInBerlin = at(BERLIN, 27, 16)

        assertEquals("4:35:12", inMiles().clock(afternoonInNewYork))
        assertEquals("16:35:12", inKilometers().clock(afternoonInBerlin))
    }

    @Test
    fun `midnight is 12 on one clock and 0 on the other`() {
        assertEquals("12:35:12", inMiles().clock(at(NEW_YORK, 27, 0)))
        assertEquals("0:35:12", inKilometers().clock(at(BERLIN, 27, 0)))
    }

    @Test
    fun `the clock follows the time zone of the unit`() {
        val inTokyo =
            UnitFormat(
                locale = Locale.JAPAN,
                distance = DistanceUnit.KILOMETERS,
                clockOf24 = true,
                zone = TOKYO,
                datePattern = "M/d",
                dateWithYearPattern = "y/M/d",
                words = ENGLISH,
            )

        // One moment: 4:35 in the afternoon in New York is 6:35 the
        // next morning in Tokyo.
        val moment = at(NEW_YORK, 27, 16)

        assertEquals("6:35:12", inTokyo.clock(moment))
        assertEquals("12/28", inTokyo.day(moment))
    }

    @Test
    fun `today shows the time and an older day shows the date`() {
        val now = at(NEW_YORK, 29, 16)

        assertEquals("9:35:12", inMiles().moment(at(NEW_YORK, 29, 9), now))
        assertEquals("Dec 27", inMiles().moment(at(NEW_YORK, 27, 9), now))
    }

    @Test
    fun `a day in another year shows its year`() {
        // A unit with a wrong clock stamped this line six years ago.
        val wrongClock =
            ZonedDateTime
                .of(2020, 1, 1, 9, 0, 0, 0, NEW_YORK)
                .toInstant()
                .toEpochMilli()

        val now = at(NEW_YORK, 29, 16)

        assertEquals("Jan 1, 2020", inMiles().moment(wrongClock, now))
        assertEquals("1. Jan. 2020", inKilometers().moment(wrongClock, now))
    }

    @Test
    fun `a date is written the country's way`() {
        assertEquals("27. Dez.", inKilometers().day(at(BERLIN, 27, 9)))
    }

    @Test
    fun `a time span picks the unit that reads best`() {
        assertEquals("38 ms", inMiles().duration(38))
        assertEquals("999 ms", inMiles().duration(999))
        assertEquals("2.1 s", inMiles().duration(2_100))
        assertEquals("48 s", inMiles().duration(48_000))
        assertEquals("5 min", inMiles().duration(300_000))
        assertEquals("3 h", inMiles().duration(10_800_000))
        assertEquals("2,1 s", inKilometers().duration(2_100))
    }

    @Test
    fun `memory is in whole megabytes`() {
        assertEquals("214 MB", inMiles().megabytes(214 * BYTES_IN_MEGABYTE))
        assertEquals("0 MB", inMiles().megabytes(0))
    }

    @Test
    fun `a small share keeps one decimal place`() {
        assertEquals("0.8%", inMiles().percent(0.008))
        assertEquals("0.0%", inMiles().percent(0.0))
        assertEquals("12%", inMiles().percent(0.12))
        assertEquals("0,8%", inKilometers().percent(0.008))
    }
}
