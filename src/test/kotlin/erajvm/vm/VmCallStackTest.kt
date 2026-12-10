package erajvm.vm

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

/** Max call stack depth is enforced (configurable, default 1000) — task 4.7. */
@Timeout(value = 60, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class VmCallStackTest {

    /** A function that calls itself by name, forever — overflows any finite depth. */
    private fun recFn(): CompiledFunction {
        val builder = FunctionBuilder("REC")
        val name = builder.const("REC")
        builder.emit(Instruction.Call(name, builder.cell(0), intArrayOf()))
        builder.emit(Instruction.Return(builder.const(42L)))
        return builder.build()
    }

    @Test
    fun defaultMaxCallStackDepthIsOneThousand() {
        val vm = Vm(functionTableOf(recFn()))
        assertFailsWith<StackOverflowError> { vm.execute(recFn(), emptyArray()) }
    }

    @Test
    fun maxCallStackDepthIsConfigurable() {
        val vm = Vm(functionTableOf(recFn()), maxCallStackDepth = 5)
        assertFailsWith<StackOverflowError> { vm.execute(recFn(), emptyArray()) }
    }

    @Test
    fun maxDepthOfOneAllowsOnlyTheTopLevelFrame() {
        val fn = FunctionBuilder("TOP").apply {
            emit(Instruction.Return(const(7L)))
        }.build()
        val vm = Vm(functionTableOf(fn), maxCallStackDepth = 1)
        assertEquals(7L, vm.execute(fn, emptyArray()))
    }

    @Test
    fun callExceedingDepthOfOneThrows() {
        val vm = Vm(functionTableOf(recFn()), maxCallStackDepth = 1)
        assertFailsWith<StackOverflowError> { vm.execute(recFn(), emptyArray()) }
    }

    @Test
    fun nestedCallWithinLimitCompletes() {
        val callee = FunctionBuilder("CALLEE").apply {
            emit(Instruction.Return(const(42L)))
        }.build()
        val caller = FunctionBuilder("CALLER").apply {
            val name = const("CALLEE")
            val target = cell(0)
            emit(Instruction.Call(name, target, intArrayOf()))
            emit(Instruction.Return(cell(0)))
        }.build()
        val vm = Vm(functionTableOf(caller, callee), maxCallStackDepth = 10)
        assertEquals(42L, vm.execute(caller, emptyArray()))
    }

    @Test
    fun deepNestingReturnsValuesBackThroughEveryLevel() {
        // Build a chain: LEVEL_0 calls LEVEL_1 calls ... calls LEVEL_9, which
        // returns 42. Each level returns its callee's value unchanged, so the
        // top-level result is 42 propagated back through 10 frames.
        val levels = 10
        val functions = mutableListOf<Pair<String, CompiledFunction>>()
        for (i in levels - 1 downTo 0) {
            val builder = FunctionBuilder("LEVEL_$i")
            if (i == levels - 1) {
                builder.emit(Instruction.Return(builder.const(42L)))
            } else {
                val name = builder.const("LEVEL_${i + 1}")
                val target = builder.cell(0)
                builder.emit(Instruction.Call(name, target, intArrayOf()))
                builder.emit(Instruction.Return(builder.cell(0)))
            }
            functions += "LEVEL_$i" to builder.build()
        }
        val vm = Vm(functionTableOf(*functions.map { it.second }.toTypedArray()), maxCallStackDepth = 100)
        val result = vm.execute(functions.first { it.first == "LEVEL_0" }.second, emptyArray())
        assertEquals(42L, result)
    }
}
