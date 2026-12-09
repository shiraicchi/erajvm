package erajvm.vm

import java.util.concurrent.TimeUnit.SECONDS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout

/** The store's own layout (task 3.3): Emuera's sizes and the registries. */
@Timeout(value = 10, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class VariableStoreTest {
    // 10 seconds: pure data checks, no instruction execution.

    @Test
    fun `every built-in integer group is sized from VariableSizes`() {
        val store = VariableStore()
        assertEquals(COUNT_INTEGER_ARRAY, store.dataIntegerArray.size)
        // FLAG is Emuera's roomy one; every other 1D integer array the 1000 default.
        assertEquals(10000, store.dataIntegerArray[VariableCode.FLAG.index].size)
        assertEquals(1000, store.dataIntegerArray[VariableCode.MONEY.index].size)
        assertEquals(625, store.dataIntegerArray[VariableCode.RANDDATA.index].size)
    }

    @Test
    fun `every built-in string group is sized from VariableSizes`() {
        val store = VariableStore()
        assertEquals(COUNT_STRING_ARRAY, store.dataStringArray.size)
        assertEquals(100, store.dataStringArray[VariableCode.SAVESTR.index].size)
        assertEquals(20000, store.dataStringArray[VariableCode.STR.index].size)
        assertNull(store.dataStringArray[VariableCode.TSTR.index][0])
    }

    @Test
    fun `2D and 3D groups are unpacked row first`() {
        val store = VariableStore()
        val da = store.dataIntegerArray2D[VariableCode.DA.index]
        assertEquals(100, da.size)
        assertEquals(100, da[0].size)
        val ta = store.dataIntegerArray3D[VariableCode.TA.index]
        assertEquals(100, ta.size)
        assertEquals(100, ta[0].size)
        assertEquals(100, ta[0][0].size)
        // No EM built-in declares a string 2D or 3D array, so those groups are empty.
        assertEquals(0, store.dataStringArray2D.size)
        assertEquals(0, store.dataStringArray3D.size)
    }

    @Test
    fun `a scalar is element zero of its group`() {
        val store = VariableStore()
        assertEquals(0L, store.dataIntegerArray[VariableCode.MONEY.index][0])
        store.dataIntegerArray[VariableCode.MONEY.index][0] = 2500L
        assertEquals(2500L, store.dataIntegerArray[VariableCode.MONEY.index][0])
    }

    @Test
    fun `the GLOBAL and GLOBALS built-ins are the groups their code names`() {
        val store = VariableStore()
        assertSame(store.globals, store.dataIntegerArray[VariableCode.GLOBAL.index])
        assertSame(store.globalStrings, store.dataStringArray[VariableCode.GLOBALS.index])
        assertEquals(1000, store.globals.size)
        store.globals[7] = 42L
        assertEquals(42L, store.dataIntegerArray[VariableCode.GLOBAL.index][7])
    }

    @Test
    fun `a store sizes its characters with its own sizes`() {
        val sizes = CharacterArraySizes.defaults()
        sizes.intArrayLengths[VariableCode.TALENT.index] = 7
        val store = VariableStore(characterSizes = sizes)
        val character = store.addCharacter("Yukari", CharacterVariables(CharacterData(sizes)))
        assertEquals(7, character.integerLength(VariableCode.TALENT))
        assertSame(character, store.character("Yukari"))
        // Another character takes its own copy of the arrays, not the same one.
        val other = store.addCharacter("Mima", CharacterVariables())
        assertNotSame(character.integers(VariableCode.TALENT), other.integers(VariableCode.TALENT))
    }

    @Test
    fun `characters keep insertion order and can be removed`() {
        val store = VariableStore()
        store.addCharacter("Yukari", CharacterVariables())
        store.addCharacter("Mima", CharacterVariables())
        assertEquals(listOf("Yukari", "Mima"), store.characters.keys.toList())
        store.removeCharacter("Yukari")
        assertNull(store.character("Yukari"))
        assertEquals(listOf("Mima"), store.characters.keys.toList())
    }

    @Test
    fun `a declared array takes the next creation-order id`() {
        val store = VariableStore()
        assertEquals(
            0,
            store.declareArray(ArrayVariable("FIRST", isString = false, lengths = intArrayOf(10))),
        )
        assertEquals(1, store.declareArray(ArrayVariable("SECOND", isString = true, lengths = intArrayOf(4))))
        val second = store.array(1)!!
        assertEquals("SECOND", second.name)
        assertTrue(second.isString)
        assertNull(store.array(2))
        // The id is the variable's own, so the save format can key on it.
        assertEquals(1, second.id)
    }

    @Test
    fun `a store built on other sizes allocates those lengths`() {
        val intArray = IntArray(COUNT_INTEGER_ARRAY) { 1000 }
        intArray[VariableCode.FLAG.index] = 4
        val sizes = VariableSizes(
            intArray = intArray,
            strArray = IntArray(COUNT_STRING_ARRAY) { 3 },
            csvStrArray = IntArray(COUNT_CSV_STRING_ARRAY_1D) { 3 },
            intArray2D = LongArray(COUNT_INTEGER_ARRAY_2D) { VariableSizes.packed2D(2, 5) },
            intArray3D = LongArray(COUNT_INTEGER_ARRAY_3D) { VariableSizes.packed3D(2, 3, 4) },
        )
        val store = VariableStore(sizes)
        assertEquals(4, store.dataIntegerArray[VariableCode.FLAG.index].size)
        assertEquals(3, store.dataStringArray[VariableCode.STR.index].size)
        assertEquals(2, store.dataIntegerArray2D[VariableCode.DA.index].size)
        assertEquals(5, store.dataIntegerArray2D[VariableCode.DA.index][0].size)
        assertEquals(3, store.dataIntegerArray3D[VariableCode.TA.index][0].size)
        assertEquals(4, store.dataIntegerArray3D[VariableCode.TA.index][0][0].size)
    }

    @Test
    fun `packed lengths unpack the way Emuera packs them`() {
        assertEquals(Pair(3, 7), unpack2D(VariableSizes.packed2D(3, 7)))
        assertEquals(Triple(2, 3, 4), unpack3D(VariableSizes.packed3D(2, 3, 4)))
    }
}