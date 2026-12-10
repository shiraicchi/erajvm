package erajvm.vm

import java.time.LocalDateTime
import java.util.concurrent.TimeUnit.MINUTES
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout

/**
 * TRY/CATCH, PRINT/PRINTBUTTON/HTML_PRINT, SAVEDATA/LOADDATA, GETTIME and QUIT
 * (tasks 2.11–2.15).
 */
@Timeout(value = 1, unit = MINUTES, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class VmStatementTest {
    // 1 minute: these run short functions and a couple of loops, but a bad
    // branch offset in a TRY region would spin without one.
    private val vm = Vm()

    @Test
    fun tryRunsTheHandlerWhenTheCallIsMissing() {
        val builder = FunctionBuilder("TEST")
        val flag = builder.cell(0)
        builder.emit(Instruction.Try(builder.labelRef("CATCH"), builder.labelRef("ENDCATCH")))
        builder.emit(Instruction.Call(builder.const("MISSING"), builder.cell(1), IntArray(0)))
        builder.emit(Instruction.Assign(flag, builder.const(0L)))
        builder.emit(Instruction.Jump(builder.labelRef("ENDCATCH")))
        builder.markLabel("CATCH")
        builder.emit(Instruction.Assign(flag, builder.const(1L)))
        builder.markLabel("ENDCATCH")
        builder.emit(Instruction.Assign(builder.cell(1), builder.const(0L)))

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertEquals(1L, execution.cells[0])
    }

    @Test
    fun trySkipsTheHandlerWhenTheRegionHolds() {
        val builder = FunctionBuilder("TEST")
        val flag = builder.cell(0)
        val callee = emptyFunction("PRESENT")
        builder.emit(Instruction.Try(builder.labelRef("CATCH"), builder.labelRef("ENDCATCH")))
        builder.emit(Instruction.Call(builder.const("PRESENT"), builder.cell(1), IntArray(0)))
        builder.emit(Instruction.Assign(flag, builder.const(0L)))
        builder.emit(Instruction.Catch())
        builder.markLabel("CATCH")
        builder.emit(Instruction.Assign(flag, builder.const(1L)))
        builder.markLabel("ENDCATCH")
        builder.emit(Instruction.Assign(builder.cell(1), builder.const(0L)))

        val execution = Vm(functionTableOf(callee)).executeWithCells(builder.build(), emptyArray())

        assertEquals(0L, execution.cells[0])
    }

    @Test
    fun aMissingFunctionOutsideATryRegionThrows() {
        val builder = FunctionBuilder("TEST")
        builder.emit(Instruction.Call(builder.const("MISSING"), builder.cell(1), IntArray(0)))

        assertFailsWith<FunctionNotFoundException> {
            vm.execute(builder.build(), emptyArray())
        }
    }

    @Test
    fun aNestedTryRunsTheInnerHandlerFirst() {
        val builder = FunctionBuilder("TEST")
        val flag = builder.cell(0)
        builder.emit(Instruction.Try(builder.labelRef("OUTER_CATCH"), builder.labelRef("OUTER_END")))
        builder.emit(Instruction.Try(builder.labelRef("INNER_CATCH"), builder.labelRef("INNER_END")))
        builder.emit(Instruction.Call(builder.const("MISSING"), builder.cell(1), IntArray(0)))
        builder.emit(Instruction.Assign(flag, builder.const(0L)))
        builder.emit(Instruction.Catch())
        builder.markLabel("INNER_CATCH")
        builder.emit(Instruction.Assign(flag, builder.const(1L)))
        builder.markLabel("INNER_END")
        builder.emit(Instruction.Catch())
        builder.markLabel("OUTER_CATCH")
        builder.emit(Instruction.Assign(flag, builder.const(2L)))
        builder.markLabel("OUTER_END")
        builder.emit(Instruction.Assign(builder.cell(1), builder.const(0L)))

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertEquals(1L, execution.cells[0])
    }

    @Test
    fun anInnerRegionThatClosedStillLeavesTheOuterOneOpen() {
        val builder = FunctionBuilder("TEST")
        val flag = builder.cell(0)
        val callee = emptyFunction("PRESENT")
        builder.emit(Instruction.Try(builder.labelRef("OUTER_CATCH"), builder.labelRef("OUTER_END")))
        // The inner region completes — its CATCH drops it — and the silent CALL
        // below is therefore the outer region's to catch, as Emuera pairs each
        // TRYC's handler with the block it encloses.
        builder.emit(Instruction.Try(builder.labelRef("INNER_CATCH"), builder.labelRef("INNER_END")))
        builder.emit(Instruction.Call(builder.const("PRESENT"), builder.cell(1), IntArray(0)))
        builder.emit(Instruction.Catch())
        builder.markLabel("INNER_CATCH")
        builder.emit(Instruction.Assign(flag, builder.const(1L)))
        builder.markLabel("INNER_END")
        builder.emit(Instruction.Call(builder.const("MISSING"), builder.cell(1), IntArray(0)))
        builder.emit(Instruction.Assign(flag, builder.const(0L)))
        builder.markLabel("OUTER_CATCH")
        builder.emit(Instruction.Assign(flag, builder.const(2L)))
        builder.markLabel("OUTER_END")
        builder.emit(Instruction.Assign(builder.cell(1), builder.const(0L)))

        val execution = Vm(functionTableOf(callee)).executeWithCells(builder.build(), emptyArray())

        assertEquals(2L, execution.cells[0])
    }

    @Test
    fun callInsideTryThatSucceedsSkipsTheCatchAndUsesTheReturnValue() {
        val builder = FunctionBuilder("TEST")
        val flag = builder.cell(0)
        val resultCell = builder.cell(1)
        val callee = FunctionBuilder("CALLEE")
        callee.emit(Instruction.Return(callee.const(7L)))
        builder.emit(Instruction.Try(builder.labelRef("CATCH"), builder.labelRef("ENDCATCH")))
        builder.emit(Instruction.Call(builder.const("CALLEE"), resultCell, IntArray(0)))
        builder.emit(Instruction.Assign(flag, builder.const(0L)))
        builder.emit(Instruction.Jump(builder.labelRef("ENDCATCH")))
        builder.markLabel("CATCH")
        builder.emit(Instruction.Assign(flag, builder.const(1L)))
        builder.markLabel("ENDCATCH")
        builder.emit(Instruction.Assign(builder.cell(2), builder.const(0L)))

        val execution = Vm(functionTableOf(callee.build())).executeWithCells(builder.build(), emptyArray())

        assertEquals(0L, execution.cells[0])
        assertEquals(7L, execution.cells[1])
    }

    @Test
    fun aTryThatIsNeverEnteredIsInert() {
        val builder = FunctionBuilder("TEST")
        val flag = builder.cell(0)
        // A TRY record jumped over: its handler never opens, and the CATCH
        // below runs with no region to drop, so flow falls through it.
        builder.emit(Instruction.Jump(builder.labelRef("END")))
        builder.emit(Instruction.Try(builder.labelRef("CATCH"), builder.labelRef("ENDCATCH")))
        builder.markLabel("CATCH")
        builder.emit(Instruction.Assign(flag, builder.const(1L)))
        builder.markLabel("ENDCATCH")
        builder.markLabel("END")
        builder.emit(Instruction.Catch())
        builder.emit(Instruction.Assign(builder.cell(1), builder.const(0L)))

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertNull(execution.cells[0])
    }

    @Test
    fun printWritesItsArgumentsToTheConsole() {
        val writes = ArrayList<Pair<ConsoleWrite, List<String>>>()
        val vm = Vm(console = ConsoleOutput { kind, values ->
            writes.add(kind to values.map { it.toString() })
        })
        val builder = FunctionBuilder("TEST")
        builder.emit(Instruction.Print(intArrayOf(builder.const("hi"), builder.const(42L))))

        vm.execute(builder.build(), emptyArray())

        assertEquals(
            listOf(Pair(ConsoleWrite.PLAIN, listOf("hi", "42"))),
            writes.toList(),
        )
    }

    @Test
    fun printButtonWritesLabelAndValueAsOneWrite() {
        val writes = ArrayList<Pair<ConsoleWrite, List<String>>>()
        val vm = Vm(console = ConsoleOutput { kind, values ->
            writes.add(kind to values.map { it.toString() })
        })
        val builder = FunctionBuilder("TEST")
        builder.emit(Instruction.PrintButton(builder.const("Pick"), builder.const(1L)))

        vm.execute(builder.build(), emptyArray())

        assertEquals(
            listOf(Pair(ConsoleWrite.BUTTON, listOf("Pick", "1"))),
            writes.toList(),
        )
    }

    @Test
    fun htmlPrintWritesTheTextToTheConsole() {
        val writes = ArrayList<Pair<ConsoleWrite, List<String>>>()
        val vm = Vm(console = ConsoleOutput { kind, values ->
            writes.add(kind to values.map { it.toString() })
        })
        val builder = FunctionBuilder("TEST")
        builder.emit(Instruction.HtmlPrint(builder.const("<b>x</b>")))

        vm.execute(builder.build(), emptyArray())

        assertEquals(
            listOf(Pair(ConsoleWrite.HTML, listOf("<b>x</b>"))),
            writes.toList(),
        )
    }

    @Test
    fun printEvaluatesCells() {
        val writes = ArrayList<List<String>>()
        val vm = Vm(console = ConsoleOutput { _, values -> writes.add(values.map { it.toString() }) })
        val builder = FunctionBuilder("TEST")
        val target = builder.cell(0)
        builder.emit(Instruction.Assign(target, builder.const("cell")))
        builder.emit(Instruction.Print(intArrayOf(builder.cell(0))))

        vm.execute(builder.build(), emptyArray())

        assertEquals(listOf(listOf("cell")), writes.toList())
    }

    @Test
    fun saveDataHandsTheFileNameAndValuesToTheStore() {
        var savedFileName: String? = null
        var savedValues: List<Any>? = null
        val vm = Vm(save = SaveWrite { fileName, values ->
            savedFileName = fileName
            savedValues = values.toList()
        })
        val builder = FunctionBuilder("TEST")
        builder.emit(
            Instruction.SaveData(
                builder.const("item.dat"),
                intArrayOf(builder.const("sword"), builder.const(7L)),
            ),
        )

        vm.execute(builder.build(), emptyArray())

        assertEquals("item.dat", savedFileName)
        assertEquals(listOf("sword", 7L), savedValues)
    }

    @Test
    fun loadDataWritesTheStoredValueIntoTheTarget() {
        val vm = Vm(load = SaveRead { arrayOf<Any>("shield") })
        val builder = FunctionBuilder("TEST")
        builder.emit(Instruction.LoadData(builder.const("item.dat"), builder.cell(0)))

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertEquals("shield", execution.cells[0])
    }

    @Test
    fun loadDataWithoutSavedDataFails() {
        val vm = Vm(load = SaveRead { null })
        val builder = FunctionBuilder("TEST")
        builder.emit(Instruction.LoadData(builder.const("item.dat"), builder.cell(0)))

        assertFailsWith<VmException> {
            vm.execute(builder.build(), emptyArray())
        }
    }

    @Test
    fun saveDataRejectsANonStringFileName() {
        val vm = Vm()
        val builder = FunctionBuilder("TEST")
        builder.emit(Instruction.SaveData(builder.const(7L), IntArray(0)))

        assertFailsWith<VmException> {
            vm.execute(builder.build(), emptyArray())
        }
    }

    @Test
    fun getTimePacksATimestampIntoTheTarget() {
        val vm = Vm()
        val builder = FunctionBuilder("TEST")
        builder.emit(Instruction.GetTime(builder.cell(0)))

        val execution = vm.executeWithCells(builder.build(), emptyArray())
        val packed = execution.cells[0] as Long
        val now = LocalDateTime.now()

        // Emuera packs YYYYMMDDHHMMSSmmm into one long: the 8-digit date, with
        // the clock as its low 9 digits.
        val dateHalf = now.year * 10000L + now.monthValue * 100 + now.dayOfMonth
        assertEquals(dateHalf, packed / 1_000_000_000)
        val clock = packed % 1_000_000_000
        assertTrue(clock / 100_000_000 in 0..23, "implausible hour in $clock")
        assertTrue(clock / 100_000 % 100 in 0..59, "implausible minute in $clock")
        assertTrue(clock / 1_000 % 100 in 0..59, "implausible second in $clock")
        assertTrue(clock % 1000 in 0..999, "implausible millisecond in $clock")
    }

    @Test
    fun quitEndsTheRun() {
        val builder = FunctionBuilder("TEST")
        builder.emit(Instruction.Assign(builder.cell(0), builder.const(1L)))
        builder.emit(Instruction.Quit())
        builder.emit(Instruction.Assign(builder.cell(0), builder.const(2L)))

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertTrue(execution.quit)
        assertEquals(1L, execution.cells[0])
    }

    @Test
    fun quitPropagatesOutOfTheCallee() {
        val callee = quittingFunction("QUITTER")
        val builder = FunctionBuilder("TEST")
        val flag = builder.cell(0)
        builder.emit(Instruction.Call(builder.const("QUITTER"), builder.cell(1), IntArray(0)))
        builder.emit(Instruction.Assign(flag, builder.const(1L)))

        val execution = Vm(functionTableOf(callee)).executeWithCells(builder.build(), emptyArray())

        // The callee quit, so the caller's next instruction never ran: its
        // flag cell stays unwritten (an unwritten cell reads as 0).
        assertTrue(execution.quit)
        assertNull(execution.cells[0])
    }

    @Test
    fun aRunThatIsNotQuitSaysSo() {
        val builder = FunctionBuilder("TEST")
        builder.emit(Instruction.Assign(builder.cell(0), builder.const(1L)))

        val execution = vm.executeWithCells(builder.build(), emptyArray())

        assertTrue(!execution.quit)
    }

    private fun emptyFunction(name: String): CompiledFunction =
        FunctionBuilder(name).build()

    private fun quittingFunction(name: String): CompiledFunction =
        FunctionBuilder(name).also { it.emit(Instruction.Quit()) }.build()
}