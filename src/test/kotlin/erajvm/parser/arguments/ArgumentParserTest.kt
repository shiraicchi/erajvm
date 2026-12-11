package erajvm.parser.arguments

import erajvm.parser.IdentToken
import erajvm.parser.IntToken
import erajvm.parser.LabelToken
import erajvm.parser.Operator
import erajvm.parser.OperatorToken
import erajvm.parser.SourcePosition
import erajvm.parser.StrToken
import erajvm.parser.SymbolToken
import erajvm.parser.Token
import erajvm.parser.expression.BinaryOp
import erajvm.parser.expression.IntLiteral
import erajvm.parser.expression.VarRef
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ArgumentParserTest {

    private fun p(line: Int, column: Int) = SourcePosition("TEST.ERB", line, column)

    private fun ident(name: String, line: Int, col: Int) = IdentToken(name, p(line, col))
    private fun int(v: Long, line: Int, col: Int) = IntToken(v, p(line, col))
    private fun op(o: Operator, line: Int, col: Int) = OperatorToken(o, p(line, col))
    private fun sym(ch: Char, line: Int, col: Int) = SymbolToken(ch, p(line, col))
    private fun str(v: String, line: Int, col: Int) = StrToken(v, p(line, col))
    private fun label(name: String, line: Int, col: Int) = LabelToken(name, p(line, col))

    private fun parse(command: String, vararg tokens: Token): List<Argument> {
        return ArgumentParser().parse(command, tokens.toList())
    }

    // ---------- basic commands ----------

    @Test
    fun printWithExpression() {
        val args = parse("PRINT", int(1, 1, 1), op(Operator.PLUS, 1, 3), int(2, 1, 5))
        assertEquals(1, args.size)
        assertIs<ExpressionArgument>(args[0])
    }

    @Test
    fun printlNoArgs() {
        // `PRINTL` takes any number of expressions; alone it takes none.
        val args = parse("PRINTL")
        assertEquals(0, args.size)
    }

    @Test
    fun inputTakesOptionalDefaultExpressions() {
        // Emuera's INPUT(defaultValue, canClick, allowSkip) — the result goes
        // to RESULT, so the arguments are expressions, not a target variable.
        val args = parse("INPUT", int(5, 1, 1))
        assertEquals(1, args.size)
        assertIs<ExpressionArgument>(args[0])
    }

    @Test
    fun inputsTakesOptionalDefaultExpressions() {
        val args = parse("INPUTS", int(5, 1, 1))
        assertEquals(1, args.size)
        assertIs<ExpressionArgument>(args[0])
    }

    @Test
    fun gotoLabel() {
        val args = parse("GOTO", label("@START", 1, 1))
        assertEquals(1, args.size)
        val a = assertIs<LabelArgument>(args[0])
        assertEquals("@START", a.name)
    }

    @Test
    fun callFunction() {
        val args = parse(
            "CALL",
            ident("F", 1, 1), sym('(', 1, 2),
            int(1, 1, 3), sym(',', 1, 5), int(2, 1, 7), sym(')', 1, 9),
        )
        assertEquals(1, args.size)
        val f = assertIs<FunctionArgument>(args[0])
        assertEquals("F", f.name)
        assertEquals(2, f.args.size)
    }

    // ---------- SET: variable + expression ----------

    @Test
    fun setVariableAndExpression() {
        val args = parse(
            "SET",
            ident("A", 1, 1), sym(',', 1, 3),
            int(1, 1, 5), op(Operator.PLUS, 1, 7), int(2, 1, 9),
        )
        assertEquals(2, args.size)
        assertIs<VariableArgument>(args[0])
        assertIs<ExpressionArgument>(args[1])
    }

    // ---------- WAIT: nullable int ----------

    @Test
    fun waitNoArgsDefaultsToZero() {
        val args = parse("WAIT")
        assertEquals(1, args.size)
        val a = assertIs<IntArgument>(args[0])
        assertEquals(0L, a.value)
    }

    @Test
    fun waitWithInt() {
        val args = parse("WAIT", int(5, 1, 1))
        assertEquals(1, args.size)
        val a = assertIs<IntArgument>(args[0])
        assertEquals(5L, a.value)
    }

    // ---------- BAR: three expressions ----------

    @Test
    fun barThreeExpressions() {
        val args = parse(
            "BAR",
            int(1, 1, 1), sym(',', 1, 3),
            int(2, 1, 5), sym(',', 1, 7),
            int(3, 1, 9),
        )
        assertEquals(3, args.size)
        args.forEach { assertIs<ExpressionArgument>(it) }
    }

    // ---------- FOR: var + ints + optional ----------

    @Test
    fun forAllArgs() {
        val args = parse(
            "FOR",
            ident("I", 1, 1), sym(',', 1, 3),
            int(1, 1, 5), sym(',', 1, 7),
            int(10, 1, 9), sym(',', 1, 12),
            int(1, 1, 14),
        )
        assertEquals(4, args.size)
    }

    @Test
    fun forStepDefaultsToZero() {
        val args = parse(
            "FOR",
            ident("I", 1, 1), sym(',', 1, 3),
            int(1, 1, 5), sym(',', 1, 7),
            int(10, 1, 9),
        )
        assertEquals(4, args.size)
        val step = assertIs<IntArgument>(args[3])
        assertEquals(0L, step.value)
    }

    // ---------- errors ----------

    @Test
    fun unknownCommandThrows() {
        assertFailsWith<IllegalArgumentException> { parse("NOPE", int(1, 1, 1)) }
    }

    @Test
    fun missingRequiredArgThrows() {
        // TINPUT's timeout is required; INPUT's arguments are all optional.
        assertFailsWith<IllegalArgumentException> { parse("TINPUT") }
    }

    @Test
    fun gotoNeedsLabelNotInt() {
        assertFailsWith<IllegalArgumentException> { parse("GOTO", int(1, 1, 1)) }
    }

    // ---------- ExpressionArgument contents ----------

    @Test
    fun printStoresBinaryOp() {
        val args = parse("PRINT", int(1, 1, 1), op(Operator.PLUS, 1, 3), int(2, 1, 5))
        val ea = assertIs<ExpressionArgument>(args[0])
        val bin = assertIs<BinaryOp>(ea.term!!)
        assertEquals(Operator.PLUS, bin.op)
        assertIs<IntLiteral>(bin.left)
        assertIs<IntLiteral>(bin.right)
    }

    @Test
    fun printStoresVarRef() {
        val args = parse("PRINT", ident("A", 1, 1))
        val ea = assertIs<ExpressionArgument>(args[0])
        assertIs<VarRef>(ea.term!!)
    }
}
