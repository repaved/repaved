package app.repaved.launcher.log

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

private val TOKYO = ZoneId.of("Asia/Tokyo")

private val NEW_YORK = ZoneId.of("America/New_York")

class SaveReportTest {
    @Test
    fun `a report is named for the time on the unit`() {
        val moment =
            ZonedDateTime
                .of(2027, 1, 1, 16, 35, 12, 0, NEW_YORK)
                .toInstant()
                .toEpochMilli()

        assertEquals(
            "repaved-report-20270101-163512.txt",
            reportFileName(moment, NEW_YORK),
        )

        assertEquals(
            "repaved-report-20270102-063512.txt",
            reportFileName(moment, TOKYO),
        )
    }
}
