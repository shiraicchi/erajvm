package erajvm.frontend.console

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.Timeout.ThreadMode.SEPARATE_THREAD

@TestInstance(PER_CLASS)
@Timeout(value = 60, unit = java.util.concurrent.TimeUnit.SECONDS, threadMode = SEPARATE_THREAD)
class ConsoleBufferTest {

    @Test
    fun appendIncreasesSizeAndMarksDirty() {
        val buf = ConsoleBuffer(100)
        buf.append(ConsoleLine(listOf(Segment.Text("hello"))))
        assertEquals(1, buf.size)
        assertTrue(buf.dirtyLines.contains(0))
    }

    @Test
    fun bufferTruncatesOldestAtMaxLines() {
        val buf = ConsoleBuffer(3)
        repeat(5) { i -> buf.append(ConsoleLine(listOf(Segment.Text("line$i")))) }
        assertEquals(3, buf.size)
        assertEquals("line2", (buf.get(0).segments.firstOrNull() as? Segment.Text)?.text)
        assertEquals("line3", (buf.get(1).segments.firstOrNull() as? Segment.Text)?.text)
        assertEquals("line4", (buf.get(2).segments.firstOrNull() as? Segment.Text)?.text)
    }

    @Test
    fun clearEmptiesBufferAndDirty() {
        val buf = ConsoleBuffer(100)
        buf.append(ConsoleLine(listOf(Segment.Text("a"))))
        buf.markDirty(0)
        assertTrue(buf.dirtyLines.isNotEmpty())
        buf.clear()
        assertEquals(0, buf.size)
        assertTrue(buf.dirtyLines.isEmpty())
    }

    @Test
    fun evictionMarksAllLinesDirty() {
        val buf = ConsoleBuffer(2)
        buf.append(ConsoleLine(listOf(Segment.Text("a"))))
        buf.append(ConsoleLine(listOf(Segment.Text("b"))))
        buf.dirtyLines.clear() // both clean
        buf.append(ConsoleLine(listOf(Segment.Text("c")))) // evicts "a", shifts indices
        assertEquals(2, buf.size)
        assertEquals(2, buf.dirtyLines.size) // all lines repainted after eviction
    }

    @Test
    fun scrollClamps() {
        val buf = ConsoleBuffer(100)
        repeat(5) { i -> buf.append(ConsoleLine(listOf(Segment.Text("line$i")))) }
        buf.scroll(10)
        assertEquals(4, buf.scrollOffset)
        buf.scroll(-100)
        assertEquals(0, buf.scrollOffset)
    }
}
