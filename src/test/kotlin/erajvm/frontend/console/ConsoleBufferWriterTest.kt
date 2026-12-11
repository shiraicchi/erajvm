package erajvm.frontend.console

import erajvm.vm.ConsoleWrite
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ConsoleBufferWriterTest {

    @Test
    fun printWritesTextSegmentsToBuffer() {
        val buffer = ConsoleBuffer()
        val writer = ConsoleBufferWriter(buffer)

        writer.write(ConsoleWrite.PLAIN, arrayOf("Hello", " ", "World"))

        assertEquals(1, buffer.size)
        val line = buffer.get(0)
        assertEquals(3, line.segments.size)
        assertEquals("Hello", (line.segments[0] as Segment.Text).text)
        assertEquals(" ", (line.segments[1] as Segment.Text).text)
        assertEquals("World", (line.segments[2] as Segment.Text).text)
    }

    @Test
    fun htmlPrintParsesAndRenders() {
        val buffer = ConsoleBuffer()
        val writer = ConsoleBufferWriter(buffer)

        writer.write(ConsoleWrite.HTML, arrayOf("<b>bold</b> and <i>italic</i>"))

        assertTrue(buffer.size >= 1)
    }

    @Test
    fun printButtonWritesButtonSegment() {
        val buffer = ConsoleBuffer()
        val writer = ConsoleBufferWriter(buffer)

        writer.write(ConsoleWrite.BUTTON, arrayOf("Click me", "TARGET_LABEL"))

        assertEquals(1, buffer.size)
        val line = buffer.get(0)
        assertEquals(1, line.segments.size)
        val segment = line.segments[0]
        assertTrue(segment is Segment.Button)
        assertEquals("Click me", (segment as Segment.Button).label)
        assertEquals("TARGET_LABEL", (segment as Segment.Button).target)
    }
}
