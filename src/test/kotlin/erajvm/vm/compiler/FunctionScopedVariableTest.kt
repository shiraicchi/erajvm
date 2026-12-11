package erajvm.vm.compiler

import erajvm.parser.Lexer
import erajvm.parser.SourcePosition
import erajvm.parser.expression.ArrayRef
import erajvm.parser.expression.ExprAst
import erajvm.parser.expression.ExpressionParser
import erajvm.parser.expression.VarRef
import erajvm.vm.Codec
import erajvm.vm.FunctionBuilder
import erajvm.vm.Instruction
import erajvm.vm.Operand
import erajvm.vm.VariableCode
import erajvm.vm.VariableStore
import erajvm.vm.Vm
import java.util.concurrent.TimeUnit.SECONDS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout

/**
 * Unit tests for Emuera's `VAR@FUNCNAME` name operand (task 2.7), end to end
 * through [ExpressionParser] and [Vm]: `IdentifierDictionary.GetVariableToken`
 * keys each function's `LOCAL`/`LOCALS`/`ARG`/`ARGS` instance by the composite
 * name `LOCAL@function name`, so each function owns its own copy.
 */
@Timeout(value = 60, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class FunctionScopedVariableTest {

    private val pos = SourcePosition("<test>", 1, 1)
    private val store = VariableStore()
    private val resolver = VariableResolver()
    private val dispatcher = BuiltinFunctionDispatcher()
    private val vm = Vm(store = store)

    private fun parse(source: String): ExprAst =
        ExpressionParser.parse(Lexer.tokenize(source, "<test>"))

    private fun compileExecute(source: String, targetCell: Int = 0): erajvm.vm.Execution {
        val builder = FunctionBuilder("TEST")
        ExpressionCompiler(store).compile(parse(source), targetCell, builder, resolver, dispatcher)
        return vm.executeWithCells(builder.build(), emptyArray())
    }

    /** Writes [value] to `code@func:index`, as the statement compiler will. */
    private fun write(code: VariableCode, func: String, index: Long, value: Any) {
        val builder = FunctionBuilder("TEST")
        var nextCell = 0
        fun cell(value: Any): Int {
            val cellIndex = nextCell++
            builder.emit(Instruction.Assign(builder.cell(cellIndex), builder.const(value)))
            return cellIndex
        }
        builder.emit(
            Instruction.StoreVar(
                builder.varRef(code, null, cell(func), cell(index)),
                // StoreVar's value is a pool operand, so a Const is used directly.
                builder.const(value),
            ),
        )
        vm.executeWithCells(builder.build(), emptyArray())
    }

    @Test
    fun scopeOperandIsParsedOffAVariableName() {
        assertEquals(VarRef("LOCAL", pos, scope = "EVENTFIRST"), parse("LOCAL@EVENTFIRST"))
    }

    @Test
    fun scopeOperandIsParsedOffAnArrayReference() {
        // EraSlop's documented cross-function form: `LOCAL@EVENTFIRST:10 = 567`.
        val ast = parse("ARG@FUNC002:10") as ArrayRef
        assertEquals("ARG", ast.name)
        assertEquals("FUNC002", ast.scope)
        assertEquals(1, ast.indices.size)
    }

    @Test
    fun arrayReferenceIndicesComeAfterTheScopeOperand() {
        val ast = parse("LOCAL@EVENTFIRST:10") as ArrayRef
        assertEquals("EVENTFIRST", ast.scope)
        assertEquals(1, ast.indices.size)
    }

    @Test
    fun noScopeOperandLeavesScopeNull() {
        assertNull((parse("FLAG") as VarRef).scope)
        assertNull((parse("LOCAL:10") as ArrayRef).scope)
    }

    @Test
    fun scopedIntegerLocalReadsAndWritesItsOwnInstance() {
        write(VariableCode.LOCAL, "FUNCA", 10L, 42L)
        assertEquals(42L, compileExecute("LOCAL@FUNCA:10").cells[0])
        // Another function's instance of LOCAL is untouched.
        assertEquals(0L, compileExecute("LOCAL@FUNCB:10").cells[0])
    }

    @Test
    fun unscopedIntegerLocalIsSeparateFromEveryScopedInstance() {
        // The bare form still reads the built-in's own slot, which no scoped
        // instance shares.
        write(VariableCode.LOCAL, "FUNCA", 10L, 42L)
        assertEquals(0L, compileExecute("LOCAL:10").cells[0])
    }

    @Test
    fun scopedStringLocalReadsAndWritesItsOwnInstance() {
        write(VariableCode.LOCALS, "FUNCA", 2L, "hi")
        assertEquals("hi", compileExecute("LOCALS@FUNCA:2").cells[0])
        assertEquals("", compileExecute("LOCALS@FUNCB:2").cells[0])
    }

    @Test
    fun scopedArgReadsAndWritesItsOwnInstance() {
        write(VariableCode.ARG, "FUNCA", 0L, 7L)
        assertEquals(7L, compileExecute("ARG@FUNCA:0").cells[0])
        assertEquals(0L, compileExecute("ARG@FUNCB:0").cells[0])
        write(VariableCode.ARGS, "FUNCA", 0L, "arg")
        assertEquals("arg", compileExecute("ARGS@FUNCA:0").cells[0])
    }

    @Test
    fun scopeNamesAreCaseInsensitive() {
        write(VariableCode.LOCAL, "FUNCA", 10L, 5L)
        assertEquals(5L, compileExecute("LOCAL@funca:10").cells[0])
        assertEquals(5L, compileExecute("local@FUNCA:10").cells[0])
    }

    @Test
    fun scopedLocalsPersistAcrossCalls() {
        // Emuera: locals are "not initialized when a function is called".
        write(VariableCode.LOCAL, "FUNCA", 10L, 9L)
        assertEquals(9L, compileExecute("LOCAL@FUNCA:10").cells[0])
        assertEquals(9L, compileExecute("LOCAL@FUNCA:10").cells[0])
    }

    @Test
    fun aScopeOnAGlobalVariableIsAnError() {
        // Emuera's `UsedAtForGlobalVar`: only locals take a function name.
        val e = assertFailsWith<CompileException> { compileExecute("FLAG@FUNCA") }
        assertEquals(
            "FLAG@FUNCA: only LOCAL, LOCALS, ARG and ARGS take a function name",
            e.message,
        )
    }

    @Test
    fun aScopeOnACharacterDataVariableIsAnError() {
        assertFailsWith<CompileException> { compileExecute("ABL@FUNCA:0") }
    }

    @Test
    fun aScopeOnAnUnknownVariableIsAnError() {
        assertFailsWith<CompileException> { compileExecute("NO_SUCH_VAR@FUNCA") }
    }

    @Test
    fun theEnclosingFunctionScopesABareLocalReference() {
        // The `subKey` Emuera falls back to: `line.ParentLabelLine.LabelName`.
        val context = ResolveContext(store, enclosingFunction = "FUNCA")
        assertEquals("FUNCA", resolver.resolve("LOCAL", context).scope)
        assertEquals("FUNCA", resolver.resolve("ARGS", context).scope)
    }

    @Test
    fun anExplicitScopeOverridesTheEnclosingFunction() {
        val context = ResolveContext(store, enclosingFunction = "FUNCA")
        assertEquals("FUNCB", resolver.resolve("LOCAL", context, scope = "FUNCB").scope)
    }

    @Test
    fun aBareLocalOutsideAnyFunctionKeepsTheBuiltInSlot() {
        assertNull(resolver.resolve("LOCAL", ResolveContext(store)).scope)
        assertNull(resolver.resolve("ARGS", ResolveContext(store)).scope)
    }

    @Test
    fun scopedLocalsRoundTripThroughTheCodec() {
        val builder = FunctionBuilder("TEST")
        ExpressionCompiler(store).compile(parse("LOCAL@FUNCA:10"), 0, builder, resolver, dispatcher)
        val function = builder.build()
        var sawScopedLoad = false
        var offset = 0
        while (offset < function.instructions.size) {
            when (val instr = Codec.decode(function.instructions, offset)) {
                is Instruction.LoadVar -> {
                    val ref = function.operands[instr.varRef]
                    if (ref is Operand.VarRef && ref.scopeCell != null) sawScopedLoad = true
                }
                else -> {}
            }
            offset += 1 + (function.instructions[offset] and 0xFFFF)
        }
        assertTrue(sawScopedLoad, "no LoadVar carried a scope operand through the codec")
    }
}