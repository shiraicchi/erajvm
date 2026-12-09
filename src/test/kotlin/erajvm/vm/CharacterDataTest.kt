package erajvm.vm

import java.util.concurrent.TimeUnit.SECONDS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout

/** `CharacterData`'s fields and their Emuera default sizes (task 3.2). */
@Timeout(value = 10, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class CharacterDataTest {
    // 10 seconds: pure data checks, no instruction execution.

    @Test
    fun scalarArraysHoldExactlyEmueraSFields() {
        val data = CharacterData()

        assertEquals(2, data.dataInteger.size, "ISASSI and NO")
        assertEquals(4, data.dataString.size, "NAME, CALLNAME, NICKNAME, MASTERNAME")
        assertTrue(data.dataString.all { it == null }, "an unset string variable stays null")
    }

    @Test
    fun integerArraysUseConstantDataSDefaults() {
        val data = CharacterData()

        // 100 for most character arrays, with TALENT/CFLAG at 1000 and
        // JUEL/GOTJUEL at 200 — ConstantData's defaults, not ours.
        assertEquals(100, data.dataIntegerArray[VariableCode.BASE.index].size)
        assertEquals(1000, data.dataIntegerArray[VariableCode.TALENT.index].size)
        assertEquals(1000, data.dataIntegerArray[VariableCode.CFLAG.index].size)
        assertEquals(200, data.dataIntegerArray[VariableCode.JUEL.index].size)
        assertEquals(200, data.dataIntegerArray[VariableCode.GOTJUEL.index].size)
    }

    @Test
    fun stringArraysAndTwoDimensionsAreSized() {
        val data = CharacterData()

        assertEquals(1, data.dataStringArray.size, "only CSTR")
        assertEquals(100, data.dataStringArray[VariableCode.CSTR.index].size)
        assertEquals(1, data.dataIntegerArray2D.size, "only CDFLAG")
        assertEquals(1, data.dataIntegerArray2D[VariableCode.CDFLAG.index].size, "1 row")
        assertEquals(1, data.dataIntegerArray2D[VariableCode.CDFLAG.index][0].size, "1 column")
        assertEquals(0, data.dataStringArray2D.size, "Emuera declares no character 2D strings")
    }

    @Test
    fun theVariableIndexSelectsTheArray() {
        val data = CharacterData()

        // ABL:2 is dataIntegerArray[ABL][2], as Emuera masks the code down to
        // the group index.
        data.dataIntegerArray[VariableCode.ABL.index][2] = 42L

        assertEquals(42L, data.dataIntegerArray[VariableCode.ABL.index][2])
    }

    @Test
    fun aCsvSuppliedSizeWinsOverTheDefault() {
        val ints = IntArray(COUNT_CHARACTER_INTEGER_ARRAY) { 100 }
        ints[VariableCode.TALENT.index] = 7
        val sizes = CharacterArraySizes(
            intArrayLengths = ints,
            strArrayLengths = IntArray(COUNT_CHARACTER_STRING_ARRAY) { 100 },
            intArray2DLengths = LongArray(COUNT_CHARACTER_INTEGER_ARRAY_2D) { CharacterArraySizes.DEFAULT_2D_LENGTH },
            strArray2DLengths = LongArray(COUNT_CHARACTER_STRING_ARRAY_2D) { CharacterArraySizes.DEFAULT_2D_LENGTH },
        )

        assertEquals(7, CharacterData(sizes).dataIntegerArray[VariableCode.TALENT.index].size)
    }

    @Test
    fun aTwoDimensionalSizeIsUnpackedRowFirst() {
        val ints = IntArray(COUNT_CHARACTER_INTEGER_ARRAY) { 100 }
        val twoD = LongArray(COUNT_CHARACTER_INTEGER_ARRAY_2D) { (3L shl 32) + 5L }
        val sizes = CharacterArraySizes(
            intArrayLengths = ints,
            strArrayLengths = IntArray(COUNT_CHARACTER_STRING_ARRAY) { 100 },
            intArray2DLengths = twoD,
            strArray2DLengths = LongArray(COUNT_CHARACTER_STRING_ARRAY_2D) { CharacterArraySizes.DEFAULT_2D_LENGTH },
        )
        val data = CharacterData(sizes)

        assertEquals(3, data.dataIntegerArray2D[VariableCode.CDFLAG.index].size)
        assertEquals(5, data.dataIntegerArray2D[VariableCode.CDFLAG.index][0].size)
    }
}