package erajvm.config

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ConfigFileParserTest {

    @Test
    fun parsesKeyValueLines() {
        val content = """
            WindowX:800
            WindowY:600
        """.trimIndent()
        val result = ConfigFileParser.parse(content)
        assertEquals("800", result["WindowX"])
        assertEquals("600", result["WindowY"])
    }

    @Test
    fun skipsBlankLinesAndComments() {
        val content = """
            ; This is a comment

            WindowX:800
            ; Another comment
            WindowY:600
        """.trimIndent()
        val result = ConfigFileParser.parse(content)
        assertEquals(2, result.size)
        assertEquals("800", result["WindowX"])
        assertEquals("600", result["WindowY"])
    }

    @Test
    fun ignoresSectionHeaders() {
        val content = """
            [System]
            WindowX:800
            [Display]
            FontSize:16
        """.trimIndent()
        val result = ConfigFileParser.parse(content)
        assertEquals(2, result.size)
        assertEquals("800", result["WindowX"])
        assertEquals("16", result["FontSize"])
    }

    @Test
    fun handlesColonInValue() {
        val content = "TextEditor:C:\\Program Files\\sakura.exe"
        val result = ConfigFileParser.parse(content)
        assertEquals("C:\\Program Files\\sakura.exe", result["TextEditor"])
    }

    @Test
    fun handlesLineContinuation() {
        val content = """
            WindowX:800\
            600
        """.trimIndent()
        val result = ConfigFileParser.parse(content)
        assertEquals("800600", result["WindowX"])
    }

    @Test
    fun continuationSpansMultipleLines() {
        val content = """
            TextEditor:C:\
            Program\
            Files\
            sakura.exe
        """.trimIndent()
        val result = ConfigFileParser.parse(content)
        assertEquals("C:ProgramFilessakura.exe", result["TextEditor"])
    }

    @Test
    fun continuationBrokenByCommentStoresPartialValue() {
        val content = """
            WindowX:800\
            ; this comment breaks the continuation
            WindowY:600
        """.trimIndent()
        val result = ConfigFileParser.parse(content)
        assertEquals("800", result["WindowX"])
        assertEquals("600", result["WindowY"])
    }

    @Test
    fun returnsEmptyMapForEmptyContent() {
        val result = ConfigFileParser.parse("")
        assertEquals(0, result.size)
    }

    @Test
    fun skipsLinesWithoutColon() {
        val content = """
            WindowX:800
            InvalidLine
            WindowY:600
        """.trimIndent()
        val result = ConfigFileParser.parse(content)
        assertEquals(2, result.size)
        assertNull(result["InvalidLine"])
    }

    @Test
    fun trimsKeyButNotValue() {
        val content = "  WindowX  :800"
        val result = ConfigFileParser.parse(content)
        assertEquals("800", result["WindowX"])
    }
}
