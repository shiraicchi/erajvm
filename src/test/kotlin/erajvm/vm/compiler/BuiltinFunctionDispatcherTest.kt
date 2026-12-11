package erajvm.vm.compiler

import java.util.concurrent.TimeUnit.SECONDS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.Timeout

@Timeout(value = 10, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class BuiltinFunctionDispatcherTest {

    // 10 seconds: pure data checks, no instruction execution.

    private val dispatcher = builtinDispatcher

    // ---- Arithmetic (task 3.2) ----

    @Test
    fun `abs returns absolute value`() {
        assertEquals(5L, dispatcher.dispatch(FunctionCode.ABS, listOf(5L)))
        assertEquals(5L, dispatcher.dispatch(FunctionCode.ABS, listOf(-5L)))
        assertEquals(0L, dispatcher.dispatch(FunctionCode.ABS, listOf(0L)))
    }

    @Test
    fun `max returns the larger value`() {
        assertEquals(7L, dispatcher.dispatch(FunctionCode.MAX, listOf(3L, 7L)))
        assertEquals(7L, dispatcher.dispatch(FunctionCode.MAX, listOf(7L, 3L)))
    }

    @Test
    fun `min returns the smaller value`() {
        assertEquals(3L, dispatcher.dispatch(FunctionCode.MIN, listOf(3L, 7L)))
        assertEquals(3L, dispatcher.dispatch(FunctionCode.MIN, listOf(7L, 3L)))
    }

    @Test
    fun `mod returns remainder`() {
        assertEquals(1L, dispatcher.dispatch(FunctionCode.MOD, listOf(7L, 3L)))
        assertEquals(0L, dispatcher.dispatch(FunctionCode.MOD, listOf(6L, 3L)))
    }

    @Test
    fun `pow returns power`() {
        assertEquals(8L, dispatcher.dispatch(FunctionCode.POW, listOf(2L, 3L)))
        assertEquals(1L, dispatcher.dispatch(FunctionCode.POW, listOf(5L, 0L)))
    }

    @Test
    fun `round floor ceil`() {
        assertEquals(3L, dispatcher.dispatch(FunctionCode.ROUND, listOf(3L)))
        assertEquals(2L, dispatcher.dispatch(FunctionCode.FLOOR, listOf(2L)))
        assertEquals(4L, dispatcher.dispatch(FunctionCode.CEIL, listOf(4L)))
    }

    @Test
    fun `int truncates`() {
        assertEquals(2L, dispatcher.dispatch(FunctionCode.INT, listOf(29L / 10L)))
    }

    @Test
    fun `sqrt returns square root`() {
        assertEquals(3L, dispatcher.dispatch(FunctionCode.SQRT, listOf(9L)))
    }

    @Test
    fun `pi and e are constants`() {
        assertEquals(kotlin.math.PI.toLong(), dispatcher.dispatch(FunctionCode.PI, emptyList()))
        assertEquals(kotlin.math.E.toLong(), dispatcher.dispatch(FunctionCode.E, emptyList()))
    }

    // ---- Bitwise (task 3.3) ----

    @Test
    fun `bitwise and or xor not`() {
        assertEquals(1L, dispatcher.dispatch(FunctionCode.AND, listOf(3L, 5L)))
        assertEquals(7L, dispatcher.dispatch(FunctionCode.OR, listOf(3L, 5L)))
        assertEquals(6L, dispatcher.dispatch(FunctionCode.XOR, listOf(3L, 5L)))
        assertEquals((-4L), dispatcher.dispatch(FunctionCode.NOT, listOf(3L)))
    }

    @Test
    fun `shift left right`() {
        assertEquals(8L, dispatcher.dispatch(FunctionCode.SHL, listOf(1L, 3L)))
        assertEquals(1L, dispatcher.dispatch(FunctionCode.SHR, listOf(8L, 3L)))
    }

    @Test
    fun `getbit setbit clrbit bitcount`() {
        assertEquals(1L, dispatcher.dispatch(FunctionCode.GETBIT, listOf(8L, 3L)))
        assertEquals(9L, dispatcher.dispatch(FunctionCode.SETBIT, listOf(8L, 0L)))
        assertEquals(0L, dispatcher.dispatch(FunctionCode.CLRBIT, listOf(8L, 3L)))
        assertEquals(2L, dispatcher.dispatch(FunctionCode.BITCOUNT, listOf(9L)))
    }

    // ---- String (task 3.4) ----

    @Test
    fun `strlen returns string length`() {
        assertEquals(5L, dispatcher.dispatch(FunctionCode.STRLENS, listOf("hello")))
    }

    @Test
    fun `upper lower proper trim`() {
        assertEquals("HELLO", dispatcher.dispatch(FunctionCode.UPPER, listOf("hello")))
        assertEquals("hello", dispatcher.dispatch(FunctionCode.LOWER, listOf("HELLO")))
        assertEquals("Hello World", dispatcher.dispatch(FunctionCode.PROPER, listOf("hello world")))
        assertEquals("hello", dispatcher.dispatch(FunctionCode.TRIM, listOf("  hello  ")))
    }

    @Test
    fun `left right substring mid`() {
        assertEquals("hel", dispatcher.dispatch(FunctionCode.LEFT, listOf("hello", 3L)))
        assertEquals("llo", dispatcher.dispatch(FunctionCode.RIGHT, listOf("hello", 3L)))
        assertEquals("ell", dispatcher.dispatch(FunctionCode.SUBSTRING, listOf("hello", 1L, 3L)))
        assertEquals("ell", dispatcher.dispatch(FunctionCode.MID, listOf("hello", 1L, 3L)))
    }

    @Test
    fun `replace`() {
        assertEquals("hallo", dispatcher.dispatch(FunctionCode.REPLACE, listOf("hello", "e", "a")))
    }

    @Test
    fun `tostr tostrhex tostrbin`() {
        assertEquals("42", dispatcher.dispatch(FunctionCode.TOSTR, listOf(42L)))
        assertEquals("2A", dispatcher.dispatch(FunctionCode.TOSTRHEX, listOf(42L)))
        assertEquals("101010", dispatcher.dispatch(FunctionCode.TOSTRBIN, listOf(42L)))
    }

    @Test
    fun `strcount strfind`() {
        assertEquals(1L, dispatcher.dispatch(FunctionCode.STRCOUNT, listOf("banana", "ana")))
        assertEquals(2L, dispatcher.dispatch(FunctionCode.STRCOUNT, listOf("aaaa", "aa")))
        assertEquals(1L, dispatcher.dispatch(FunctionCode.STRFIND, listOf("hello", "e")))
        assertEquals(-1L, dispatcher.dispatch(FunctionCode.STRFIND, listOf("hello", "z")))
    }

    @Test
    fun `escape`() {
        assertEquals("a\\nb", dispatcher.dispatch(FunctionCode.ESCAPE, listOf("a\nb")))
    }

    @Test
    fun `split join`() {
        assertEquals(listOf("a", "b", "c"), dispatcher.dispatch(FunctionCode.SPLIT, listOf("a,b,c", ",")))
        assertEquals("a-b-c", dispatcher.dispatch(FunctionCode.JOIN, listOf("-", "a", "b", "c")))
    }

    // ---- Random (task 3.5) ----

    @Test
    fun `rand returns value in range`() {
        val result = dispatcher.dispatch(FunctionCode.RAND, listOf(100L))
        assert(result in 0L until 100L) { "got $result" }
    }

    // ---- Date/Time (task 3.6) ----

    @Test
    fun `gettime returns packed timestamp`() {
        val result = dispatcher.dispatch(FunctionCode.GETTIME, emptyList())
        assert(result is Long && result > 0L) { "got $result" }
    }

    // ---- Unknown function ----

    @Test
    fun `unknown function throws CompileException`() {
        val empty = BuiltinFunctionDispatcher()
        val e = assertFailsWith<CompileException> {
            empty.dispatch(FunctionCode.ABS, emptyList())
        }
        assert(e.message!!.contains("unknown built-in function")) { "got: ${e.message}" }
    }

    // ---- Arity validation ----

    @Test
    fun `arity mismatch throws CompileException`() {
        val e = assertFailsWith<CompileException> {
            dispatcher.dispatch(FunctionCode.MAX, listOf(1L))
        }
        assertEquals("wrong argument count (expected 2, got 1)", e.message)

        val e2 = assertFailsWith<CompileException> {
            dispatcher.dispatch(FunctionCode.MAX, listOf(1L, 2L, 3L))
        }
        assertEquals("wrong argument count (expected 2, got 3)", e2.message)
    }

    // ---- Type validation ----

    @Test
    fun `string argument where int expected throws`() {
        val e = assertFailsWith<CompileException> {
            dispatcher.dispatch(FunctionCode.ABS, listOf("not a number"))
        }
        assert(e.message!!.contains("must be an integer")) { "got: ${e.message}" }
    }

    @Test
    fun `int argument where string expected throws`() {
        val e = assertFailsWith<CompileException> {
            dispatcher.dispatch(FunctionCode.UPPER, listOf(42L))
        }
        assert(e.message!!.contains("must be a string")) { "got: ${e.message}" }
    }

    // ---- Stub functions throw ----

    @Test
    fun `xml stub throws`() {
        val e = assertFailsWith<CompileException> {
            dispatcher.dispatch(FunctionCode.XML_GET, listOf("doc", "xpath"))
        }
        assert(e.message!!.contains("not implemented yet")) { "got: ${e.message}" }
    }

    @Test
    fun `map stub throws`() {
        val e = assertFailsWith<CompileException> {
            dispatcher.dispatch(FunctionCode.MAP_GET, listOf("map", "key"))
        }
        assert(e.message!!.contains("not implemented yet")) { "got: ${e.message}" }
    }
}
