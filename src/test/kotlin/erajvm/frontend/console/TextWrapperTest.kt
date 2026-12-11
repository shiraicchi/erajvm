package erajvm.frontend.console

import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.Timeout.ThreadMode.SEPARATE_THREAD

@TestInstance(PER_CLASS)
@Timeout(value = 60, unit = java.util.concurrent.TimeUnit.SECONDS, threadMode = SEPARATE_THREAD)
class TextWrapperTest {

    @Test
    fun emptyTextYieldsSingleEmptyLine() {
        assertEquals(listOf(""), TextWrapper(80).wrap(""))
    }

    @Test
    fun shortTextStaysOnOneLine() {
        assertEquals(listOf("Hello"), TextWrapper(80).wrap("Hello"))
    }

    @Test
    fun longTextWrapsAtConsoleWidth() {
        val wrapper = TextWrapper(10)
        val result = wrapper.wrap("0123456789ABCDEF")
        // 10 half-width cols per line → "0123456789" / "ABCDEF"
        assertEquals(listOf("0123456789", "ABCDEF"), result)
    }

    @Test
    fun fullWidthCharCountsAsTwoColumns() {
        // "あ" is full-width (2), "A" half-width (1). Width 4: "あAあ" = 2+1+2=5 > 4
        val wrapper = TextWrapper(4)
        val result = wrapper.wrap("あAあ")
        assertEquals(listOf("あA", "あ"), result)
    }

    @Test
    fun newlineStartsNewLine() {
        assertEquals(listOf("ab", "cd"), TextWrapper(80).wrap("ab\ncd"))
    }

    @Test
    fun continuationIndentApplied() {
        val wrapper = TextWrapper(10, continuationIndent = 2)
        val result = wrapper.wrap("0123456789AB")
        // line1: "0123456789" (10 cols), line2: "  AB" (indent 2 + "AB")
        assertEquals(listOf("0123456789", "  AB"), result)
    }

    @Test
    fun widthRespected() {
        assertEquals(10, TextWrapper(10).width)
    }
}
