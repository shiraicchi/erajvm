package erajvm.vm

import java.util.concurrent.TimeUnit.SECONDS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout

/** The cache-backed FunctionTable over the ERB loader's sources (task 6.6). */
@Timeout(value = 10, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class LazyFunctionTableTest {

    private class CountingCompiler : FunctionCompiler {
        var compilations = 0
            private set

        override fun compile(source: FunctionSource): CompiledFunction {
            compilations++
            val builder = FunctionBuilder(source.name)
            builder.emit(Instruction.Quit())
            return builder.build()
        }
    }

    private class FailingCompiler : FunctionCompiler {
        override fun compile(source: FunctionSource): CompiledFunction =
            throw erajvm.vm.compiler.CompileException("bad body")
    }

    @Test
    fun unknownNameIsAbsent() {
        val table = LazyFunctionTable(emptyMap(), FunctionCache(CountingCompiler()))
        assertNull(table.find("NOPE"))
    }

    @Test
    fun knownNameCompilesLazilyOnce() {
        val compiler = CountingCompiler()
        val table = LazyFunctionTable(
            mapOf("F" to FunctionSource("F", hash = 1)),
            FunctionCache(compiler),
        )
        val first = table.find("F")
        val second = table.find("F")
        assertNotNull(first)
        assertEquals(1, compiler.compilations)
        assertTrue(first === second)
    }

    @Test
    fun failedSourceThrowsTheStoredCompileError() {
        val table = LazyFunctionTable(
            mapOf("BAD" to FunctionSource("BAD", hash = 1)),
            FunctionCache(FailingCompiler()),
        )
        val e = assertFailsWith<FunctionCompileException> { table.find("BAD") }
        assertEquals("BAD", e.functionName)
        assertFailsWith<FunctionCompileException> { table.find("BAD") }
    }
}
