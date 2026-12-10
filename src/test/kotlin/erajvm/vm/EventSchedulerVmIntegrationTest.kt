package erajvm.vm

import java.util.concurrent.TimeUnit.SECONDS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout

/** EventScheduler wired to the VM: triggerEvent runs registered CompiledFunctions (task 4.6). */
@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class EventSchedulerVmIntegrationTest {
    private val vm = Vm()

    private fun buildFunction(name: String, cell: Int, value: Any): CompiledFunction {
        val builder = FunctionBuilder(name)
        builder.emit(Instruction.Assign(builder.cell(cell), builder.const(value)))
        return builder.build()
    }

    @Test
    fun triggeredEventFunctionsRunInPriorityOrder() {
        val order = mutableListOf<String>()
        val cells = mutableMapOf<String, Long>()

        val fPri = buildFunction("PRI", 0, 1L)
        val fNormal = buildFunction("NORMAL", 0, 2L)
        val fLater = buildFunction("LATER", 0, 3L)

        vm.eventScheduler.register("EVENT", "t1", priority = EventScheduler.PRI) {
            order += "PRI"
            cells["PRI"] = vm.executeWithCells(fPri, emptyArray()).cells[0] as Long
        }
        vm.eventScheduler.register("EVENT", "t1", priority = EventScheduler.NORMAL) {
            order += "NORMAL"
            cells["NORMAL"] = vm.executeWithCells(fNormal, emptyArray()).cells[0] as Long
        }
        vm.eventScheduler.register("EVENT", "t1", priority = EventScheduler.LATER) {
            order += "LATER"
            cells["LATER"] = vm.executeWithCells(fLater, emptyArray()).cells[0] as Long
        }

        vm.triggerEvent("EVENT")

        assertEquals(listOf("PRI", "NORMAL", "LATER"), order)
        assertEquals(mapOf("PRI" to 1L, "NORMAL" to 2L, "LATER" to 3L), cells)
    }

    @Test
    fun singleDedupsByFunctionNameAndTriggerId() {
        val order = mutableListOf<String>()
        vm.eventScheduler.register("EVENT", "t1", priority = EventScheduler.PRI, single = true) {
            order += "FIRST"
        }
        vm.eventScheduler.register("EVENT", "t1", priority = EventScheduler.NORMAL, single = true) {
            order += "SECOND"
        }
        vm.eventScheduler.register("EVENT", "t2", priority = EventScheduler.PRI, single = true) {
            order += "THIRD"
        }

        vm.triggerEvent("EVENT")

        // t1's #SINGLE runs once (highest priority); t2's is a different key and runs too.
        assertEquals(listOf("FIRST", "THIRD"), order)
    }

    @Test
    fun onlyCancelsNonOnlyRegistrations() {
        val order = mutableListOf<String>()
        vm.eventScheduler.register("EVENT", "t1", priority = EventScheduler.NORMAL, only = false) {
            order += "NORMAL"
        }
        vm.eventScheduler.register("EVENT", "t1", priority = EventScheduler.PRI, only = true) {
            order += "ONLY"
        }

        vm.triggerEvent("EVENT")

        assertEquals(listOf("ONLY"), order)
    }

    @Test
    fun unknownNameTriggersNothing() {
        var ran = false
        vm.eventScheduler.register("OTHER", "t1") { ran = true }
        vm.triggerEvent("UNKNOWN")
        assertTrue(!ran)
    }

    @Test
    fun registerEventWiresACompiledFunction() {
        val f = buildFunction("FUNC", 0, 42L)
        vm.registerEvent("EVENT", function = f)

        vm.triggerEvent("EVENT")

        assertEquals(1, vm.lastEventExecutions.size)
        assertEquals(42L, vm.lastEventExecutions[0].cells[0])
    }

    @Test
    fun triggerEventRunsHandlerAndRecordsItsReturnValue() {
        val builder = FunctionBuilder("EVH")
        val resultCell = builder.cell(0)
        builder.emit(Instruction.Assign(resultCell, builder.const(7L)))
        builder.emit(Instruction.Return(builder.cell(0)))
        vm.registerEvent("EVENT", function = builder.build())

        vm.triggerEvent("EVENT")

        assertEquals(1, vm.lastEventExecutions.size)
        assertEquals(7L, vm.lastEventExecutions[0].result)
        assertEquals(7L, vm.lastEventExecutions[0].cells[0])
    }
}
