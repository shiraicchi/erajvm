package erajvm.parser.expression

import erajvm.parser.Lexer
import erajvm.parser.Operator
import erajvm.parser.SourcePosition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ExpressionParserTest {

    private fun p(line: Int, column: Int) = SourcePosition("TEST.ERB", line, column)

    private fun parse(source: String): ExprAst {
        val tokens = Lexer.tokenize(source, "TEST.ERB")
        return ExpressionParser.parse(tokens)
    }

    // ---------- literals ----------

    @Test
    fun intLiteral() {
        assertEquals(IntLiteral(42, p(1, 1)), parse("42"))
    }

    @Test
    fun stringLiteral() {
        assertEquals(StrLiteral("hello", p(1, 1)), parse("\"hello\""))
    }

    // ---------- variables ----------

    @Test
    fun varRef() {
        assertEquals(VarRef("A", p(1, 1)), parse("A"))
    }

    @Test
    fun arrayRef() {
        assertEquals(
            ArrayRef("FLAG", listOf(IntLiteral(0, p(1, 6))), p(1, 1)),
            parse("FLAG:0"),
        )
    }

    @Test
    fun arrayRefMultiDim() {
        assertEquals(
            ArrayRef(
                "DA",
                listOf(IntLiteral(0, p(1, 4)), IntLiteral(1, p(1, 6))),
                p(1, 1),
            ),
            parse("DA:0:1"),
        )
    }

    // ---------- unary ----------

    @Test
    fun unaryMinus() {
        assertEquals(UnaryOp(Operator.MINUS, IntLiteral(2, p(1, 2)), p(1, 1)), parse("-2"))
    }

    @Test
    fun unaryPlusIsNoop() {
        // Emuera's unary `+` returns the operand unchanged.
        assertEquals(IntLiteral(2, p(1, 2)), parse("+2"))
    }

    @Test
    fun unaryNot() {
        assertEquals(UnaryOp(Operator.NOT, IntLiteral(0, p(1, 5)), p(1, 1)), parse("NOT 0"))
    }

    // ---------- binary ----------

    @Test
    fun add() {
        assertEquals(
            BinaryOp(IntLiteral(1, p(1, 1)), Operator.PLUS, IntLiteral(2, p(1, 5)), p(1, 1)),
            parse("1 + 2"),
        )
    }

    @Test
    fun multiplicationBindsTighterThanAddition() {
        assertEquals(
            BinaryOp(
                IntLiteral(1, p(1, 1)),
                Operator.PLUS,
                BinaryOp(IntLiteral(2, p(1, 5)), Operator.MULT, IntLiteral(3, p(1, 9)), p(1, 5)),
                p(1, 1),
            ),
            parse("1 + 2 * 3"),
        )
    }

    @Test
    fun parenthesesOverridePrecedence() {
        assertEquals(
            BinaryOp(
                BinaryOp(IntLiteral(1, p(1, 2)), Operator.PLUS, IntLiteral(2, p(1, 6)), p(1, 2)),
                Operator.MULT,
                IntLiteral(3, p(1, 11)),
                p(1, 2),
            ),
            parse("(1 + 2) * 3"),
        )
    }

    @Test
    fun equalityAndComparison() {
        assertEquals(
            BinaryOp(IntLiteral(1, p(1, 1)), Operator.EQ, IntLiteral(2, p(1, 6)), p(1, 1)),
            parse("1 == 2"),
        )
        assertEquals(
            BinaryOp(IntLiteral(1, p(1, 1)), Operator.LT, IntLiteral(2, p(1, 5)), p(1, 1)),
            parse("1 < 2"),
        )
    }

    @Test
    fun logicalAnd() {
        assertEquals(
            BinaryOp(
                BinaryOp(IntLiteral(1, p(1, 1)), Operator.LT, IntLiteral(2, p(1, 5)), p(1, 1)),
                Operator.AND,
                BinaryOp(IntLiteral(3, p(1, 10)), Operator.GT, IntLiteral(4, p(1, 14)), p(1, 10)),
                p(1, 1),
            ),
            parse("1 < 2 && 3 > 4"),
        )
    }

    @Test
    fun bitwiseOr() {
        assertEquals(
            BinaryOp(IntLiteral(1, p(1, 1)), Operator.BOR, IntLiteral(2, p(1, 5)), p(1, 1)),
            parse("1 | 2"),
        )
    }

    // ---------- ternary ----------

    @Test
    fun ternary() {
        assertEquals(
            Ternary(
                IntLiteral(1, p(1, 1)),
                IntLiteral(2, p(1, 5)),
                IntLiteral(3, p(1, 9)),
                p(1, 1),
            ),
            parse("1 ? 2 # 3"),
        )
    }

    // ---------- calls ----------

    @Test
    fun call() {
        assertEquals(
            Call(
                "F",
                listOf(IntLiteral(1, p(1, 3)), IntLiteral(2, p(1, 6))),
                p(1, 1),
            ),
            parse("F(1, 2)"),
        )
    }

    @Test
    fun callNoArgs() {
        assertEquals(Call("F", emptyList(), p(1, 1)), parse("F()"))
    }

    @Test
    fun callTrailingComma() {
        assertEquals(Call("F", listOf(IntLiteral(1, p(1, 3))), p(1, 1)), parse("F(1,)"))
    }

    // ---------- errors ----------

    @Test
    fun incompleteBinaryOpThrows() {
        assertFailsWith<IllegalArgumentException> { parse("1 +") }
    }

    @Test
    fun unclosedParenThrows() {
        assertFailsWith<IllegalArgumentException> { parse("(1 + 2") }
    }

    @Test
    fun unclosedCallThrows() {
        assertFailsWith<IllegalArgumentException> { parse("F(1") }
    }

    @Test
    fun twoExpressionsThrows() {
        assertFailsWith<IllegalArgumentException> { parse("1 2") }
    }
}
