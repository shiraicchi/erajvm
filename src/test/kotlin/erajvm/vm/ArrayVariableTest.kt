package erajvm.vm

import java.util.concurrent.TimeUnit.SECONDS
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout

/** User `#DIM` variables: storage, order and bounds (task 3.5). */
@Timeout(value = 10, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ArrayVariableTest {
    // 10 seconds: pure data checks, no instruction execution.

    @Test
    fun `a 1D array holds its elements flat`() {
        val array = ArrayVariable("COUNTER", isString = false, lengths = intArrayOf(4))
        assertFalse(array.isString)
        assertEquals(1, array.dimension)
        assertEquals(4, array.totalSize)
        assertEquals(4, array.length())
        assertEquals(4, array.length(0))
        assertEquals(0L, array.get(0))
        array.set(10L, 0)
        array.set(20L, 3)
        assertEquals(10L, array.get(0))
        assertEquals(20L, array.get(3))
    }

    @Test
    fun `a 2D array is row major`() {
        val array = ArrayVariable("GRID", isString = false, lengths = intArrayOf(3, 4))
        assertEquals(2, array.dimension)
        assertEquals(12, array.totalSize)
        array.set(99L, 1, 2)
        assertEquals(1 * 4 + 2, array.flatIndex(1, 2))
        assertEquals(99L, array.get(1, 2))
        assertEquals(0L, array.get(2, 3))
    }

    @Test
    fun `a 3D array keeps its three dimensions`() {
        val array = ArrayVariable("CUBE", isString = false, lengths = intArrayOf(2, 3, 4))
        assertEquals(3, array.dimension)
        assertEquals(24, array.totalSize)
        array.set(5L, 1, 2, 3)
        assertEquals((1 * 3 + 2) * 4 + 3, array.flatIndex(1, 2, 3))
        assertEquals(5L, array.get(1, 2, 3))
    }

    @Test
    fun `a string array reads unset as empty`() {
        val array = ArrayVariable("NAMES", isString = true, lengths = intArrayOf(3))
        assertTrue(array.isString)
        assertEquals("", array.getString(0))
        array.setString("Alice", 1)
        assertEquals("Alice", array.getString(1))
    }

    @Test
    fun `an access past the end fails, as Emuera's range check does`() {
        val array = ArrayVariable("COUNTER", isString = false, lengths = intArrayOf(4))
        assertFailsWith<VmException> { array.get(4) }
        assertFailsWith<VmException> { array.get(-1) }
        assertFailsWith<VmException> { array.set(1L, 4) }
        // The wrong dimension count is an error too, not a silent clamp.
        assertFailsWith<IllegalArgumentException> { array.get(0, 0) }
    }

    @Test
    fun `a 2D array checks each dimension against its own length`() {
        val array = ArrayVariable("GRID", isString = false, lengths = intArrayOf(3, 4))
        assertFailsWith<VmException> { array.get(0, 4) }
        assertFailsWith<VmException> { array.get(3, 0) }
        assertEquals(0L, array.get(2, 3))
    }

    @Test
    fun `a 3D array checks all three dimensions against their own lengths`() {
        val array = ArrayVariable("CUBE", isString = false, lengths = intArrayOf(2, 3, 4))
        assertFailsWith<VmException> { array.get(2, 0, 0) }
        assertFailsWith<VmException> { array.get(0, 3, 0) }
        assertFailsWith<VmException> { array.get(0, 0, 4) }
        assertFailsWith<VmException> { array.set(1L, 0, 0, -1) }
        assertEquals(0L, array.get(1, 2, 3))
    }

    @Test
    fun `a failed write leaves every other element alone`() {
        val array = ArrayVariable("COUNTER", isString = false, lengths = intArrayOf(4))
        array.set(1L, 0)
        assertFailsWith<VmException> { array.set(2L, 4) }
        assertFailsWith<VmException> { array.set(2L, -1) }
        assertEquals(1L, array.get(0))
        assertEquals(0L, array.get(1))
    }

    @Test
    fun `reading a string array as an integer fails and the other way round`() {
        val ints = ArrayVariable("COUNTER", isString = false, lengths = intArrayOf(2))
        assertFailsWith<IllegalArgumentException> { ints.getString(0) }
        assertFailsWith<IllegalArgumentException> { ints.setString("x", 0) }
        val strings = ArrayVariable("NAMES", isString = true, lengths = intArrayOf(2))
        assertFailsWith<IllegalArgumentException> { strings.get(0) }
        assertFailsWith<IllegalArgumentException> { strings.set(1L, 0) }
    }

    @Test
    fun `a declaration Emuera rejects is rejected here`() {
        assertFailsWith<IllegalArgumentException> { ArrayVariable("BAD", false, lengths = intArrayOf(0)) }
        assertFailsWith<IllegalArgumentException> { ArrayVariable("BAD", false, lengths = intArrayOf(2000000)) }
        assertFailsWith<IllegalArgumentException> {
            ArrayVariable("BAD", false, lengths = intArrayOf(1000, 1000, 1000))
        }
        assertFailsWith<IllegalArgumentException> { ArrayVariable("CONSTARR", false, lengths = intArrayOf(2, 2), isConst = true) }
    }

    @Test
    fun `a character variable cannot be declared 3D, as Emuera's CHARADATA cannot`() {
        assertFailsWith<IllegalArgumentException> {
            ArrayVariable("BADCHAR", false, lengths = intArrayOf(2, 2, 2), isCharaData = true)
        }
        // 2D is the most a CHARADATA array may be
        val ok = ArrayVariable("OKCHAR", false, lengths = intArrayOf(2, 2), isCharaData = true)
        assertEquals(2, ok.dimension)
    }

    @Test
    fun `initial values cannot outnumber the elements they fill`() {
        assertFailsWith<IllegalArgumentException> {
            ArrayVariable("TOOMANY", false, lengths = intArrayOf(2), defaultInts = longArrayOf(1, 2, 3))
        }
        assertFailsWith<IllegalArgumentException> {
            ArrayVariable("TOOMANY", true, lengths = intArrayOf(2), defaultStrings = arrayOf("a", "b", "c"))
        }
        // a shorter list is fine: the rest keep their default
        val short = ArrayVariable("SHORT", false, lengths = intArrayOf(3), defaultInts = longArrayOf(1, 2))
        short.setDefault()
        assertContentEquals(longArrayOf(1, 2, 0), short.data)
    }

    @Test
    fun `a const must give every element a value`() {
        assertFailsWith<IllegalArgumentException> {
            ArrayVariable("HALF", false, lengths = intArrayOf(4), isConst = true, defaultInts = longArrayOf(1, 2))
        }
        assertFailsWith<IllegalArgumentException> {
            ArrayVariable("NONE", false, lengths = intArrayOf(4), isConst = true)
        }
        val all = ArrayVariable("ALL", false, lengths = intArrayOf(3), isConst = true, defaultInts = longArrayOf(1, 2, 3))
        all.setDefault()
        assertContentEquals(longArrayOf(1, 2, 3), all.data)
    }

    @Test
    fun `only a plain 1D variable can be given initial values`() {
        assertFailsWith<IllegalArgumentException> {
            ArrayVariable("GRID", false, lengths = intArrayOf(2, 2), defaultInts = longArrayOf(1, 2, 3, 4))
        }
        assertFailsWith<IllegalArgumentException> {
            ArrayVariable("REFARR", false, lengths = intArrayOf(2), isReference = true, defaultInts = longArrayOf(1, 2))
        }
        assertFailsWith<IllegalArgumentException> {
            ArrayVariable("CHARAARR", false, lengths = intArrayOf(2), isCharaData = true, defaultInts = longArrayOf(1, 2))
        }
    }

    @Test
    fun `setDefault restores the declared initial values`() {
        val array = ArrayVariable(
            "LEVELS",
            isString = false,
            lengths = intArrayOf(3),
            defaultInts = longArrayOf(5, 6),
        )
        array.set(1L, 0)
        array.set(2L, 1)
        array.set(3L, 2)
        array.setDefault()
        assertEquals(5L, array.get(0))
        assertEquals(6L, array.get(1))
        assertEquals(0L, array.get(2))

        val names = ArrayVariable(
            "NAMES",
            isString = true,
            lengths = intArrayOf(2),
            defaultStrings = arrayOf("Alice"),
        )
        names.setString("Bob", 0)
        names.setDefault()
        assertEquals("Alice", names.getString(0))
        assertEquals("", names.getString(1))
    }

    @Test
    fun `the flags a declaration carries are kept`() {
        val array = ArrayVariable(
            "EXTRA",
            isString = false,
            lengths = intArrayOf(2),
            isGlobal = true,
            isSave = true,
            isStatic = false,
            isReference = false,
            isCharaData = true,
        )
        assertTrue(array.isGlobal)
        assertTrue(array.isSave)
        assertFalse(array.isStatic)
        assertFalse(array.isReference)
        assertTrue(array.isCharaData)
    }

    @Test
    fun `asking for a dimension the declaration does not have fails`() {
        val array = ArrayVariable("COUNTER", isString = false, lengths = intArrayOf(4))
        assertFailsWith<IllegalArgumentException> { array.length(1) }
        assertFailsWith<IllegalArgumentException> { array.length(-1) }
        val grid = ArrayVariable("GRID", isString = false, lengths = intArrayOf(3, 4))
        assertFailsWith<IllegalArgumentException> { grid.length() }
        assertFailsWith<IllegalArgumentException> { grid.length(2) }
    }
}