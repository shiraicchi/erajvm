package erajvm.vm

import java.util.concurrent.TimeUnit.SECONDS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.Timeout

/**
 * CALL argument binding (task 6.4), Emuera's IntoFunction
 * (`Process.State.cs:491-500`): evaluated args are written into the callee's
 * own scoped `ARG`/`ARGS` instances — declared positions per the header,
 * extras positionally by runtime type, omitted declared positions per their
 * header default.
 */
@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class VmArgumentBindingTest {

    private val store = VariableStore()

    /** A callee that RETURNs the sum of its ARG slots, built to take [params]. */
    private fun sumCallee(name: String, params: List<ParamSpec>): CompiledFunction {
        val builder = FunctionBuilder(name)
        for (spec in params) builder.param(spec)
        val scopeCell = builder.newCell()
        builder.emit(Instruction.Assign(scopeCell, builder.const(name)))
        val zeroCell = builder.newCell()
        builder.emit(Instruction.Assign(zeroCell, builder.const(0L)))
        val oneCell = builder.newCell()
        builder.emit(Instruction.Assign(oneCell, builder.const(1L)))
        val arg0 = builder.newCell()
        builder.emit(Instruction.LoadVar(arg0, builder.varRef(VariableCode.ARG, null, scopeCell, zeroCell)))
        val arg1 = builder.newCell()
        builder.emit(Instruction.LoadVar(arg1, builder.varRef(VariableCode.ARG, null, scopeCell, oneCell)))
        val sum = builder.newCell()
        builder.emit(Instruction.Add(sum, arg0, arg1))
        builder.emit(Instruction.Return(sum))
        return builder.build()
    }

    private fun boundVm(vararg functions: CompiledFunction): Vm =
        Vm(functionTableOf(*functions), store = store)

    @Test
    fun declaredPositionsBindPerTheHeader() {
        // @ADDTWO, ARG, ARG:1 — TEST.ERB's two-int form.
        val callee = sumCallee("ADDTWO", listOf(ParamSpec("ARG", 0), ParamSpec("ARG", 1)))
        val caller = FunctionBuilder("CALLER")
        val ret = caller.newCell()
        caller.emit(Instruction.Call(caller.const("ADDTWO"), ret, intArrayOf(caller.const(3L), caller.const(4L))))

        val exec = boundVm(callee).executeWithCells(caller.build(), emptyArray())

        assertEquals(7L, exec.lastReturnValue)
        assertEquals(3L, store.scopedIntegerArray("ARG@ADDTWO")[0])
        assertEquals(4L, store.scopedIntegerArray("ARG@ADDTWO")[1])
    }

    @Test
    fun stringArgsBindToArgsPerTheHeader() {
        // @CHECK, ARGS, ARG — the string goes to ARGS:0, the number to ARG:0.
        val callee = FunctionBuilder("CHECK")
        callee.param(ParamSpec("ARGS", 0))
        callee.param(ParamSpec("ARG", 0))
        callee.emit(Instruction.Return(callee.const(1L)))
        val caller = FunctionBuilder("CALLER")
        val ret = caller.newCell()
        caller.emit(
            Instruction.Call(caller.const("CHECK"), ret, intArrayOf(caller.const("hi"), caller.const(5L))),
        )

        boundVm(callee.build()).executeWithCells(caller.build(), emptyArray())

        assertEquals("hi", store.scopedStringArray("ARGS@CHECK")[0])
        assertEquals(5L, store.scopedIntegerArray("ARG@CHECK")[0])
    }

    @Test
    fun extraArgsBindPositionallyByRuntimeType() {
        // No declared header: a number goes to ARG:i, a string to ARGS:i.
        val callee = sumCallee("UNDECLARED", emptyList())
        val caller = FunctionBuilder("CALLER")
        val ret = caller.newCell()
        caller.emit(
            Instruction.Call(caller.const("UNDECLARED"), ret, intArrayOf(caller.const(3L), caller.const(4L))),
        )

        val exec = boundVm(callee).executeWithCells(caller.build(), emptyArray())

        assertEquals(7L, exec.lastReturnValue)
    }

    @Test
    fun omittedDeclaredPositionTakesTheHeaderDefault() {
        // @FOO(ARG:0 = -1, ARG:1) called with no args: slot 0 reads the
        // header default -1, slot 1 the stored 0.
        val callee = sumCallee("FOO", listOf(ParamSpec("ARG", 0, -1L), ParamSpec("ARG", 1)))
        val caller = FunctionBuilder("CALLER")
        val ret = caller.newCell()
        caller.emit(Instruction.Call(caller.const("FOO"), ret, IntArray(0)))

        val exec = boundVm(callee).executeWithCells(caller.build(), emptyArray())

        assertEquals(-1L, exec.lastReturnValue) // -1 + 0
    }

    @Test
    fun omittedWithoutDefaultReadsTheStoredZero() {
        val callee = sumCallee("BAR", listOf(ParamSpec("ARG", 0), ParamSpec("ARG", 1)))
        val caller = FunctionBuilder("CALLER")
        val ret = caller.newCell()
        caller.emit(Instruction.Call(caller.const("BAR"), ret, intArrayOf(caller.const(6L))))

        val exec = boundVm(callee).executeWithCells(caller.build(), emptyArray())

        assertEquals(6L, exec.lastReturnValue) // 6 + 0
    }

    @Test
    fun stringIntoADeclaredIntSlotIsAnError() {
        // Emuera's CanNotConvertStrToInt: strict, not auto-converted.
        val callee = sumCallee("STRICT", listOf(ParamSpec("ARG", 0)))
        val caller = FunctionBuilder("CALLER")
        val ret = caller.newCell()
        caller.emit(Instruction.Call(caller.const("STRICT"), ret, intArrayOf(caller.const("text"))))

        assertFailsWith<VmException> { boundVm(callee).executeWithCells(caller.build(), emptyArray()) }
    }

    @Test
    fun instancesStaySeparatePerFunction() {
        val a = sumCallee("FUNCA", emptyList())
        val caller = FunctionBuilder("CALLER")
        val ret = caller.newCell()
        caller.emit(Instruction.Call(caller.const("FUNCA"), ret, intArrayOf(caller.const(42L))))

        boundVm(a).executeWithCells(caller.build(), emptyArray())
        assertEquals(42L, store.scopedIntegerArray("ARG@FUNCA")[0])
        assertEquals(0L, store.scopedIntegerArray("ARG@FUNCB")[0])
    }

    @Test
    fun aSecondCallOverwritesDeclaredPositions() {
        val callee = sumCallee("TWICE", listOf(ParamSpec("ARG", 0)))
        val caller = FunctionBuilder("CALLER")
        val ret = caller.newCell()
        val vm = boundVm(callee)
        caller.emit(Instruction.Call(caller.const("TWICE"), ret, intArrayOf(caller.const(1L))))
        vm.executeWithCells(caller.build(), emptyArray())
        caller.emit(Instruction.Call(caller.const("TWICE"), ret, intArrayOf(caller.const(9L))))

        vm.executeWithCells(caller.build(), emptyArray())

        assertEquals(9L, store.scopedIntegerArray("ARG@TWICE")[0])
    }

    @Test
    fun privateParenHeaderParamsBindIntoPrivateStorage() {
        // @GREET(WHO) — the parameter is a per-function private variable.
        val callee = FunctionBuilder("GREET")
        callee.param(ParamSpec("WHO", 0, isPrivate = true))
        store.declareArray(ArrayVariable("WHO@GREET", isString = false, lengths = intArrayOf(1)))
        val read = builderPrivateSum(callee, "GREET")
        val caller = FunctionBuilder("CALLER")
        val ret = caller.newCell()
        caller.emit(Instruction.Call(caller.const("GREET"), ret, intArrayOf(caller.const(21L))))

        val exec = boundVm(callee.build()).executeWithCells(caller.build(), emptyArray())

        assertEquals(21L, exec.lastReturnValue)
        assertEquals(21L, store.array(privateId)!!.get(0L))
    }

    private var privateId = -1

    private fun builderPrivateSum(builder: FunctionBuilder, functionName: String): Int {
        // Reads WHO (private) and returns it.
        val scopeCell = builder.newCell()
        builder.emit(Instruction.Assign(scopeCell, builder.const(functionName)))
        val whoId = store.arrays.entries.first { it.value.name == "WHO@GREET" }.key
        privateId = whoId
        val idCell = builder.newCell()
        builder.emit(Instruction.Assign(idCell, builder.const(whoId.toLong())))
        val value = builder.newCell()
        builder.emit(Instruction.LoadVar(value, builder.varRef(VariableCode.VAR, null, null, idCell)))
        builder.emit(Instruction.Return(value))
        return whoId
    }
}
