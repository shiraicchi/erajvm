package erajvm.vm

import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class VmInputTest {

    @Test
    fun inputStoresProviderResultInTargetCell() {
        val provider = InputProvider { _ -> "hello from input" }
        val vm = Vm(input = provider)

        val builder = FunctionBuilder("TEST")
        val target = builder.cell(0)
        val prompt = builder.const("Enter name: ")
        builder.emit(Instruction.Input(target, prompt))
        builder.emit(Instruction.Quit())

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertEquals("hello from input", execution.cells[0])
    }

    @Test
    fun tinputStoresProviderResultInTargetCell() {
        val provider = InputProvider { _ -> "timed result" }
        val vm = Vm(input = provider)

        val builder = FunctionBuilder("TEST")
        val target = builder.cell(0)
        val prompt = builder.const("Hurry: ")
        val timeout = builder.const(5f)
        builder.emit(Instruction.TInput(target, prompt, timeout))
        builder.emit(Instruction.Quit())

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertEquals("timed result", execution.cells[0])
    }

    @Test
    fun oneInputStoresProviderResultInTargetCell() {
        val provider = InputProvider { _ -> 42 }
        val vm = Vm(input = provider)

        val builder = FunctionBuilder("TEST")
        val target = builder.cell(0)
        builder.emit(Instruction.OneInput(target))
        builder.emit(Instruction.Quit())

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertEquals(42, execution.cells[0])
    }

    @Test
    fun numInputStoresProviderResultInTargetCell() {
        val provider = InputProvider { _ -> 100L }
        val vm = Vm(input = provider)

        val builder = FunctionBuilder("TEST")
        val target = builder.cell(0)
        val min = builder.const(0L)
        val max = builder.const(1000L)
        builder.emit(Instruction.NumInput(target, min, max))
        builder.emit(Instruction.Quit())

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertEquals(100L, execution.cells[0])
    }

    @Test
    fun nullProviderResultStoresNull() {
        val provider = InputProvider { null }
        val vm = Vm(input = provider)

        val builder = FunctionBuilder("TEST")
        val target = builder.cell(0)
        val prompt = builder.const("x")
        builder.emit(Instruction.Input(target, prompt))
        builder.emit(Instruction.Quit())

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertEquals(null, execution.cells[0])
    }
}
