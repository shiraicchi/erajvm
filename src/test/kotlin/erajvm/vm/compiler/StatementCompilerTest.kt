package erajvm.vm.compiler

import erajvm.parser.Lexer
import erajvm.parser.logicallines.LogicalLineParser
import erajvm.vm.Codec
import erajvm.vm.CompiledFunction
import erajvm.vm.ConsoleOutput
import erajvm.vm.ConsoleWrite
import erajvm.vm.FunctionTable
import erajvm.vm.Instruction
import erajvm.vm.InputProvider
import erajvm.vm.SaveRead
import erajvm.vm.SaveWrite
import erajvm.vm.VariableCode
import erajvm.vm.VariableStore
import erajvm.vm.Vm
import erajvm.vm.index
import erajvm.vm.VmException
import java.util.concurrent.TimeUnit.SECONDS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout

/**
 * Unit tests for [StatementCompiler] (tasks 5.1–5.25), executed end to end
 * through [Vm]: a small program of logical lines is compiled into one
 * [CompiledFunction] and run, and the instruction vector is round-tripped
 * through [Codec] (task 5.26).
 */
@Timeout(value = 60, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class StatementCompilerTest {

    private val store = VariableStore()
    private val resolver = VariableResolver()
    private val dispatcher = BuiltinFunctionDispatcher()

    private fun compile(source: String, name: String = "TEST"): CompiledFunction {
        val lines = LogicalLineParser().parse(Lexer.tokenize(source, "<test>"))
        val builder = erajvm.vm.FunctionBuilder(name)
        StatementCompiler(name, store).compileAll(
            lines, builder, resolver, dispatcher, ExpressionCompiler(store, enclosingFunction = name),
        )
        return builder.build()
    }

    private fun run(
        source: String,
        functions: FunctionTable = FunctionTable { null },
        console: ConsoleOutput = ConsoleOutput { _, _ -> },
        save: SaveWrite = SaveWrite { _, _ -> },
        load: SaveRead = SaveRead { null },
        input: InputProvider = InputProvider { null },
    ): erajvm.vm.Execution =
        Vm(functions, console, save, load, input, store).executeWithCells(compile(source), emptyArray())

    private fun intValue(code: VariableCode, index: Int = 0): Long =
        store.dataIntegerArray[code.index][index]

    // ------------------------------------------------------------ assignment

    @Test
    fun bareAssignmentStoresTheRightHandValue() {
        run("A = 5")
        assertEquals(5L, intValue(VariableCode.A))
    }

    @Test
    fun assignmentEvaluatesTheRightHandExpression() {
        run("A = 3\nB = A * 2 + 1")
        assertEquals(7L, intValue(VariableCode.B))
    }

    @Test
    fun arrayElementAssignment() {
        run("FLAG:3 = 9")
        assertEquals(9L, intValue(VariableCode.FLAG, 3))
    }

    @Test
    fun stringAssignment() {
        run("STR:0 = \"abc\"")
        assertEquals("abc", store.dataStringArray[VariableCode.STR.index][0])
    }

    @Test
    fun compoundAssignmentAddsToTheVariable() {
        run("A = 10\nA += 5\nA -= 3\nA *= 2")
        assertEquals(24L, intValue(VariableCode.A))
    }

    @Test
    fun incrementAndDecrementStatements() {
        run("A = 1\nA ++\nA ++\nA --")
        assertEquals(2L, intValue(VariableCode.A))
    }

    @Test
    fun setKeywordFormAssigns() {
        run("SET A, 7")
        assertEquals(7L, intValue(VariableCode.A))
    }

    @Test
    fun localVariableAssignmentInsideAFunctionScope() {
        run("LOCAL:2 = 9")
        assertEquals(9L, store.scopedIntegerArray("LOCAL@TEST")[2])
    }

    // ------------------------------------------------------- if / else / endif

    @Test
    fun ifTakesTheBodyWhenTrue() {
        run("A = 0\nIF 1 == 1\nA = 1\nENDIF")
        assertEquals(1L, intValue(VariableCode.A))
    }

    @Test
    fun ifSkipsTheBodyWhenFalse() {
        run("A = 0\nIF 1 == 2\nA = 1\nENDIF")
        assertEquals(0L, intValue(VariableCode.A))
    }

    @Test
    fun elseBranchRunsWhenTheConditionIsFalse() {
        run("A = 0\nIF 1 == 2\nA = 1\nELSE\nA = 2\nENDIF")
        assertEquals(2L, intValue(VariableCode.A))
    }

    @Test
    fun elseifChainPicksTheFirstTrueBranch() {
        run(
            "A = 0\n" +
                "IF A == 1\nA = 10\n" +
                "ELSEIF A == 0\nA = 20\n" +
                "ELSE\nA = 30\n" +
                "ENDIF",
        )
        assertEquals(20L, intValue(VariableCode.A))
    }

    @Test
    fun nestedIfsKeepTheirBranchesApart() {
        run(
            "A = 0\n" +
                "IF 1 == 1\n" +
                "IF 1 == 2\nA = 1\nELSE\nA = 2\nENDIF\n" +
                "ENDIF",
        )
        assertEquals(2L, intValue(VariableCode.A))
    }

    // ---------------------------------------------------------------- loops

    @Test
    fun forLoopStepsTheVariableThroughTheRange() {
        run("A = 0\nFOR I, 1, 4\nA = A + I\nNEXT")
        assertEquals(1L + 2L + 3L, intValue(VariableCode.A))
        assertEquals(3L, intValue(VariableCode.I))
    }

    @Test
    fun forLoopWithNegativeStepCountsDown() {
        run("A = 0\nFOR I, 10, 0, -3\nA = A + 1\nNEXT")
        assertEquals(4L, intValue(VariableCode.A))
    }

    @Test
    fun forLoopWithZeroStepNeverEntersTheBody() {
        run("A = 0\nFOR I, 1, 10, 0\nA = 1\nNEXT")
        assertEquals(0L, intValue(VariableCode.A))
    }

    @Test
    fun forLoopWhoseStartReachesTheEndIsSkipped() {
        run("A = 0\nFOR I, 5, 5\nA = 1\nNEXT")
        assertEquals(0L, intValue(VariableCode.A))
    }

    @Test
    fun nestedForLoops() {
        run(
            "A = 0\n" +
                "FOR I, 0, 2\n" +
                "FOR J, 0, 2\n" +
                "A = A + 1\n" +
                "NEXT\n" +
                "NEXT",
        )
        assertEquals(4L, intValue(VariableCode.A))
    }

    @Test
    fun whileLoopRunsUntilTheConditionFails() {
        run("A = 0\nWHILE A < 4\nA = A + 1\nWEND")
        assertEquals(4L, intValue(VariableCode.A))
    }

    @Test
    fun repeatLoopCountsZeroUp() {
        run("A = 0\nREPEAT 4\nA = A + COUNT\nREND")
        assertEquals(0L + 1L + 2L + 3L, intValue(VariableCode.A))
        assertEquals(3L, intValue(VariableCode.COUNT))
    }

    // ------------------------------------------------------------------ goto

    @Test
    fun gotoJumpsToADollarLabel() {
        run("A = 0\nGOTO SKIP\nA = 1\n\$SKIP\nA = A + 10")
        assertEquals(10L, intValue(VariableCode.A))
    }

    // ------------------------------------------------------------ call/return

    @Test
    fun callStoresTheCalleeReturnInResult() {
        val callee = compile("RETURN 42", name = "RET42")
        val exec = run(
            "CALL RET42\nA = RESULT",
            functions = FunctionTable { name -> if (name == "RET42") callee else null },
        )
        assertEquals(42L, intValue(VariableCode.RESULT))
        assertEquals(42L, intValue(VariableCode.A))
        assertEquals(42L, exec.lastReturnValue)
    }

    @Test
    fun returnWithoutAValueYieldsZero() {
        val callee = compile("RETURN", name = "RETNOTHING")
        run("CALL RETNOTHING", functions = FunctionTable { name -> if (name == "RETNOTHING") callee else null })
        assertEquals(0L, intValue(VariableCode.RESULT))
    }

    @Test
    fun tryCatchRunsTheHandlerWhenTheCallIsMissing() {
        run(
            "LOCAL = 0\nTRY\nCALL NO_SUCH_FUNCTION\nCATCH\nLOCAL = 2\nENDCATCH",
        )
        assertEquals(2L, store.scopedIntegerArray("LOCAL@TEST")[0])
    }

    @Test
    fun tryCatchSkipsTheHandlerWhenTheCallSucceeds() {
        val callee = compile("RETURN 1", name = "OKFUNC")
        run(
            "LOCAL = 0\nTRY\nCALL OKFUNC\nCATCH\nLOCAL = 2\nENDCATCH",
            functions = FunctionTable { name -> if (name == "OKFUNC") callee else null },
        )
        assertEquals(0L, store.scopedIntegerArray("LOCAL@TEST")[0])
    }

    // ----------------------------------------------------------------- print

    @Test
    fun printEvaluatesItsArgumentsToTheConsole() {
        val writes = ArrayList<Pair<ConsoleWrite, List<String>>>()
        run(
            "A = 42\nPRINT \"A=\", A",
            console = ConsoleOutput { kind, values -> writes.add(kind to values.map { it.toString() }) },
        )
        assertEquals(listOf(ConsoleWrite.PLAIN to listOf("A=", "42")), writes.toList())
    }

    @Test
    fun printlAppendsANewline() {
        val writes = ArrayList<List<String>>()
        run(
            "PRINTL \"done\"",
            console = ConsoleOutput { _, values -> writes.add(values.map { it.toString() }) },
        )
        assertEquals(listOf(listOf("done", "\n")), writes.toList())
    }

    @Test
    fun printvAndPrints() {
        val writes = ArrayList<List<String>>()
        run(
            "A = 7\nSTR:0 = \"s\"\nPRINTV A\nPRINTS STR:0",
            console = ConsoleOutput { _, values -> writes.add(values.map { it.toString() }) },
        )
        assertEquals(listOf(listOf("7"), listOf("s")), writes.toList())
    }

    @Test
    fun printformInterpolatesPercentExpressions() {
        val writes = ArrayList<List<String>>()
        run(
            "A = 5\nPRINTFORM `value:%A%!`",
            console = ConsoleOutput { _, values -> writes.add(values.map { it.toString() }) },
        )
        assertEquals(listOf(listOf("value:5!")), writes.toList())
    }

    @Test
    fun printbuttonCarriesLabelAndValue() {
        val writes = ArrayList<Pair<ConsoleWrite, List<String>>>()
        run(
            "A = 3\nPRINTBUTTON \"Pick\", A",
            console = ConsoleOutput { kind, values -> writes.add(kind to values.map { it.toString() }) },
        )
        assertEquals(listOf(ConsoleWrite.BUTTON to listOf("Pick", "3")), writes.toList())
    }

    @Test
    fun htmlPrintCarriesTheText() {
        val writes = ArrayList<Pair<ConsoleWrite, List<String>>>()
        run(
            "HTML_PRINT `<b>x</b>`",
            console = ConsoleOutput { kind, values -> writes.add(kind to values.map { it.toString() }) },
        )
        assertEquals(listOf(ConsoleWrite.HTML to listOf("<b>x</b>")), writes.toList())
    }

    @Test
    fun formConditionalPicksTheLeftBranchWhenTrue() {
        val writes = ArrayList<List<String>>()
        run(
            "PRINTFORM `\\@1?yes#no\\@`",
            console = ConsoleOutput { _, values -> writes.add(values.map { it.toString() }) },
        )
        assertEquals(listOf(listOf("yes")), writes.toList())
    }

    // ----------------------------------------------------------- save / load

    @Test
    fun saveDataHandsFileNameAndValuesToTheWriter() {
        var savedName: String? = null
        var savedValues: List<Any>? = null
        run(
            "A = 7\nSAVEDATA \"slot1\", A, 42",
            save = SaveWrite { fileName, values ->
                savedName = fileName
                savedValues = values.toList()
            },
        )
        assertEquals("slot1", savedName)
        assertEquals(listOf<Any>(7L, 42L), savedValues)
    }

    @Test
    fun loadDataStoresThePacketIntoTheTarget() {
        run("LOADDATA \"slot1\", A", load = SaveRead { arrayOf<Any>(9L) })
        assertEquals(9L, intValue(VariableCode.A))
    }

    @Test
    fun loadDataWithoutSavedDataFailsAtRuntime() {
        assertFailsWith<VmException> { run("LOADDATA \"slot1\", A", load = SaveRead { null }) }
    }

    @Test
    fun getTimePacksATimestampIntoResult() {
        run("GETTIME")
        val stamp = intValue(VariableCode.RESULT)
        assertTrue(stamp > 20200101000000000L, "expected a packed timestamp, got $stamp")
    }

    // ----------------------------------------------------------------- input

    @Test
    fun inputStoresTheAnswerInResult() {
        run("INPUT", input = InputProvider { 42L })
        assertEquals(42L, intValue(VariableCode.RESULT))
    }

    @Test
    fun inputsStoresTheAnswerInResults() {
        run("INPUTS", input = InputProvider { "text" })
        assertEquals("text", store.dataStringArray[VariableCode.RESULTS.index][0])
    }

    @Test
    fun tinputCarriesTheTimeout() {
        var seenTimeout = Float.NaN
        run(
            "TINPUT 5",
            input = InputProvider { request ->
                seenTimeout = request.timeoutSeconds
                1L
            },
        )
        assertEquals(5f, seenTimeout)
        assertEquals(1L, intValue(VariableCode.RESULT))
    }

    @Test
    fun oneinputAndMenuinputTargetResult() {
        run("ONEINPUT", input = InputProvider { 7L })
        assertEquals(7L, intValue(VariableCode.RESULT))
        run("MENUINPUT", input = InputProvider { 2L })
        assertEquals(2L, intValue(VariableCode.RESULT))
    }

    @Test
    fun numinputCarriesTheBounds() {
        var seenMin = Long.MIN_VALUE
        var seenMax = Long.MAX_VALUE
        run(
            "NUMINPUT 1, 10",
            input = InputProvider { request ->
                seenMin = request.min
                seenMax = request.max
                5L
            },
        )
        assertEquals(1L, seenMin)
        assertEquals(10L, seenMax)
        assertEquals(5L, intValue(VariableCode.RESULT))
    }

    // ----------------------------------------------------------------- chara

    @Test
    fun addcharaAddsOneCharacterPerArgument() {
        run("ADDCHARA 0, 3")
        assertEquals(2, store.characters.size)
    }

    @Test
    fun delcharaRemovesTheCharacter() {
        run("ADDCHARA 0\nDELCHARA 0")
        assertEquals(0, store.characters.size)
    }

    // ------------------------------------------------------------------ quit

    @Test
    fun quitSignalsTheExecution() {
        val exec = run("A = 1\nQUIT\nA = 2")
        assertEquals(true, exec.quit)
        assertEquals(1L, intValue(VariableCode.A))
    }

    // ---------------------------------------------------------------- errors

    @Test
    fun unknownCommandFailsAtCompileTime() {
        assertFailsWith<CompileException> { compile("NO_SUCH_CMD 1") }
    }

    @Test
    fun mismatchedBlocksFailAtCompileTime() {
        assertFailsWith<CompileException> { compile("ENDIF") }
        assertFailsWith<CompileException> { compile("NEXT") }
        assertFailsWith<CompileException> { compile("WEND") }
        assertFailsWith<CompileException> { compile("ENDCATCH") }
    }

    @Test
    fun unclosedBlocksFailAtCompileTime() {
        assertFailsWith<CompileException> { compile("IF 1 == 1\nA = 1") }
        assertFailsWith<CompileException> { compile("FOR I, 0, 2\nA = 1") }
    }

    @Test
    fun elseifAfterElseFailsAtCompileTime() {
        assertFailsWith<CompileException> {
            compile("IF 1 == 1\nA = 1\nELSE\nA = 2\nELSEIF 1 == 1\nA = 3\nENDIF")
        }
    }

    @Test
    fun nextWithTheWrongNameFailsAtCompileTime() {
        assertFailsWith<CompileException> { compile("FOR I, 0, 2\nNEXT J") }
    }

    @Test
    fun argumentErrorsAreWrappedAsCompileExceptions() {
        assertFailsWith<CompileException> { compile("SET 5, 1") }
    }

    // --------------------------------------------------------- codec (5.26)

    @Test
    fun roundTripsThroughTheCodec() {
        val source = """
            A = 0
            IF A == 0
            A = 1
            ELSE
            A = 2
            ENDIF
            FOR I, 0, 2
            A = A + 1
            NEXT
            WHILE A < 100
            A = A + 1
            WEND
            TRY
            CALL NOPE
            CATCH
            PRINT "caught"
            ENDCATCH
            GOTO DONE
            ${'$'}DONE
            RETURN A
        """.trimIndent()
        val function = compile(source)

        val seen = HashSet<Class<*>>()
        var offset = 0
        while (offset < function.instructions.size) {
            val instr = Codec.decode(function.instructions, offset)
            seen.add(instr::class.java)
            // Every LabelRef the instruction carries must resolve.
            for (operand in operandPoolOperands(function, instr)) {
                if (operand is erajvm.vm.Operand.LabelRef) {
                    assertTrue(function.labels.containsKey(operand.name), "unresolved label ${operand.name}")
                }
            }
            offset += 1 + (function.instructions[offset] and 0xFFFF)
        }
        for (expected in listOf(
            Instruction.StoreVar::class.java, Instruction.LoadVar::class.java, Instruction.Add::class.java,
            Instruction.If::class.java, Instruction.Jump::class.java, Instruction.For::class.java,
            Instruction.Next::class.java, Instruction.While::class.java, Instruction.Try::class.java,
            Instruction.Catch::class.java, Instruction.Print::class.java, Instruction.Call::class.java,
            Instruction.Return::class.java, Instruction.Assign::class.java,
        )) {
            assertTrue(expected in seen, "expected a ${expected.simpleName} record in the vector")
        }
    }

    /** The operands an instruction references, via the function's pool. */
    private fun operandPoolOperands(function: CompiledFunction, instr: Instruction): List<erajvm.vm.Operand> {
        val pool = function.operands
        fun op(i: Int): erajvm.vm.Operand = pool[i]
        return when (instr) {
            is Instruction.If -> listOf(op(instr.condition), op(instr.elseLabel))
            is Instruction.While -> listOf(op(instr.condition), op(instr.exitLabel))
            is Instruction.For -> listOf(
                op(instr.exitLabel),
            )
            is Instruction.Next -> listOf(op(instr.bodyLabel))
            is Instruction.Try -> listOf(op(instr.catchLabel), op(instr.endLabel))
            is Instruction.Jump -> listOf(op(instr.label))
            else -> emptyList()
        }
    }
}
