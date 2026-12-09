package erajvm.vm

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

/** [FunctionBuilder] label/cell/record bookkeeping (task 2.2). */
@Timeout(value = 10, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class CompiledFunctionBuilderTest {
    // 10 seconds: pure bookkeeping, no execution.
    @Test
    fun labelsMapToWordOffsets() {
        val builder = FunctionBuilder("TEST")
        builder.markLabel("START")
        builder.emit(Instruction.Assign(builder.cell(0), builder.const(1L)))
        builder.markLabel("NEXT")
        builder.emit(Instruction.Quit())

        val function = builder.build()

        assertEquals(0, function.labels["START"])
        assertEquals(3, function.labels["NEXT"])
    }

    @Test
    fun cellCountFollowsTheHighestCellUsed() {
        val builder = FunctionBuilder("TEST")
        builder.emit(Instruction.Assign(builder.cell(3), builder.const(1L)))

        assertEquals(4, builder.build().operands.cellCount)
    }

    @Test
    fun instructionsAreTheEncodedRecordsBackToBack() {
        val builder = FunctionBuilder("TEST")
        val target = builder.cell(0)
        val value = builder.const(42L)
        builder.emit(Instruction.Assign(target, value))
        builder.emit(Instruction.Quit())

        val function = builder.build()
        val expected = Codec.encode(Instruction.Assign(target, value)) +
            Codec.encode(Instruction.Quit())

        assertContentEquals(expected, function.instructions)
        assertEquals("TEST", function.name)
    }

    @Test
    fun emitReturnsTheRecordsWordOffset() {
        val builder = FunctionBuilder("TEST")
        val first = builder.emit(Instruction.Assign(builder.cell(0), builder.const(1L)))
        val second = builder.emit(Instruction.Quit())

        assertEquals(0, first)
        assertEquals(3, second)
    }
}