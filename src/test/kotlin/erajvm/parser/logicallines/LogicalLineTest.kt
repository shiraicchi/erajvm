package erajvm.parser.logicallines

import erajvm.parser.IdentToken
import erajvm.parser.IntToken
import erajvm.parser.Keyword
import erajvm.parser.KeywordToken
import erajvm.parser.Operator
import erajvm.parser.OperatorToken
import erajvm.parser.SourcePosition
import erajvm.parser.SymbolToken
import erajvm.parser.Token
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class LogicalLineTest {

    private fun p(line: Int, column: Int) = SourcePosition("TEST.ERB", line, column)

    private fun ident(name: String, line: Int, col: Int) = IdentToken(name, p(line, col))
    private fun int(v: Long, line: Int, col: Int) = IntToken(v, p(line, col))
    private fun op(o: Operator, line: Int, col: Int) = OperatorToken(o, p(line, col))
    private fun sym(ch: Char, line: Int, col: Int) = SymbolToken(ch, p(line, col))
    private fun kw(k: Keyword, line: Int, col: Int) = KeywordToken(k, p(line, col))

    private fun lineOf(vararg tokens: Token) = tokens.toList()

    // ---------- LogicalLineParser ----------

    @Test
    fun emptyTokenStream() {
        assertEquals(emptyList(), LogicalLineParser().parse(emptyList()))
    }

    @Test
    fun singlePhysicalLine() {
        val tokens = lineOf(ident("A", 1, 1), op(Operator.ASSIGN, 1, 3), int(1, 1, 5))
        assertEquals(listOf(LogicalLine(tokens, IntRange(1, 1))), LogicalLineParser().parse(tokens))
    }

    @Test
    fun twoPhysicalLinesNoContinuation() {
        val t1 = lineOf(ident("A", 1, 1), op(Operator.ASSIGN, 1, 3), int(1, 1, 5))
        val t2 = lineOf(ident("B", 2, 1), op(Operator.ASSIGN, 2, 3), int(2, 2, 5))
        assertEquals(
            listOf(LogicalLine(t1, IntRange(1, 1)), LogicalLine(t2, IntRange(2, 2))),
            LogicalLineParser().parse(t1 + t2),
        )
    }

    @Test
    fun underscoreContinuationJoinsTwoLines() {
        val t1 = lineOf(ident("A", 1, 1), op(Operator.ASSIGN, 1, 3), int(1, 1, 5), ident("_", 1, 7))
        val t2 = lineOf(op(Operator.PLUS, 2, 1), int(2, 2, 3))
        assertEquals(
            listOf(
                LogicalLine(
                    listOf(ident("A", 1, 1), op(Operator.ASSIGN, 1, 3), int(1, 1, 5), op(Operator.PLUS, 2, 1), int(2, 2, 3)),
                    IntRange(1, 2),
                )
            ),
            LogicalLineParser().parse(t1 + t2),
        )
    }

    @Test
    fun underscoreContinuationJoinsThreeLines() {
        val t1 = lineOf(ident("A", 1, 1), ident("_", 1, 3))
        val t2 = lineOf(ident("B", 2, 1), ident("_", 2, 3))
        val t3 = lineOf(ident("C", 3, 1))
        assertEquals(
            listOf(LogicalLine(listOf(ident("A", 1, 1), ident("B", 2, 1), ident("C", 3, 1)), IntRange(1, 3))),
            LogicalLineParser().parse(t1 + t2 + t3),
        )
    }

    @Test
    fun trailingUnderscoreAtEndOfFileIsDropped() {
        val tokens = lineOf(ident("A", 1, 1), ident("_", 1, 3))
        assertEquals(listOf(LogicalLine(listOf(ident("A", 1, 1)), IntRange(1, 1))), LogicalLineParser().parse(tokens))
    }

    @Test
    fun commaContinuesToNextLine() {
        val t1 = lineOf(kw(Keyword.PRINT, 1, 1), ident("A", 1, 7), sym(',', 1, 9))
        val t2 = lineOf(ident("B", 2, 1))
        assertEquals(
            listOf(LogicalLine(listOf(kw(Keyword.PRINT, 1, 1), ident("A", 1, 7), sym(',', 1, 9), ident("B", 2, 1)), IntRange(1, 2))),
            LogicalLineParser().parse(t1 + t2),
        )
    }

    @Test
    fun binaryOperatorContinuesToNextLine() {
        val t1 = lineOf(ident("A", 1, 1), op(Operator.PLUS, 1, 3))
        val t2 = lineOf(ident("B", 2, 1))
        assertEquals(
            listOf(LogicalLine(listOf(ident("A", 1, 1), op(Operator.PLUS, 1, 3), ident("B", 2, 1)), IntRange(1, 2))),
            LogicalLineParser().parse(t1 + t2),
        )
    }

    @Test
    fun assignmentDoesNotContinue() {
        val t1 = lineOf(ident("A", 1, 1), op(Operator.ASSIGN, 1, 3))
        val t2 = lineOf(int(1, 2, 1))
        assertEquals(
            listOf(LogicalLine(t1, IntRange(1, 1)), LogicalLine(t2, IntRange(2, 2))),
            LogicalLineParser().parse(t1 + t2),
        )
    }

    @Test
    fun eofTokenIgnored() {
        val tokens = lineOf(ident("A", 1, 1), erajvm.parser.EofToken)
        assertEquals(listOf(LogicalLine(listOf(ident("A", 1, 1)), IntRange(1, 1))), LogicalLineParser().parse(tokens))
    }

    // ---------- FormString (FormParser) ----------

    @Test
    fun plainTextForm() {
        assertEquals(FormString("hello", emptyList()), FormParser.parse("hello"))
    }

    @Test
    fun plainTextTrimmed() {
        assertEquals(FormString("hello", emptyList()), FormParser.parse("  hello  "))
    }

    @Test
    fun percentSegment() {
        assertEquals(
            FormString("", listOf(PercentSegment(suffix = "", expr = "name", width = null, align = Align.RIGHT))),
            FormParser.parse("%name%"),
        )
    }

    @Test
    fun percentSegmentWithLiteralAround() {
        assertEquals(
            FormString("hello ", listOf(PercentSegment(suffix = " world", expr = "name", width = null, align = Align.RIGHT))),
            FormParser.parse("hello %name% world"),
        )
    }

    @Test
    fun percentSegmentWithWidthAndAlign() {
        assertEquals(
            FormString("", listOf(PercentSegment(suffix = "", expr = "STR:0", width = 10, align = Align.LEFT))),
            FormParser.parse("%STR:0,10,LEFT%"),
        )
        assertEquals(
            FormString("", listOf(PercentSegment(suffix = "", expr = "STR:0", width = 10, align = Align.RIGHT))),
            FormParser.parse("%STR:0,10%"),
        )
    }

    @Test
    fun braceSegment() {
        assertEquals(
            FormString("", listOf(BraceSegment(suffix = "", expr = "A", width = null, align = Align.RIGHT))),
            FormParser.parse("{A}"),
        )
        assertEquals(
            FormString("", listOf(BraceSegment(suffix = "", expr = "A", width = 10, align = Align.LEFT))),
            FormParser.parse("{A,10,LEFT}"),
        )
    }

    @Test
    fun tripleSymbols() {
        assertEquals(FormString("", listOf(TripleSegment(suffix = "", kind = TripleKind.NAME_TARGET))), FormParser.parse("***"))
        assertEquals(FormString("", listOf(TripleSegment(suffix = "", kind = TripleKind.CALLNAME_MASTER))), FormParser.parse("+++"))
        assertEquals(FormString("", listOf(TripleSegment(suffix = "", kind = TripleKind.CALLNAME_PLAYER))), FormParser.parse("==="))
        assertEquals(FormString("", listOf(TripleSegment(suffix = "", kind = TripleKind.NAME_ASSI))), FormParser.parse("///"))
        assertEquals(FormString("", listOf(TripleSegment(suffix = "", kind = TripleKind.CALLNAME_TARGET))), FormParser.parse("$$$"))
    }

    @Test
    fun tripleSymbolNotThreeCharsStaysLiteral() {
        // `**` is two stars, not a triple symbol -> literal text
        assertEquals(FormString("**", emptyList()), FormParser.parse("**"))
    }

    @Test
    fun yenAtConditionalWithRight() {
        assertEquals(
            FormString(
                "",
                listOf(YenAtSegment(suffix = "", cond = "1", left = FormString("yes", emptyList()), right = FormString("no", emptyList()))),
            ),
            FormParser.parse("\\@1?yes#no\\@"),
        )
    }

    @Test
    fun yenAtConditionalWithoutRight() {
        assertEquals(
            FormString(
                "",
                listOf(YenAtSegment(suffix = "", cond = "1", left = FormString("yes", emptyList()), right = null)),
            ),
            FormParser.parse("\\@1?yes\\@"),
        )
    }

    @Test
    fun yenAtWithNestedFormSegments() {
        assertEquals(
            FormString(
                "",
                listOf(
                    YenAtSegment(
                        suffix = "",
                        cond = "1",
                        left = FormString("hello ", listOf(PercentSegment(suffix = "!", expr = "name", width = null, align = Align.RIGHT))),
                        right = FormString("goodbye", emptyList()),
                    )
                ),
            ),
            FormParser.parse("\\@1?hello %name%!#goodbye\\@"),
        )
    }

    @Test
    fun formEscapes() {
        assertEquals(FormString("", emptyList()), FormParser.parse("\\n"))   // escaped line break -> nothing
        assertEquals(FormString("a b", emptyList()), FormParser.parse("a\\sb"))                      // space
        assertEquals(FormString("a　b", emptyList()), FormParser.parse("a\\Sb"))                     // full-width space
        assertEquals(FormString("a\tb", emptyList()), FormParser.parse("a\\tb"))                     // tab
        assertEquals(FormString("a\nb", emptyList()), FormParser.parse("a\\nb"))                     // newline
        assertEquals(FormString("a\\b", emptyList()), FormParser.parse("a\\\\b"))                    // escaped backslash
    }

    @Test
    fun unterminatedPercentThrows() {
        assertFailsWith<IllegalArgumentException> { FormParser.parse("%name") }
    }

    @Test
    fun unterminatedYenAtThrows() {
        assertFailsWith<IllegalArgumentException> { FormParser.parse("\\@1?yes#no") }
    }

    @Test
    fun mixedForm() {
        assertEquals(
            FormString(
                "score: ",
                listOf(
                    BraceSegment(suffix = " / ", expr = "A", width = null, align = Align.RIGHT),
                    PercentSegment(suffix = "", expr = "NAME", width = null, align = Align.RIGHT),
                ),
            ),
            FormParser.parse("score: {A} / %NAME%"),
        )
    }
}
