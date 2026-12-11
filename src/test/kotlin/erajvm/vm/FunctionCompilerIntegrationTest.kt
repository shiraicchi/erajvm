package erajvm.vm

import erajvm.parser.erbloader.ErbLoader
import erajvm.vm.compiler.ErbFunctionCompiler
import erajvm.vm.index
import java.nio.file.Files
import java.util.concurrent.TimeUnit.SECONDS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout

/**
 * End-to-end integration (task 6.7): a temp ERB file is loaded, its functions
 * compile lazily through [LazyFunctionTable] + [FunctionCache] +
 * [ErbFunctionCompiler], and run on the [Vm] — `SET A, 1; PRINT A; RETURN` and
 * friends.
 */
@Timeout(value = 60, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class FunctionCompilerIntegrationTest {

    private fun tempDir(): java.nio.file.Path = Files.createTempDirectory("erbjvm-fcit")
    private fun write(dir: java.nio.file.Path, name: String, content: String) =
        Files.writeString(dir.resolve(name), content, Charsets.UTF_8)

    private class Assembled(dir: java.nio.file.Path) {
        val store = VariableStore()
        val result = ErbLoader().load(dir)
        val table = LazyFunctionTable(result.functions, FunctionCache(ErbFunctionCompiler(store)))
        val writes = ArrayList<List<String>>()
        val vm = Vm(table, store = store, console = ConsoleOutput { _, values ->
            writes.add(values.map { it.toString() })
        })
    }

    @Test
    fun setPrintReturnRoundTripsThroughLoadCompileExecute() {
        val dir = tempDir()
        write(dir, "MAIN.ERB", """
            @MAIN
            SET A, 1
            PRINT A
            RETURN 0
        """.trimIndent())

        val app = Assembled(dir)
        assertTrue(app.result.errors.isEmpty(), app.result.errors.toString())

        val main = app.table.find("MAIN")!!
        val exec = app.vm.executeWithCells(main, emptyArray())

        assertEquals(0L, exec.result)
        assertEquals(listOf(listOf("1")), app.writes.toList())
        assertEquals(1L, app.store.dataIntegerArray[VariableCode.A.index][0])
    }

    @Test
    fun callWithHeaderParamsBindsArguments() {
        val dir = tempDir()
        write(dir, "GAME.ERB", """
            @MAIN
            CALL ADDTWO, 3, 4
            PRINT RESULT
            RETURN 0

            @ADDTWO, ARG, ARG:1
            RETURN ARG + ARG:1
        """.trimIndent())

        val app = Assembled(dir)
        assertTrue(app.result.errors.isEmpty(), app.result.errors.toString())

        app.vm.executeWithCells(app.table.find("MAIN")!!, emptyArray())

        assertEquals(listOf(listOf("7")), app.writes.toList())
        // RESULT is a flat built-in, not a function-scoped variable.
        assertEquals(7L, app.store.dataIntegerArray[VariableCode.RESULT.index][0])
    }

    @Test
    fun dimPrivatesWorkAcrossCallBoundary() {
        val dir = tempDir()
        write(dir, "GAME.ERB", """
            @MAIN
            CALL SQUARE, 6
            PRINT RESULT
            RETURN 0

            @SQUARE(P_X)
            #DIM P_X
            P_X = P_X * P_X
            RETURN P_X
        """.trimIndent())

        val app = Assembled(dir)
        assertTrue(app.result.errors.isEmpty(), app.result.errors.toString())

        app.vm.executeWithCells(app.table.find("MAIN")!!, emptyArray())

        assertEquals(listOf(listOf("36")), app.writes.toList())
    }

    @Test
    fun missingCalleeThrowsAndIsCatchableInTry() {
        val dir = tempDir()
        write(dir, "GAME.ERB", """
            @MAIN
            TRY
            CALL NO_SUCH_FUNCTION
            CATCH
            PRINT "caught"
            ENDCATCH
            RETURN 0
        """.trimIndent())

        val app = Assembled(dir)
        app.vm.executeWithCells(app.table.find("MAIN")!!, emptyArray())

        assertEquals(listOf(listOf("caught")), app.writes.toList())
    }

    @Test
    fun brokenFunctionFailsCompilationOnLookup() {
        val dir = tempDir()
        write(dir, "GAME.ERB", "@BROKEN\nNO_SUCH_CMD 1")

        val app = Assembled(dir)

        val e = assertFailsWith<FunctionCompileException> { app.table.find("BROKEN") }
        assertEquals("BROKEN", e.functionName)
        // The failure is remembered: a second lookup throws the stored error.
        assertFailsWith<FunctionCompileException> { app.table.find("BROKEN") }
    }
}
