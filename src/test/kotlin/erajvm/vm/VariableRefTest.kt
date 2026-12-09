package erajvm.vm

import java.util.concurrent.TimeUnit.SECONDS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout

/** Name → variable resolution (task 3.6). */
@Timeout(value = 10, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class VariableRefTest {
    // 10 seconds: pure data checks, no instruction execution.

    @Test
    fun `a bare built-in name resolves with no character and no indices`() {
        val ref = resolve("MONEY")
        assertEquals(VariableCode.MONEY, ref.code)
        assertNull(ref.chara)
        assertEquals(emptyList(), ref.indexStrings)
        assertEquals(1, ref.arity)
        assertFalse(ref.isString)
        assertFalse(ref.isCalc)
    }

    @Test
    fun `a local variable name resolves to its code with one index`() {
        val ref = resolve("LOCAL:1")
        assertEquals(VariableCode.LOCAL, ref.code)
        assertNull(ref.chara)
        assertEquals(listOf("1"), ref.indexStrings)
        assertEquals(1, ref.arity)
    }

    @Test
    fun `a global variable name resolves to its code with one index`() {
        val ref = resolve("GLOBAL:5")
        assertEquals(VariableCode.GLOBAL, ref.code)
        assertNull(ref.chara)
        assertEquals(listOf("5"), ref.indexStrings)
    }

    @Test
    fun `character data splits the character number from the indices`() {
        val ref = resolve("BASE:1:体力")
        assertEquals(VariableCode.BASE, ref.code)
        assertEquals(1, ref.chara)
        assertEquals(listOf("体力"), ref.indexStrings)
        assertEquals(1, ref.arity)
        assertFalse(ref.isString)
    }

    @Test
    fun `a scalar character string takes only a character number`() {
        val ref = resolve("NAME:1")
        assertEquals(VariableCode.NAME, ref.code)
        assertEquals(1, ref.chara)
        assertEquals(emptyList(), ref.indexStrings)
        assertEquals(0, ref.arity)
        assertTrue(ref.isString)
    }

    @Test
    fun `a 2D built-in takes two indices`() {
        val ref = resolve("DA:0:1")
        assertEquals(VariableCode.DA, ref.code)
        assertNull(ref.chara)
        assertEquals(listOf("0", "1"), ref.indexStrings)
        assertEquals(2, ref.arity)
        assertFalse(ref.isString)
    }

    @Test
    fun `a 3D built-in takes three indices`() {
        val ref = resolve("TA:0:1:2")
        assertEquals(VariableCode.TA, ref.code)
        assertNull(ref.chara)
        assertEquals(listOf("0", "1", "2"), ref.indexStrings)
        assertEquals(3, ref.arity)
    }

    @Test
    fun `string globals and locals resolve as strings`() {
        assertTrue(resolve("ARGS:1").isString)
        assertTrue(resolve("LOCALS:7").isString)
        assertTrue(resolve("GLOBALS:2").isString)
        assertEquals(listOf("1"), resolve("ARGS:1").indexStrings)
    }

    @Test
    fun `character string arrays take a character number and one index`() {
        val ref = resolve("CSTR:0:5")
        assertEquals(VariableCode.CSTR, ref.code)
        assertEquals(0, ref.chara)
        assertEquals(listOf("5"), ref.indexStrings)
        assertTrue(ref.isString)
    }

    @Test
    fun `calc variables are flagged as computed`() {
        val ref = resolve("RAND:5")
        assertEquals(VariableCode.RAND, ref.code)
        assertTrue(ref.isCalc)
        assertEquals(listOf("5"), ref.indexStrings)
        assertEquals(1, ref.arity)
    }

    @Test
    fun `a GAMEBASE calc string resolves`() {
        val ref = resolve("GAMEBASE_TITLE")
        assertEquals(VariableCode.GAMEBASE_TITLE, ref.code)
        assertTrue(ref.isCalc)
        assertTrue(ref.isString)
        assertEquals(emptyList(), ref.indexStrings)
    }

    @Test
    fun `an unknown name throws`() {
        assertFailsWith<VmException> { resolve("NO_SUCH_VARIABLE") }
        assertFailsWith<VmException> { resolve("__FILE__") }
        assertFailsWith<VmException> { resolve("__LINE__") }
    }

    @Test
    fun `a non-integer character number throws`() {
        assertFailsWith<VmException> { resolve("BASE:abc:1") }
    }
}
