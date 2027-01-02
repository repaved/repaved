package app.repaved.launcher.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

private const val TIME = 1_798_837_512_000L

private const val SINCE_START = 2_100L

class LogEventTest {
    @Test
    fun `an event comes back from its line as it went in`() {
        val event =
            LogEvent(
                time = TIME,
                sinceStart = SINCE_START,
                kind = LogKind.FIRST_PICTURE,
                facts = mapOf(Fact.TOOK to "2100"),
            )

        assertEquals(event, logEventFrom(event.toLine()))
    }

    @Test
    fun `an event with no facts comes back too`() {
        val event = LogEvent(TIME, SINCE_START, LogKind.INTERNET_DOWN)

        assertEquals(event, logEventFrom(event.toLine()))
    }

    @Test
    fun `a value with tabs and line breaks stays on one line`() {
        val trace = "java.lang.Error: a=b\n\tat Some.kt:12\r\n\\end"

        val event =
            LogEvent(
                time = TIME,
                sinceStart = SINCE_START,
                kind = LogKind.CRASH,
                facts = mapOf(Fact.TRACE to trace, Fact.WHY to ""),
            )

        val line = event.toLine()

        assertFalse(line.contains('\n'))
        assertFalse(line.contains('\r'))
        assertEquals(event, logEventFrom(line))
    }

    @Test
    fun `a damaged line is skipped and not guessed at`() {
        assertNull(logEventFrom(""))
        assertNull(logEventFrom("17988375"))
        assertNull(logEventFrom("not-a-time\t12\tstart"))
        assertNull(logEventFrom("1798837512000\tsoon\tstart"))
    }

    @Test
    fun `a kind from a newer version is skipped`() {
        assertNull(logEventFrom("1798837512000\t12\tteleported"))
    }

    @Test
    fun `a fact that was cut short is dropped and the rest is kept`() {
        val event = logEventFrom("1798837512000\t12\tmark\tzoom=17.1\ttur")

        assertEquals(mapOf(Fact.ZOOM to "17.1"), event?.facts)
    }

    @Test
    fun `every kind has a word of its own in the file`() {
        val codes = LogKind.entries.map { it.code }

        assertEquals(codes.size, codes.toSet().size)
    }
}
