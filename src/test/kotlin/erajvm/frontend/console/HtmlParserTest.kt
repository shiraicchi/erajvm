package erajvm.frontend.console

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.Timeout.ThreadMode.SEPARATE_THREAD

@TestInstance(PER_CLASS)
@Timeout(value = 60, unit = java.util.concurrent.TimeUnit.SECONDS, threadMode = SEPARATE_THREAD)
class HtmlParserTest {

    @Test
    fun emptyHtmlProducesRootWithNoChildren() {
        assertEquals(0, HtmlParser.parse("").children.size)
    }

    @Test
    fun plainTextBecomesSingleTextNode() {
        val root = HtmlParser.parse("hello world")
        assertEquals(1, root.children.size)
        assertTrue(root.children.firstOrNull()?.isText == true)
        assertEquals("hello world", root.children.firstOrNull()?.text)
    }

    @Test
    fun startTagProducesElementChild() {
        val root = HtmlParser.parse("<b>hi</b>")
        assertEquals(1, root.children.size)
        val node = root.children.firstOrNull()
        assertEquals("b", node?.tag)
        assertTrue(node?.isElement == true)
    }

    @Test
    fun nestedTagsAreChildNodes() {
        val root = HtmlParser.parse("<b><i>hi</i></b>")
        val b = root.children.firstOrNull()!!
        assertEquals(1, b.children.size)
        assertEquals("i", b.children.firstOrNull()?.tag)
        assertEquals("hi", b.children.firstOrNull()?.children?.firstOrNull()?.text)
    }

    @Test
    fun attributesAreParsedAndLowercased() {
        val root = HtmlParser.parse("<font Color='#FF0000' Face='Arial'>")
        val font = root.children.firstOrNull()!!
        assertEquals("#FF0000", font.attributes["color"])
        assertEquals("Arial", font.attributes["face"])
    }

    @Test
    fun doubleQuotedAttributesWork() {
        val root = HtmlParser.parse("<div align=\"center\">")
        assertEquals("center", root.children.firstOrNull()?.attributes["align"])
    }

    @Test
    fun commentIsSkipped() {
        val root = HtmlParser.parse("a<!-- comment -->b")
        assertEquals(2, root.children.size)
        assertEquals("a", root.children[0].text)
        assertEquals("b", root.children[1].text)
    }

    @Test
    fun entitiesAreUnescaped() {
        val root = HtmlParser.parse("&amp; &lt; &gt; &#x41;")
        assertEquals("& < > A", root.children.firstOrNull()?.text)
    }

    @Test
    fun selfClosingTagHasNoChildren() {
        val root = HtmlParser.parse("<br/>")
        assertEquals(1, root.children.size)
        assertEquals("br", root.children.firstOrNull()?.tag)
        assertEquals(0, root.children.firstOrNull()?.children?.size)
    }

    @Test
    fun multipleSiblings() {
        val root = HtmlParser.parse("<b>x</b><i>y</i>")
        assertEquals(2, root.children.size)
        assertEquals("b", root.children[0].tag)
        assertEquals("i", root.children[1].tag)
    }

    @Test
    fun unexpectedCloseTagThrows() {
        assertFailsWith<IllegalArgumentException> { HtmlParser.parse("hi</b>") }
    }

    @Test
    fun unterminatedEntityThrows() {
        assertFailsWith<IllegalArgumentException> { HtmlParser.parse("&amp") }
    }
}
