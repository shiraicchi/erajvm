package erajvm.vm

import java.util.concurrent.TimeUnit.MINUTES
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout

/** JUMP, IF, FOR/NEXT, WHILE, CALL and RETURN (tasks 2.6–2.10). */
@Timeout(value = 1, unit = MINUTES, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class VmControlFlowTest {
    // 1 minute: these run loops and nested calls, the likeliest place a bad
    // branch offset turns into an endless loop.
    private val vm = Vm()

    @Test
    fun jumpMovesTheIpToTheLabel() {
        val builder = FunctionBuilder("TEST")
        val first = builder.cell(0)
        builder.markLabel("START")
        builder.emit(Instruction.Assign(first, builder.const(1L)))
        builder.emit(Instruction.Jump(builder.labelRef("SKIP")))
        builder.emit(Instruction.Assign(first, builder.const(2L)))
        builder.markLabel("SKIP")
        builder.emit(Instruction.Assign(builder.cell(1), builder.const(3L)))

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertEquals(1L, execution.cells[0])
        assertEquals(3L, execution.cells[1])
    }

    @Test
    fun ifFallsThroughWhenTheConditionHolds() {
        val builder = FunctionBuilder("TEST")
        val taken = builder.cell(0)
        builder.emit(Instruction.If(builder.const(1L), builder.labelRef("ELSE")))
        builder.emit(Instruction.Assign(taken, builder.const("then")))
        builder.emit(Instruction.Jump(builder.labelRef("ENDIF")))
        builder.markLabel("ELSE")
        builder.emit(Instruction.Assign(taken, builder.const("else")))
        builder.markLabel("ENDIF")
        builder.emit(Instruction.Assign(builder.cell(1), builder.const(0L)))

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertEquals("then", execution.cells[0])
    }

    @Test
    fun ifJumpsWhenTheConditionFails() {
        val builder = FunctionBuilder("TEST")
        val taken = builder.cell(0)
        builder.emit(Instruction.If(builder.const(0L), builder.labelRef("ELSE")))
        builder.emit(Instruction.Assign(taken, builder.const("then")))
        builder.emit(Instruction.Jump(builder.labelRef("ENDIF")))
        builder.markLabel("ELSE")
        builder.emit(Instruction.Assign(taken, builder.const("else")))
        builder.markLabel("ENDIF")
        builder.emit(Instruction.Assign(builder.cell(1), builder.const(0L)))

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertEquals("else", execution.cells[0])
    }

    @Test
    fun ifAcceptsStringTruth() {
        val builder = FunctionBuilder("TEST")
        val taken = builder.cell(0)
        builder.emit(Instruction.If(builder.const("x"), builder.labelRef("ELSE")))
        builder.emit(Instruction.Assign(taken, builder.const("non-empty")))
        builder.emit(Instruction.Jump(builder.labelRef("ENDIF")))
        builder.markLabel("ELSE")
        builder.emit(Instruction.Assign(taken, builder.const("empty")))
        builder.markLabel("ENDIF")
        builder.emit(Instruction.Assign(builder.cell(1), builder.const(0L)))

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertEquals("non-empty", execution.cells[0])
    }

    @Test
    fun branchingToNoLabelFailsLoudly() {
        val builder = FunctionBuilder("TEST")
        builder.emit(Instruction.If(builder.const(0L), builder.const(1L)))

        val error = assertFailsWith<VmException> { vm.execute(builder.build(), emptyArray()) }

        assertTrue(error.message!!.contains("is not a label"), "message was: ${error.message}")
    }

    @Test
    fun forRunsTheBodyWhileTheCounterIsShortOfTheEnd() {
        val builder = FunctionBuilder("TEST")
        val counter = builder.newCell()
        val endCell = builder.newCell()
        val stepCell = builder.newCell()
        val last = builder.newCell()
        builder.emit(
            Instruction.For(
                counter, builder.const(0L), builder.const(4L), builder.const(1L),
                builder.labelRef("EXIT"), endCell, stepCell,
            ),
        )
        builder.markLabel("BODY")
        builder.emit(Instruction.Assign(last, counter))
        builder.emit(Instruction.Next(counter, endCell, stepCell, builder.labelRef("BODY")))
        builder.markLabel("EXIT")
        builder.emit(Instruction.Assign(builder.newCell(), builder.const(0L)))

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        // The end is exclusive, so the counter's last body value is 3.
        assertEquals(3L, execution.cells[last])
    }

    @Test
    fun forWalksDownWhenTheStepIsNegative() {
        val builder = FunctionBuilder("TEST")
        val counter = builder.newCell()
        val endCell = builder.newCell()
        val stepCell = builder.newCell()
        val last = builder.newCell()
        builder.emit(
            Instruction.For(
                counter, builder.const(2L), builder.const(0L), builder.const(-1L),
                builder.labelRef("EXIT"), endCell, stepCell,
            ),
        )
        builder.markLabel("BODY")
        builder.emit(Instruction.Assign(last, counter))
        builder.emit(Instruction.Next(counter, endCell, stepCell, builder.labelRef("BODY")))
        builder.markLabel("EXIT")
        builder.emit(Instruction.Assign(builder.newCell(), builder.const(0L)))

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertEquals(1L, execution.cells[last])
    }

    @Test
    fun forSkipsTheBodyWhenTheCounterStartsAtTheEnd() {
        val builder = FunctionBuilder("TEST")
        val counter = builder.newCell()
        val endCell = builder.newCell()
        val stepCell = builder.newCell()
        val last = builder.newCell()
        builder.emit(
            Instruction.For(
                counter, builder.const(3L), builder.const(3L), builder.const(1L),
                builder.labelRef("EXIT"), endCell, stepCell,
            ),
        )
        builder.markLabel("BODY")
        builder.emit(Instruction.Assign(last, builder.const(99L)))
        builder.emit(Instruction.Next(counter, endCell, stepCell, builder.labelRef("BODY")))
        builder.markLabel("EXIT")
        builder.emit(Instruction.Assign(builder.newCell(), builder.const(0L)))

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        // The body's assignment never ran, so nothing ever wrote that cell.
        assertNull(execution.cells[last])
    }

    @Test
    fun forStartsAgainFromItsStartWhenTheLineIsReachedAgain() {
        val builder = FunctionBuilder("TEST")
        val last = builder.newCell()

        val firstCounter = builder.newCell()
        val firstEnd = builder.newCell()
        val firstStep = builder.newCell()
        builder.emit(
            Instruction.For(
                firstCounter, builder.const(0L), builder.const(3L), builder.const(1L),
                builder.labelRef("DONE1"), firstEnd, firstStep,
            ),
        )
        builder.markLabel("FIRST")
        builder.emit(Instruction.Assign(last, firstCounter))
        builder.emit(Instruction.Next(firstCounter, firstEnd, firstStep, builder.labelRef("FIRST")))
        builder.markLabel("DONE1")

        val secondCounter = builder.newCell()
        val secondEnd = builder.newCell()
        val secondStep = builder.newCell()
        builder.emit(
            Instruction.For(
                secondCounter, builder.const(0L), builder.const(3L), builder.const(1L),
                builder.labelRef("DONE2"), secondEnd, secondStep,
            ),
        )
        builder.markLabel("SECOND")
        builder.emit(Instruction.Assign(last, secondCounter))
        builder.emit(Instruction.Next(secondCounter, secondEnd, secondStep, builder.labelRef("SECOND")))
        builder.markLabel("DONE2")
        builder.emit(Instruction.Assign(builder.newCell(), builder.const(0L)))

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertEquals(2L, execution.cells[last])
    }

    @Test
    fun whileReTestsAtItsHeadUntilTheConditionFails() {
        val builder = FunctionBuilder("TEST")
        val condition = builder.newCell()
        val last = builder.newCell()
        builder.emit(Instruction.Assign(condition, builder.const(1L)))
        builder.markLabel("WHILE")
        builder.emit(Instruction.While(condition, builder.labelRef("EXIT")))
        builder.emit(Instruction.Assign(last, builder.const(7L)))
        // WEND compiles to a jump back to the head, which re-tests the condition.
        builder.emit(Instruction.Assign(condition, builder.const(0L)))
        builder.emit(Instruction.Jump(builder.labelRef("WHILE")))
        builder.markLabel("EXIT")
        builder.emit(Instruction.Assign(builder.newCell(), builder.const(0L)))

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertEquals(7L, execution.cells[last])
    }

    @Test
    fun whileSkipsTheBodyWhenTheConditionFails() {
        val builder = FunctionBuilder("TEST")
        val condition = builder.newCell()
        val last = builder.newCell()
        builder.emit(Instruction.Assign(condition, builder.const(0L)))
        builder.markLabel("WHILE")
        builder.emit(Instruction.While(condition, builder.labelRef("EXIT")))
        builder.emit(Instruction.Assign(last, builder.const(7L)))
        builder.emit(Instruction.Jump(builder.labelRef("WHILE")))
        builder.markLabel("EXIT")
        builder.emit(Instruction.Assign(builder.newCell(), builder.const(0L)))

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertNull(execution.cells[last])
    }

    @Test
    fun callRunsTheCalleeAndTheCallerResumesAfterItsCall() {
        val callee = FunctionBuilder("CALLEE")
        val caller = FunctionBuilder("CALLER")
        caller.emit(Instruction.Call(caller.const("CALLEE"), caller.cell(1), IntArray(0)))
        caller.emit(Instruction.Assign(caller.cell(0), caller.const(77L)))

        val vmWithTable = Vm(functionTableOf(callee.build()))
        val execution = vmWithTable.executeWithCells(caller.build(), emptyArray())

        assertEquals(77L, execution.cells[0])
    }

    @Test
    fun callBindsItsArgumentsToTheCalleesFirstCells() {
        val callee = FunctionBuilder("CALLEE")
        callee.emit(Instruction.Return(callee.cell(0)))
        val caller = FunctionBuilder("CALLER")
        val arg = caller.const(77L)
        caller.emit(Instruction.Call(caller.const("CALLEE"), caller.cell(0), intArrayOf(arg)))

        val vmWithTable = Vm(functionTableOf(callee.build()))
        val execution = vmWithTable.executeWithCells(caller.build(), emptyArray())

        assertEquals(77L, execution.cells[0])
        assertEquals(77L, execution.lastReturnValue)
    }

    @Test
    fun returnHandsItsValueToTheCallerAndTheCallerCanReturnToo() {
        val callee = FunctionBuilder("CALLEE")
        callee.emit(Instruction.Return(callee.const(7L)))
        val middle = FunctionBuilder("MIDDLE")
        middle.emit(Instruction.Call(middle.const("CALLEE"), middle.cell(1), IntArray(0)))
        middle.emit(Instruction.Assign(middle.cell(0), middle.const(55L)))
        middle.emit(Instruction.Return(middle.const(9L)))
        val caller = FunctionBuilder("CALLER")
        caller.emit(Instruction.Call(caller.const("MIDDLE"), caller.cell(1), IntArray(0)))
        caller.emit(Instruction.Assign(caller.cell(0), caller.const(33L)))
        caller.emit(Instruction.Return(caller.const(99L)))

        val vmWithTable = Vm(functionTableOf(callee.build(), middle.build()))
        val execution = vmWithTable.executeWithCells(caller.build(), emptyArray())

        assertEquals(99L, execution.result)
        assertEquals(33L, execution.cells[0])
        // The callee's 7 went to MIDDLE, whose own 9 went to CALLER.
        assertEquals(9L, execution.lastReturnValue)
    }

    @Test
    fun callLooksTheFunctionUpByTheNameItEvaluates() {
        val callee = FunctionBuilder("CALLEE")
        callee.emit(Instruction.Return(callee.const("done")))
        val caller = FunctionBuilder("CALLER")
        val name = caller.newCell()
        caller.emit(Instruction.Assign(name, caller.const("CALLEE")))
        caller.emit(Instruction.Call(name, caller.cell(0), IntArray(0)))

        val vmWithTable = Vm(functionTableOf(callee.build()))
        val execution = vmWithTable.executeWithCells(caller.build(), emptyArray())

        assertEquals("done", execution.lastReturnValue)
    }

    @Test
    fun callingAMissingFunctionFailsLoudly() {
        val builder = FunctionBuilder("CALLER")
        builder.emit(Instruction.Call(builder.const("MISSING"), builder.cell(0), IntArray(0)))

        val error = assertFailsWith<VmException> { vm.execute(builder.build(), emptyArray()) }

        assertTrue(error.message!!.contains("MISSING"), "message was: ${error.message}")
    }

    @Test
    fun callNamesMustBeStrings() {
        val builder = FunctionBuilder("CALLER")
        builder.emit(Instruction.Call(builder.cell(0), builder.cell(1), IntArray(0)))

        val error = assertFailsWith<VmException> { vm.execute(builder.build(), emptyArray()) }

        assertTrue(error.message!!.contains("string"), "message was: ${error.message}")
    }

    @Test
    fun returnWithoutAValueEndsWithZero() {
        val builder = FunctionBuilder("TEST")
        builder.emit(Instruction.Return(null))

        assertEquals(0L, vm.execute(builder.build(), emptyArray()))
    }

    @Test
    fun aFunctionThatReturnsEndsWithTheReturnedValue() {
        val builder = FunctionBuilder("TEST")
        builder.emit(Instruction.Assign(builder.cell(0), builder.const(1L)))
        builder.emit(Instruction.Return(builder.const(42L)))
        builder.emit(Instruction.Assign(builder.cell(0), builder.const(2L)))

        assertEquals(42L, vm.execute(builder.build(), emptyArray()))
    }

    @Test
    fun jumpingToAnUnknownLabelFailsLoudly() {
        val builder = FunctionBuilder("TEST")
        builder.emit(Instruction.Jump(builder.labelRef("NOWHERE")))

        val error = assertFailsWith<VmException> { vm.execute(builder.build(), emptyArray()) }

        assertTrue(error.message!!.contains("NOWHERE"), "message was: ${error.message}")
    }

    // ---- task 4.3: argument binding (ARG_/LOCAL_ -> frame cells) ----

    @Test
    fun argVariableResolvesToItsArgumentCell() {
        val frame = CallFrame(
            CompiledFunction("F", intArrayOf(), OperandPool(), emptyMap()),
            0, arrayOfNulls<Any>(8), null, arrayOf(10L, 20L),
        )
        assertEquals(0, frame.cellIndexForVariable(resolve("ARG:1")))
        assertEquals(1, frame.cellIndexForVariable(resolve("ARG:2")))
        assertNull(frame.cellIndexForVariable(resolve("ARG:3")))
    }

    @Test
    fun localVariableResolvesToTheCellAfterTheArguments() {
        val frame = CallFrame(
            CompiledFunction("F", intArrayOf(), OperandPool(), emptyMap()),
            0, arrayOfNulls<Any>(8), null, arrayOf(10L, 20L),
        )
        assertEquals(2, frame.cellIndexForVariable(resolve("LOCAL:1")))
        assertEquals(3, frame.cellIndexForVariable(resolve("LOCAL:2")))
        assertNull(frame.cellIndexForVariable(resolve("LOCAL:7")))
    }

    @Test
    fun nonFrameLocalVariableResolvesToNoCell() {
        val frame = CallFrame(
            CompiledFunction("F", intArrayOf(), OperandPool(), emptyMap()),
            0, arrayOfNulls<Any>(4), null, emptyArray(),
        )
        assertNull(frame.cellIndexForVariable(resolve("MONEY")))
        assertNull(frame.cellIndexForVariable(resolve("RESULT:1")))
    }

    @Test
    fun nestedCallsKeepLocalCellsIndependentPerFrame() {
        // B sets its own cell(5) to 20; A sets its own cell(5) to 10, calls B,
        // then returns its own cell(5). B's write must not clobber A's cell(5).
        val b = FunctionBuilder("B")
        b.emit(Instruction.Assign(b.cell(5), b.const(20L)))
        b.emit(Instruction.Return(b.cell(5)))

        val a = FunctionBuilder("A")
        a.emit(Instruction.Assign(a.cell(5), a.cell(0)))
        a.emit(Instruction.Call(a.const("B"), a.cell(6), IntArray(0)))
        a.emit(Instruction.Return(a.cell(5)))

        val vmWithTable = Vm(functionTableOf(b.build(), a.build()))
        val caller = FunctionBuilder("CALLER")
        caller.emit(Instruction.Assign(caller.cell(0), caller.const(10L)))
        caller.emit(Instruction.Call(caller.const("A"), caller.cell(1), intArrayOf(caller.cell(0))))

        assertEquals(10L, vmWithTable.executeWithCells(caller.build(), emptyArray()).lastReturnValue)
    }
}