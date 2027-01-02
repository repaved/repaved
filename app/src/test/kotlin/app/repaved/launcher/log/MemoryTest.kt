package app.repaved.launcher.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val PAGE = 4_096L

class MemoryTest {
    @Test
    fun `it reads the pages the app holds from the line Linux keeps`() {
        // 52,246 pages of 4 KB are 214 MB.
        val statm = "1415782 52246 30120 6 0 210000 0\n"

        assertEquals(52_246 * PAGE, heldBytes(statm, PAGE))
    }

    @Test
    fun `a line that is not what Linux writes gives no number`() {
        assertNull(heldBytes("", PAGE))
        assertNull(heldBytes("1415782", PAGE))
        assertNull(heldBytes("many pages here", PAGE))
    }
}
