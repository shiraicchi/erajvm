package erajvm.parser

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

/** Lexer matches Emuera.EM's `LexicalAnalyzer.cs` tokenization — tasks 2.1–2.9. */
@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class LexerTest {

    private fun tokensOf(source: String): List<Token> = Lexer.tokenize(source, "TEST.ERB")

    @Test
    fun keywordTokenized() {
        val tokens = tokensOf("IF A > 0 THEN")
        assertEquals(listOf(
            KeywordToken(Keyword.IF, at(1, 1)),
            IdentToken("A", at(1, 4)),
            OperatorToken(Operator.GT, at(1, 6)),
            IntToken(0, at(1, 8)),
            KeywordToken(Keyword.THEN, at(1, 10)),
        ), tokens.dropLast(1)) // drop EofToken
        assertTrue(tokens.last() is EofToken)
    }

    @Test
    fun caseInsensitiveKeywords() {
        val tokens = tokensOf("if a > 0 then")
        assertEquals(listOf(
            KeywordToken(Keyword.IF, at(1, 1)),
            IdentToken("a", at(1, 4)),
            OperatorToken(Operator.GT, at(1, 6)),
            IntToken(0, at(1, 8)),
            KeywordToken(Keyword.THEN, at(1, 10)),
        ), tokens.dropLast(1))
    }

    @Test
    fun japaneseIdentifierTokenized() {
        val tokens = tokensOf("変数 = 1")
        assertEquals(listOf(
            IdentToken("変数", at(1, 1)),
            OperatorToken(Operator.ASSIGN, at(1, 4)),
            IntToken(1, at(1, 6)),
        ), tokens.dropLast(1))
    }

    @Test
    fun labelIdentifier() {
        val tokens = tokensOf("@LABEL")
        assertEquals(listOf(LabelToken("LABEL", at(1, 1))), tokens.dropLast(1))
    }

    @Test
    fun integerLiteral() {
        val tokens = tokensOf("123")
        assertEquals(listOf(IntToken(123, at(1, 1))), tokens.dropLast(1))
    }

    @Test
    fun hexAndBinaryLiterals() {
        assertEquals(IntToken(255, at(1, 1)), tokensOf("0xFF").dropLast(1)[0])
        assertEquals(IntToken(5, at(1, 1)), tokensOf("0b101").dropLast(1)[0])
    }

    @Test
    fun stringLiteralWithEscapes() {
        val tokens = tokensOf("\"Hello\\nWorld\"")
        assertEquals(listOf(StrToken("Hello\nWorld", at(1, 1))), tokens.dropLast(1))
    }

    @Test
    fun formStringLiteral() {
        val tokens = tokensOf("`FORM: ...`")
        assertEquals(listOf(FormToken("FORM: ...", at(1, 1))), tokens.dropLast(1))
    }

    @Test
    fun comparisonOperators() {
        val tokens = tokensOf("A <> B")
        assertEquals(listOf(
            IdentToken("A", at(1, 1)),
            OperatorToken(Operator.NE, at(1, 3)),
            IdentToken("B", at(1, 6)),
        ), tokens.dropLast(1))
    }

    @Test
    fun logicalOperators() {
        val tokens = tokensOf("A AND B OR C")
        assertEquals(listOf(
            IdentToken("A", at(1, 1)),
            OperatorToken(Operator.AND, at(1, 3)),
            IdentToken("B", at(1, 7)),
            OperatorToken(Operator.OR, at(1, 9)),
            IdentToken("C", at(1, 12)),
        ), tokens.dropLast(1))
    }

    @Test
    fun commentSkipped() {
        val tokens = tokensOf("' comment\nA = 1")
        assertEquals(listOf(
            IdentToken("A", at(2, 1)),
            OperatorToken(Operator.ASSIGN, at(2, 3)),
            IntToken(1, at(2, 5)),
        ), tokens.dropLast(1))
    }

    @Test
    fun whitespaceSkipped() {
        val tokens = tokensOf("  A\t=  1  ")
        assertEquals(listOf(
            IdentToken("A", at(1, 3)),
            OperatorToken(Operator.ASSIGN, at(1, 5)),
            IntToken(1, at(1, 8)),
        ), tokens.dropLast(1))
    }

    @Test
    fun unterminatedStringThrows() {
        assertFailsWith<IllegalArgumentException> { tokensOf("\"unterminated") }
    }

    @Test
    fun unterminatedFormThrows() {
        assertFailsWith<IllegalArgumentException> { tokensOf("`unterminated") }
    }

    private fun at(line: Int, column: Int) = SourcePosition("TEST.ERB", line, column)
}
