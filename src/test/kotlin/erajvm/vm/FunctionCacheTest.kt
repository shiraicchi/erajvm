package erajvm.vm

import erajvm.vm.compiler.CompileException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

/** Lazy compilation, source-hash recompiles and LRU eviction (task 2.3). */
@Timeout(value = 10, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class FunctionCacheTest {
    // 10 seconds: the test compilers are in-test lambdas.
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

    @Test
    fun compilesOnceThenReusesTheVector() {
        val compiler = CountingCompiler()
        val cache = FunctionCache(compiler)
        val source = FunctionSource("TEST", hash = 1)

        val first = cache.getOrCompile("TEST", source)
        val second = cache.getOrCompile("TEST", source)

        assertEquals(1, compiler.compilations)
        assertTrue(first === second)
        assertEquals(1, cache.size)
    }

    @Test
    fun changedSourceHashRecompiles() {
        val compiler = CountingCompiler()
        val cache = FunctionCache(compiler)

        cache.getOrCompile("TEST", FunctionSource("TEST", hash = 1))
        cache.getOrCompile("TEST", FunctionSource("TEST", hash = 2))

        assertEquals(2, compiler.compilations)
    }

    @Test
    fun invalidateForcesRecompilation() {
        val compiler = CountingCompiler()
        val cache = FunctionCache(compiler)

        cache.getOrCompile("TEST", FunctionSource("TEST", hash = 1))
        cache.invalidate("TEST")

        assertEquals(0, cache.size)
        cache.getOrCompile("TEST", FunctionSource("TEST", hash = 1))

        assertEquals(2, compiler.compilations)
    }

    @Test
    fun clearDropsEveryEntry() {
        val compiler = CountingCompiler()
        val cache = FunctionCache(compiler)

        cache.getOrCompile("A", FunctionSource("A", hash = 1))
        cache.getOrCompile("B", FunctionSource("B", hash = 1))
        cache.clear()

        assertEquals(0, cache.size)
    }

    @Test
    fun overflowsEvictTheLeastRecentlyUsed() {
        val compiler = CountingCompiler()
        val cache = FunctionCache(compiler, maxSize = 2)

        cache.getOrCompile("A", FunctionSource("A", hash = 1))
        cache.getOrCompile("B", FunctionSource("B", hash = 1))
        cache.getOrCompile("A", FunctionSource("A", hash = 1)) // A becomes the most recent
        assertEquals(2, compiler.compilations)
        cache.getOrCompile("C", FunctionSource("C", hash = 1)) // evicts B
        assertEquals(3, compiler.compilations)

        cache.getOrCompile("B", FunctionSource("B", hash = 1)) // recompiled, not cached

        assertEquals(4, compiler.compilations)
        assertEquals(2, cache.size)
    }

    // ---------- compile failure marking (task 6.6, design decision 8) ----------

    private class FailingCompiler : FunctionCompiler {
        var compilations = 0
            private set

        override fun compile(source: FunctionSource): CompiledFunction {
            compilations++
            throw CompileException("boom in ${source.name}")
        }
    }

    @Test
    fun compileFailureThrowsAndIsRemembered() {
        val compiler = FailingCompiler()
        val cache = FunctionCache(compiler)
        val source = FunctionSource("BROKEN", hash = 1)

        val first = assertFailsWith<FunctionCompileException> { cache.getOrCompile("BROKEN", source) }
        assertEquals("BROKEN", first.functionName)
        assertEquals("boom in BROKEN", first.cause?.message)
        // Same hash: the stored error is rethrown, no recompile.
        assertFailsWith<FunctionCompileException> { cache.getOrCompile("BROKEN", source) }
        assertEquals(1, compiler.compilations)
    }

    @Test
    fun changedHashRetriesAFailedCompile() {
        val compiler = FailingCompiler()
        val cache = FunctionCache(compiler)

        assertFailsWith<FunctionCompileException> { cache.getOrCompile("B", FunctionSource("B", hash = 1)) }
        assertFailsWith<FunctionCompileException> { cache.getOrCompile("B", FunctionSource("B", hash = 2)) }
        assertEquals(2, compiler.compilations)
    }

    @Test
    fun invalidateClearsAFailedMarker() {
        val compiler = FailingCompiler()
        val cache = FunctionCache(compiler)

        assertFailsWith<FunctionCompileException> { cache.getOrCompile("B", FunctionSource("B", hash = 1)) }
        cache.invalidate("B")
        assertFailsWith<FunctionCompileException> { cache.getOrCompile("B", FunctionSource("B", hash = 1)) }
        assertEquals(2, compiler.compilations)
    }
}