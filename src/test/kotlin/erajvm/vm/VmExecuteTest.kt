package erajvm.vm

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

/** ASSIGN and the executor's error paths (task 2.5). */
@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class VmExecuteTest {
    // 30 seconds: it runs instructions, but no loop opcodes yet.
    private val vm = Vm()

    @Test
    fun assignStoresTheEvaluatedOperandInTheTargetCell() {
        val builder = FunctionBuilder("TEST")
        val target = builder.cell(0)
        builder.emit(Instruction.Assign(target, builder.const(42L)))

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertEquals(42L, execution.cells[0])
    }

    @Test
    fun aFunctionThatNeverReturnsEndsWithZero() {
        val builder = FunctionBuilder("TEST")
        builder.emit(Instruction.Assign(builder.cell(0), builder.const(1L)))

        assertEquals(0L, vm.execute(builder.build(), emptyArray()))
    }

    @Test
    fun instructionsRunInVectorOrder() {
        val builder = FunctionBuilder("TEST")
        val first = builder.cell(0)
        val second = builder.cell(1)
        builder.emit(Instruction.Assign(first, builder.const(1L)))
        builder.emit(Instruction.Assign(second, builder.const("two")))
        builder.emit(Instruction.Assign(first, builder.const(3L)))

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertEquals(3L, execution.cells[0])
        assertEquals("two", execution.cells[1])
    }

    @Test
    fun aCellNothingWroteReadsAsZero() {
        val builder = FunctionBuilder("TEST")
        builder.emit(Instruction.Assign(builder.cell(1), builder.cell(0)))

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertEquals(0L, execution.cells[1])
    }

    @Test
    fun charaAddAddsACharacterAndReturnsItsNumber() {
        val builder = FunctionBuilder("TEST")
        val target = builder.cell(0)
        builder.emit(Instruction.CharaAdd(intArrayOf(target, builder.const(0L))))
        builder.emit(Instruction.Quit())

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertEquals(0L, execution.cells[0])
    }

    @Test
    fun charaAddNumbersCharactersFromZero() {
        val builder = FunctionBuilder("TEST")
        val target = builder.cell(0)
        builder.emit(Instruction.CharaAdd(intArrayOf(target, builder.const(0L))))
        builder.emit(Instruction.CharaAdd(intArrayOf(target, builder.const(0L))))
        builder.emit(Instruction.Quit())

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertEquals(1L, execution.cells[0])
    }

    @Test
    fun charaDelRemovesACharacter() {
        val builder = FunctionBuilder("TEST")
        val target = builder.cell(0)
        builder.emit(Instruction.CharaAdd(intArrayOf(target, builder.const(0L))))
        builder.emit(Instruction.CharaAdd(intArrayOf(target, builder.const(0L))))
        builder.emit(Instruction.CharaDel(intArrayOf(builder.const(0L))))
        builder.emit(Instruction.Quit())

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertEquals(1L, execution.cells[0])
    }

    @Test
    fun aLabelIsNotAValue() {
        val builder = FunctionBuilder("TEST")
        builder.emit(Instruction.Assign(builder.cell(0), builder.labelRef("LOOP")))

        val error = assertFailsWith<VmException> { vm.execute(builder.build(), emptyArray()) }

        assertTrue(error.message!!.contains("not a value"), "message was: ${error.message}")
    }

    @Test
    fun assignmentTargetsMustBeCells() {
        val builder = FunctionBuilder("TEST")
        builder.emit(Instruction.Assign(builder.const(0), builder.const(1L)))

        val error = assertFailsWith<VmException> { vm.execute(builder.build(), emptyArray()) }

        assertTrue(error.message!!.contains("not a cell"), "message was: ${error.message}")
    }

    @Test
    fun aTruncatedRecordFailsLoudly() {
        val builder = FunctionBuilder("TEST")
        builder.emit(Instruction.Assign(builder.cell(0), builder.const(1L)))
        val function = builder.build()
        val truncated = function.instructions.copyOf(function.instructions.size - 1)

        assertFailsWith<VmException> {
            vm.execute(CompiledFunction(function.name, truncated, function.operands, function.labels), emptyArray())
        }
    }
}