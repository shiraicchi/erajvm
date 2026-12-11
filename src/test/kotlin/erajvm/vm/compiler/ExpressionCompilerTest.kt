package erajvm.vm.compiler

import erajvm.parser.Operator
import erajvm.parser.SourcePosition
import erajvm.parser.expression.*
import erajvm.vm.FunctionBuilder
import erajvm.vm.FunctionNotFoundException
import erajvm.vm.Instruction
import erajvm.vm.VariableCode
import erajvm.vm.VariableStore
import erajvm.vm.index
import erajvm.vm.Vm
import java.util.concurrent.TimeUnit.SECONDS
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout

/** Unit tests for [ExpressionCompiler] (tasks 4.1–4.10), executed end-to-end through [Vm]. */
@Timeout(value = 60, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ExpressionCompilerTest {

    private val pos = SourcePosition("<test>", 1, 1)
    private val store = VariableStore()
    private val resolver = VariableResolver()
    private val dispatcher = BuiltinFunctionDispatcher()
    private val vm = Vm(store = store)

    private fun compileExecute(ast: ExprAst, targetCell: Int = 0): erajvm.vm.Execution {
        val builder = FunctionBuilder("TEST")
        ExpressionCompiler(store).compile(ast, targetCell, builder, resolver, dispatcher)
        return vm.executeWithCells(builder.build(), emptyArray())
    }

    @Test
    fun integerLiteralEvaluatesToItsValue() {
        val exec = compileExecute(IntLiteral(42L, pos))
        assertEquals(42L, exec.cells[0])
    }

    @Test
    fun stringLiteralEvaluatesToItsValue() {
        val exec = compileExecute(StrLiteral("hello", pos))
        assertEquals("hello", exec.cells[0])
    }

    @Test
    fun readsBuiltInIntegerVariable() {
        store.dataIntegerArray[VariableCode.MONEY.index][0] = 100L
        assertEquals(100L, compileExecute(VarRef("MONEY", pos)).cells[0])
    }

    @Test
    fun readsBuiltInIntegerVariableByLetter() {
        store.dataIntegerArray[VariableCode.A.index][0] = 7L
        assertEquals(7L, compileExecute(VarRef("A", pos)).cells[0])
    }

    @Test
    fun readsBuiltInIntegerVariableImplicitIndexZero() {
        // `FLAG` alone means FLAG:0; bare 1D array reads index 0.
        store.dataIntegerArray[VariableCode.FLAG.index][0] = 55L
        assertEquals(55L, compileExecute(VarRef("FLAG", pos)).cells[0])
    }

    @Test
    fun additionOfLiterals() {
        val exec = compileExecute(
            BinaryOp(IntLiteral(1L, pos), Operator.PLUS, IntLiteral(2L, pos), pos),
        )
        assertEquals(3L, exec.cells[0])
    }

    @Test
    fun stringConcatenation() {
        val exec = compileExecute(
            BinaryOp(StrLiteral("a", pos), Operator.PLUS, StrLiteral("b", pos), pos),
        )
        assertEquals("ab", exec.cells[0])
    }

    @Test
    fun multiplicationOfLiterals() {
        val exec = compileExecute(
            BinaryOp(IntLiteral(4L, pos), Operator.MULT, IntLiteral(3L, pos), pos),
        )
        assertEquals(12L, exec.cells[0])
    }

    @Test
    fun comparisonEqualTrueAndFalse() {
        assertEquals(1L, compileExecute(BinaryOp(IntLiteral(1L, pos), Operator.EQ, IntLiteral(1L, pos), pos)).cells[0])
        assertEquals(0L, compileExecute(BinaryOp(IntLiteral(1L, pos), Operator.EQ, IntLiteral(2L, pos), pos)).cells[0])
    }

    @Test
    fun comparisonLessThanAndGreaterThanOrEqual() {
        assertEquals(1L, compileExecute(BinaryOp(IntLiteral(1L, pos), Operator.LT, IntLiteral(2L, pos), pos)).cells[0])
        assertEquals(0L, compileExecute(BinaryOp(IntLiteral(1L, pos), Operator.LT, IntLiteral(1L, pos), pos)).cells[0])
        assertEquals(1L, compileExecute(BinaryOp(IntLiteral(2L, pos), Operator.GE, IntLiteral(2L, pos), pos)).cells[0])
    }

    @Test
    fun logicalAnd() {
        assertEquals(1L, compileExecute(BinaryOp(IntLiteral(1L, pos), Operator.AND, IntLiteral(1L, pos), pos)).cells[0])
        assertEquals(0L, compileExecute(BinaryOp(IntLiteral(1L, pos), Operator.AND, IntLiteral(0L, pos), pos)).cells[0])
        assertEquals(0L, compileExecute(BinaryOp(IntLiteral(0L, pos), Operator.AND, IntLiteral(1L, pos), pos)).cells[0])
    }

    @Test
    fun logicalOr() {
        assertEquals(1L, compileExecute(BinaryOp(IntLiteral(0L, pos), Operator.OR, IntLiteral(1L, pos), pos)).cells[0])
        assertEquals(0L, compileExecute(BinaryOp(IntLiteral(0L, pos), Operator.OR, IntLiteral(0L, pos), pos)).cells[0])
        assertEquals(1L, compileExecute(BinaryOp(IntLiteral(1L, pos), Operator.OR, IntLiteral(0L, pos), pos)).cells[0])
    }

    @Test
    fun unaryMinus() {
        assertEquals(-5L, compileExecute(UnaryOp(Operator.MINUS, IntLiteral(5L, pos), pos)).cells[0])
    }

    @Test
    fun logicalNot() {
        assertEquals(1L, compileExecute(UnaryOp(Operator.NOT, IntLiteral(0L, pos), pos)).cells[0])
        assertEquals(0L, compileExecute(UnaryOp(Operator.NOT, IntLiteral(7L, pos), pos)).cells[0])
    }

    @Test
    fun bitwiseNot() {
        // 0L.inv() == -1L
        assertEquals(-1L, compileExecute(UnaryOp(Operator.BNOT, IntLiteral(0L, pos), pos)).cells[0])
    }

    @Test
    fun ternaryTakesLeftBranchWhenTruthy() {
        val exec = compileExecute(
            Ternary(IntLiteral(1L, pos), IntLiteral(10L, pos), IntLiteral(20L, pos), pos),
        )
        assertEquals(10L, exec.cells[0])
    }

    @Test
    fun ternaryTakesRightBranchWhenFalsy() {
        val exec = compileExecute(
            Ternary(IntLiteral(0L, pos), IntLiteral(10L, pos), IntLiteral(20L, pos), pos),
        )
        assertEquals(20L, exec.cells[0])
    }

    @Test
    fun nestedArithmetic() {
        // (1 + 2) * 3 == 9
        val inner = BinaryOp(IntLiteral(1L, pos), Operator.PLUS, IntLiteral(2L, pos), pos)
        val exec = compileExecute(BinaryOp(inner, Operator.MULT, IntLiteral(3L, pos), pos))
        assertEquals(9L, exec.cells[0])
    }

    @Test
    fun builtInCallAbs() {
        dispatcher.register(FunctionCode.ABS) { args ->
            abs((args[0] as Number).toLong())
        }
        assertEquals(5L, compileExecute(Call("ABS", listOf(IntLiteral(-5L, pos)), pos)).cells[0])
    }

    @Test
    fun callWithoutRegisteredHandlerThrowsFunctionNotFound() {
        assertFailsWith<FunctionNotFoundException> {
            compileExecute(Call("FOO", emptyList(), pos))
        }
    }

    @Test
    fun arrayRefReadsIndexedVariable() {
        store.dataIntegerArray[VariableCode.FLAG.index][5] = 99L
        val exec = compileExecute(
            ArrayRef("FLAG", listOf(IntLiteral(5L, pos)), pos),
        )
        assertEquals(99L, exec.cells[0])
    }

    @Test
    fun nandComposesAsBitwiseNotOfAnd() {
        // NAND(1, 1) = BNOT(1 and 1) = BNOT(1) = -2
        val exec = compileExecute(
            BinaryOp(IntLiteral(1L, pos), Operator.NAND, IntLiteral(1L, pos), pos),
        )
        assertEquals(-2L, exec.cells[0])
    }

    @Test
    fun norComposesAsBitwiseNotOfOr() {
        // NOR(0, 0) = BNOT(0 or 0) = BNOT(0) = -1
        val exec = compileExecute(
            BinaryOp(IntLiteral(0L, pos), Operator.NOR, IntLiteral(0L, pos), pos),
        )
        assertEquals(-1L, exec.cells[0])
    }

    @Test
    fun unknownVariableThrowsCompileException() {
        assertFailsWith<CompileException> {
            compileExecute(VarRef("NO_SUCH_VARIABLE", pos))
        }
    }

    @Test
    fun roundTripsThroughCodec() {
        // The emitted instruction vector decodes back to the same opcodes.
        val builder = FunctionBuilder("TEST")
        ExpressionCompiler(store).compile(
            BinaryOp(IntLiteral(1L, pos), Operator.PLUS, IntLiteral(2L, pos), pos),
            0, builder, resolver, dispatcher,
        )
        val function = builder.build()
        var offset = 0
        var sawAdd = false
        var sawAssign = false
        while (offset < function.instructions.size) {
            val instr = erajvm.vm.Codec.decode(function.instructions, offset)
            when (instr) {
                is Instruction.Add -> sawAdd = true
                is Instruction.Assign -> sawAssign = true
                else -> {}
            }
            offset += 1 + (function.instructions[offset] and 0xFFFF)
        }
        assertTrue(sawAdd)
        assertTrue(sawAssign)
    }
}
