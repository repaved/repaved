package app.repaved.launcher.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val LIMIT = 100

class TallyTest {
    @Test
    fun `an empty tally has no middle`() {
        val tally = Tally(LIMIT)

        assertNull(tally.middle())
        assertEquals(0, tally.total)
        assertEquals(0, tally.worst)
        assertEquals("", tally.write())
    }

    @Test
    fun `the middle is the time that half of them stayed under`() {
        val tally = Tally(LIMIT)

        listOf(16L, 17L, 17L, 33L, 50L).forEach { tally.add(it) }

        assertEquals(17, tally.middle())
        assertEquals(50, tally.worst)
        assertEquals(5, tally.total)
    }

    @Test
    fun `a share near the top finds the slow ones`() {
        val tally = Tally(LIMIT)

        repeat(99) { tally.add(16) }
        tally.add(90)

        assertEquals(16, tally.atShare(0.95))
        assertEquals(90, tally.atShare(1.0))
    }

    @Test
    fun `a time past the limit counts as the limit`() {
        val tally = Tally(LIMIT)

        tally.add(5_000)
        tally.add(-3)

        assertEquals(LIMIT, tally.worst)
        assertEquals("0:1,100:1", tally.write())
    }

    @Test
    fun `it reads back what it wrote`() {
        val tally = Tally(LIMIT)

        listOf(16L, 16L, 17L, 40L).forEach { tally.add(it) }

        val copy = Tally(LIMIT)

        copy.addWritten(tally.write())

        assertEquals("16:2,17:1,40:1", tally.write())
        assertEquals(tally.write(), copy.write())
        assertEquals(tally.total, copy.total)
        assertEquals(tally.worst, copy.worst)
    }

    @Test
    fun `two minutes add up to one`() {
        val first = Tally(LIMIT)
        val second = Tally(LIMIT)

        first.add(16)
        second.add(16)
        second.add(70)
        first.add(second)

        assertEquals("16:2,70:1", first.write())
        assertEquals(70, first.worst)
    }

    @Test
    fun `damaged text adds what it can and skips the rest`() {
        val tally = Tally(LIMIT)

        tally.addWritten("16:2,oops,17:,:4,18:x,20:1")
        tally.addWritten(null)
        tally.addWritten("")

        assertEquals("16:2,20:1", tally.write())
    }
}
