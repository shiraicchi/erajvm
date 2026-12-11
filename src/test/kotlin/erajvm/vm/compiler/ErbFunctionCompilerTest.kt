package erajvm.vm.compiler

import erajvm.vm.ConsoleOutput
import erajvm.vm.FunctionCompiler
import erajvm.vm.FunctionSource
import erajvm.vm.ParamSpec
import erajvm.vm.VariableCode
import erajvm.vm.VariableStore
import erajvm.vm.Vm
import erajvm.vm.index
import java.util.concurrent.TimeUnit.SECONDS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout

/**
 * Unit tests for [ErbFunctionCompiler] (tasks 6.1–6.3, 6.5): a retained body
 * compiles to a runnable [erajvm.vm.CompiledFunction], goto labels validate at
 * compile time, and private `#DIM` variables declare per function.
 */
@Timeout(value = 60, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ErbFunctionCompilerTest {

    private val store = VariableStore()

    private fun compile(body: String, params: List<ParamSpec> = emptyList(), dims: List<String> = emptyList()) =
        ErbFunctionCompiler(store).compile(
            FunctionSource("TEST", hash = body.hashCode(), body = body.lines(), params = params, dims = dims),
        )

    private fun run(body: String, params: List<ParamSpec> = emptyList(), dims: List<String> = emptyList()): erajvm.vm.Execution {
        val function = compile(body, params, dims)
        return Vm(store = store).executeWithCells(function, emptyArray())
    }

    @Test
    fun implementsTheFunctionCompilerInterface() {
        val compiler: FunctionCompiler = ErbFunctionCompiler(store)
        val built = compiler.compile(FunctionSource("TEST", hash = 1, body = listOf("A = 1")))
        assertEquals("TEST", built.name)
    }

    @Test
    fun simpleFunctionRunsThroughTheVm() {
        val writes = ArrayList<List<String>>()
        val function = compile("A = 1\nPRINT A\nRETURN 0")
        Vm(store = store, console = ConsoleOutput { _, values -> writes.add(values.map { it.toString() }) })
            .executeWithCells(function, emptyArray())
        assertEquals(listOf(listOf("1")), writes.toList())
        assertEquals(1L, store.dataIntegerArray[VariableCode.A.index][0])
    }

    @Test
    fun gotoLabelAndForwardJumpResolve() {
        val built = compile("A = 0\nGOTO SKIP\nA = 1\n\$SKIP")
        assertTrue(built.labels.containsKey("SKIP"))
        Vm(store = store).executeWithCells(built, emptyArray())
        assertEquals(0L, store.dataIntegerArray[VariableCode.A.index][0])
    }

    @Test
    fun undefinedGotoTargetFailsTheCompile() {
        val e = assertFailsWith<CompileException> { compile("GOTO NOWHERE") }
        assertTrue(e.message!!.contains("NOWHERE"), e.message)
        assertTrue(e.message!!.contains("TEST"), e.message)
    }

    @Test
    fun unclosedBlockFailsTheCompile() {
        assertFailsWith<CompileException> { compile("IF 1 == 1\nA = 1") }
    }

    @Test
    fun legacyFuncDeclarationLinesAreSkipped() {
        val built = compile("FUNC TEST(X)\nA = 1\nENDFUNC")
        // No RETURN: the implicit end-of-function result is 0; A is still set.
        assertEquals(0L, Vm(store = store).execute(built, emptyArray()))
        assertEquals(1L, store.dataIntegerArray[VariableCode.A.index][0])
    }

    @Test
    fun headerParamsLandOnTheBuiltFunction() {
        val built = compile(
            "RETURN ARG",
            params = listOf(ParamSpec("ARG", 0), ParamSpec("ARGS", 1)),
        )
        assertEquals(2, built.params.size)
        assertEquals("ARG", built.params[0].variable)
        assertEquals(1, built.params[1].index)
    }

    @Test
    fun dimLinesDeclarePerFunctionPrivates() {
        // The loader passes `#DIM` lines separately from the body text.
        val function = compile("P_X = 3\nP_S = \"s\"", dims = listOf("#DIM P_X, 10", "#DIMS P_S"))
        Vm(store = store).executeWithCells(function, emptyArray())
        val names = store.arrays.values.map { it.name }
        assertTrue("P_X@TEST" in names, "privates declared: $names")
        assertTrue("P_S@TEST" in names, "privates declared: $names")
        val px = store.arrays.values.first { it.name == "P_X@TEST" }
        assertEquals(10, px.length())
        assertEquals(3L, px.get(0L))
        val ps = store.arrays.values.first { it.name == "P_S@TEST" }
        assertEquals("s", ps.getString(0L))
    }

    @Test
    fun parenHeaderPrivateParamsDeclarePrivates() {
        compile("RETURN 0", params = listOf(ParamSpec("P_X", 0, isPrivate = true)))
        assertTrue(store.arrays.values.any { it.name == "P_X@TEST" })
    }
}
