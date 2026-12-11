package erajvm.frontend.console

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.Timeout.ThreadMode.SEPARATE_THREAD

@TestInstance(PER_CLASS)
@Timeout(value = 60, unit = java.util.concurrent.TimeUnit.SECONDS, threadMode = SEPARATE_THREAD)
class HtmlRendererTest {

    private fun firstText(lines: List<ConsoleLine>): Segment.Text? {
        return lines.firstOrNull()?.segments?.firstOrNull() as? Segment.Text
    }

    @Test
    fun plainTextRendersAsSingleTextSegment() {
        val lines = HtmlRenderer(ConsoleBuffer(100)).render("hello")
        assertEquals(1, lines.size)
        val seg = firstText(lines)
        assertNotNull(seg)
        assertEquals("hello", seg.text)
    }

    @Test
    fun boldTagSetsBold() {
        val lines = HtmlRenderer(ConsoleBuffer(100)).render("<b>bold</b>")
        val seg = firstText(lines)!!
        assertTrue(seg.style.bold)
        assertEquals("bold", seg.text)
    }

    @Test
    fun nestedBoldAndItalicAppliesBoth() {
        val lines = HtmlRenderer(ConsoleBuffer(100)).render("<b>x<i>y</i>z</b>")
        val segs = lines.flatMap { it.segments }.filterIsInstance<Segment.Text>()
        assertEquals(3, segs.size)
        assertEquals("x", segs[0].text)
        assertTrue(segs[0].style.bold)
        assertFalse(segs[0].style.italic)
        assertEquals("y", segs[1].text)
        assertTrue(segs[1].style.bold)
        assertTrue(segs[1].style.italic)
        assertEquals("z", segs[2].text)
        assertTrue(segs[2].style.bold)
        assertFalse(segs[2].style.italic)
    }

    @Test
    fun fontColorIsApplied() {
        val lines = HtmlRenderer(ConsoleBuffer(100)).render("<font color='#FF0000'>red</font>")
        val seg = firstText(lines)!!
        assertEquals(0xFFFF0000.toInt(), seg.style.color)
    }

    @Test
    fun fontColorUsesNamedColor() {
        val lines = HtmlRenderer(ConsoleBuffer(100)).render("<font color='blue'>blue</font>")
        val seg = firstText(lines)!!
        assertEquals(0xFF0000FF.toInt(), seg.style.color)
    }

    @Test
    fun brCreatesNewLine() {
        val lines = HtmlRenderer(ConsoleBuffer(100)).render("a<br>b")
        assertEquals(2, lines.size)
        assertEquals("a", firstText(lines)!!.text)
        assertEquals("b", firstText(lines.drop(1))!!.text)
    }

    @Test
    fun divAlignCenterSetsAlignment() {
        val lines = HtmlRenderer(ConsoleBuffer(100)).render("<div align='center'>c</div>")
        assertEquals(Alignment.Center, lines.first().alignment)
    }

    @Test
    fun pAlignRightSetsAlignment() {
        val lines = HtmlRenderer(ConsoleBuffer(100)).render("<p align='right'>r</p>")
        assertEquals(Alignment.Right, lines.first().alignment)
    }

    @Test
    fun buttonCreatesSegmentWithIdAndTarget() {
        val lines = HtmlRenderer(ConsoleBuffer(100)).render("<button value='@START'>Start</button>")
        val seg = lines.flatMap { it.segments }.firstOrNull() as? Segment.Button
        assertNotNull(seg)
        assertEquals(1, seg.id)
        assertEquals("Start", seg.label)
        assertEquals("@START", seg.target)
    }

    @Test
    fun buttonsGetSequentialIds() {
        val lines = HtmlRenderer(ConsoleBuffer(100)).render("<button value='a'>A</button><button value='b'>B</button>")
        val buttons = lines.flatMap { it.segments }.filterIsInstance<Segment.Button>()
        assertEquals(2, buttons.size)
        assertEquals(1, buttons[0].id)
        assertEquals(2, buttons[1].id)
    }

    @Test
    fun imgCreatesImageSegment() {
        val lines = HtmlRenderer(ConsoleBuffer(100)).render("<img src='5'>")
        val seg = lines.flatMap { it.segments }.firstOrNull() as? Segment.Image
        assertNotNull(seg)
        assertEquals(5, seg.spriteId)
    }

    @Test
    fun hrCreatesShapeAndNewLine() {
        val lines = HtmlRenderer(ConsoleBuffer(100)).render("a<hr>b")
        assertEquals(3, lines.size)
        val shape = lines[1].segments.firstOrNull() as? Segment.Shape
        assertNotNull(shape)
        assertEquals("b", firstText(lines.drop(2))!!.text)
    }

    @Test
    fun tableTrTdRendersRows() {
        val lines = HtmlRenderer(ConsoleBuffer(100)).render("<table><tr><td>x</td><td>y</td></tr></table>")
        assertTrue(lines.size >= 1)
        val texts = lines.flatMap { it.segments }.filterIsInstance<Segment.Text>().map { it.text }
        assertTrue(texts.contains("x"))
        assertTrue(texts.contains("y"))
    }

    @Test
    fun entitiesAreUnescapedInRenderedText() {
        val lines = HtmlRenderer(ConsoleBuffer(100)).render("&amp;")
        assertEquals("&", firstText(lines)!!.text)
    }

    @Test
    fun anchorIsUnderlinedBlue() {
        val lines = HtmlRenderer(ConsoleBuffer(100)).render("<a href='#'>link</a>")
        val seg = firstText(lines)!!
        assertTrue(seg.style.underline)
        assertEquals(0xFF0000FF.toInt(), seg.style.color)
    }

    @Test
    fun newlineInTextBreaksLine() {
        val lines = HtmlRenderer(ConsoleBuffer(100)).render("a\nb")
        assertEquals(2, lines.size)
    }

    @Test
    fun invalidColorThrows() {
        val renderer = HtmlRenderer(ConsoleBuffer(100))
        assertFailsWith<IllegalArgumentException> { renderer.render("<font color='notacolor'>x</font>") }
    }

    @Test
    fun badAlignThrows() {
        val renderer = HtmlRenderer(ConsoleBuffer(100))
        assertFailsWith<IllegalArgumentException> { renderer.render("<div align='sideways'>x</div>") }
    }

    @Test
    fun styleResetsAfterClosingTag() {
        val lines = HtmlRenderer(ConsoleBuffer(100)).render("<b>x</b>y")
        val segs = lines.flatMap { it.segments }.filterIsInstance<Segment.Text>()
        assertEquals(2, segs.size)
        assertTrue(segs[0].style.bold)
        assertFalse(segs[1].style.bold)
    }
}
