package erajvm.vm

import java.util.concurrent.TimeUnit.SECONDS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertContentEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout

/** Variable reads, writes and operations (task 3.7). */
@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class VariableEvaluatorTest {
    // 30 seconds: it executes variable operations, but no game loops.

    private val store = VariableStore()
    private val evaluator = VariableEvaluator(store)

    private fun yukari() = store.addCharacter("Yukari", CharacterVariables())

    @Test
    fun aBuiltInIntegerArrayReadsAndWritesByIndex() {
        val money = resolve("MONEY")
        assertEquals(1, money.arity)
        evaluator.setInt(money, 2500L, 0L)
        assertEquals(2500L, evaluator.getInt(money, 0L))
        evaluator.setInt(money, -7L, 0L)
        assertEquals(-7L, evaluator.getInt(money, 0L))
    }

    @Test
    fun aReadPastTheEndOfABuiltInArrayIsZero() {
        assertEquals(0L, evaluator.getInt(resolve("MONEY"), 999L))
        assertEquals("", evaluator.getString(resolve("STR"), 999L))
    }

    @Test
    fun aWritePastTheEndOfABuiltInArrayFails() {
        // MONEY has 1000 elements, STR has 20000.
        assertFailsWith<VmException> { evaluator.setInt(resolve("MONEY"), 1L, 1000L) }
        assertFailsWith<VmException> { evaluator.setString(resolve("STR"), "x", 20000L) }
    }

    @Test
    fun aNegativeWriteIndexFailsLikeOnePastTheEndAndChangesNothing() {
        val money = resolve("MONEY")
        evaluator.setInt(money, 11L, 0L)
        assertFailsWith<VmException> { evaluator.setInt(money, 22L, -1L) }
        assertFailsWith<VmException> { evaluator.setInt(money, 22L, 1000L) }
        // the one good write is the only thing that happened
        assertEquals(11L, evaluator.getInt(money, 0L))
        assertEquals(0L, evaluator.getInt(money, 1L))
    }

    @Test
    fun a2DBuiltInChecksBothIndicesAndLeavesTheRestAlone() {
        val da = resolve("DA:0:1")
        evaluator.setInt(da, 1L, 0L, 0L)
        evaluator.setInt(da, 2L, 1L, 2L)
        assertFailsWith<VmException> { evaluator.setInt(da, 9L, 0L, 100L) }
        assertFailsWith<VmException> { evaluator.setInt(da, 9L, 100L, 0L) }
        assertFailsWith<VmException> { evaluator.setInt(da, 9L, -1L, 0L) }
        assertEquals(1L, evaluator.getInt(da, 0L, 0L))
        assertEquals(2L, evaluator.getInt(da, 1L, 2L))
        // a read outside reads as its default, as a 1D read does
        assertEquals(0L, evaluator.getInt(da, 0L, 100L))
    }

    @Test
    fun a3DBuiltInChecksEveryIndex() {
        val ta = resolve("TA:0:1:2")
        evaluator.setInt(ta, 5L, 1L, 2L, 3L)
        assertEquals(5L, evaluator.getInt(ta, 1L, 2L, 3L))
        assertFailsWith<VmException> { evaluator.setInt(ta, 6L, 1L, 2L, 100L) }
        assertFailsWith<VmException> { evaluator.setInt(ta, 6L, 1L, 100L, 3L) }
        assertFailsWith<VmException> { evaluator.setInt(ta, 6L, 100L, 2L, 3L) }
        assertFailsWith<VmException> { evaluator.setInt(ta, 6L, -1L, 0L, 0L) }
        assertEquals(5L, evaluator.getInt(ta, 1L, 2L, 3L))
    }

    @Test
    fun aReadOnlyVariableCannotBeWritten() {
        val itemPrice = resolve("ITEMPRICE")
        assertTrue(itemPrice.code.name == "ITEMPRICE")
        assertFailsWith<VmException> { evaluator.setInt(itemPrice, 100L, 0L) }
        assertEquals(0L, evaluator.getInt(itemPrice, 0L))
    }

    @Test
    fun theTypeOfAVariableIsEnforced() {
        assertFailsWith<VmException> { evaluator.getInt(resolve("STR"), 0L) }
        assertFailsWith<VmException> { evaluator.getString(resolve("MONEY"), 0L) }
        assertFailsWith<VmException> { evaluator.setInt(resolve("STR"), 1L, 0L) }
        assertFailsWith<VmException> { evaluator.setString(resolve("MONEY"), "x", 0L) }
    }

    @Test
    fun theArityOfAVariableIsEnforced() {
        assertFailsWith<IllegalArgumentException> { evaluator.getInt(resolve("MONEY")) }
        assertFailsWith<IllegalArgumentException> { evaluator.getInt(resolve("DA:0:1"), 0L) }
    }

    @Test
    fun characterDataSplitsTheCharacterNumberFromTheIndex() {
        yukari()
        val ref = resolve("BASE:0:3")
        assertEquals(0, ref.chara)
        assertEquals(1, ref.arity)
        evaluator.setInt(ref, 1200L, 3L)
        assertEquals(1200L, evaluator.getInt(ref, 3L))
        assertEquals(1200L, store.character("Yukari")!!.integers(VariableCode.BASE)[3])
    }

    @Test
    fun aScalarCharacterVariableUsesIndexZero() {
        yukari()
        val ref = resolve("NO:0")
        assertEquals(0, ref.chara)
        assertEquals(0, ref.arity)
        evaluator.setInt(ref, 7L)
        assertEquals(7L, evaluator.getInt(ref))
    }

    @Test
    fun aReadPastTheEndOfACharacterArrayIsZero() {
        yukari()
        assertEquals(0L, evaluator.getInt(resolve("BASE:0:9999"), 9999L))
        assertEquals("", evaluator.getString(resolve("CSTR:0:9999"), 9999L))
    }

    @Test
    fun aCharacter2DArrayReadsAndWritesItsOwnStorage() {
        yukari()
        // CDFLAG is the only character 2D array Emuera has, 1x1 by default
        evaluator.setInt(resolve("CDFLAG:0:0:0"), 9L, 0L, 0L)
        assertEquals(9L, evaluator.getInt(resolve("CDFLAG:0:0:0"), 0L, 0L))
        // and it is not BASE's array, whatever the code's index happens to be
        assertEquals(0L, evaluator.getInt(resolve("BASE:0:0"), 0L))
        assertFailsWith<VmException> { evaluator.setInt(resolve("CDFLAG:0:0:0"), 9L, 1L, 0L) }
        assertFailsWith<VmException> { evaluator.setInt(resolve("CDFLAG:0:0:0"), 9L, 0L, 1L) }
        assertFailsWith<VmException> { evaluator.setInt(resolve("CDFLAG:0:0:0"), 9L, -1L, 0L) }
        assertEquals(9L, evaluator.getInt(resolve("CDFLAG:0:0:0"), 0L, 0L))
    }

    @Test
    fun aWritePastTheEndOfACharacterArrayFails() {
        yukari()
        assertFailsWith<VmException> { evaluator.setInt(resolve("BASE:0:100"), 1L, 100L) }
        assertFailsWith<VmException> { evaluator.setString(resolve("CSTR:0:100"), "x", 100L) }
    }

    @Test
    fun anUnknownCharacterNumberFails() {
        assertFailsWith<VmException> { evaluator.getInt(resolve("BASE:7:0"), 0L) }
        assertFailsWith<VmException> { evaluator.delChara(7L) }
    }

    @Test
    fun addCharaAppendsCharactersAndNumbersThemFromZero() {
        assertEquals(0L, evaluator.getInt(VariableRef(VariableCode.CHARANUM)))
        assertEquals(0L, evaluator.addChara(0L))
        assertEquals(1L, evaluator.addChara(1L))
        assertEquals(2L, evaluator.getInt(VariableRef(VariableCode.CHARANUM)))
        assertEquals(2, store.characters.size)
    }

    @Test
    fun addCharaGivesTheNewCharacterEmueraDefaultSizesAndBlankValues() {
        assertEquals(0L, evaluator.addChara(0L))
        assertEquals("chara0", evaluator.getString(resolve("NAME:0")))
        assertContentEquals(longArrayOf(100L), evaluator.arraySize(resolve("BASE:0:0")))
        assertContentEquals(longArrayOf(1000L), evaluator.arraySize(resolve("TALENT:0:0")))
        assertContentEquals(longArrayOf(100L), evaluator.arraySize(resolve("CSTR:0:0")))
        // a new character's arrays start at their defaults, as Emuera's CharacterData does
        assertEquals(0L, evaluator.getInt(resolve("BASE:0:0"), 0L))
        assertEquals("", evaluator.getString(resolve("CSTR:0:0"), 0L))
        assertEquals(0L, evaluator.getInt(resolve("NO:0")))
        assertEquals(1L, evaluator.addChara(0L))
    }

    @Test
    fun addCharaLeavesTheExistingCharactersUntouched() {
        evaluator.addChara(0L)
        evaluator.setInt(resolve("BASE:0:0"), 42L, 0L)
        evaluator.addChara(0L)
        assertEquals(42L, evaluator.getInt(resolve("BASE:0:0"), 0L))
        assertEquals(0L, evaluator.getInt(resolve("BASE:1:0"), 0L))
    }

    @Test
    fun addCharaAfterADeleteTakesTheNextNumber() {
        evaluator.addChara(0L)
        evaluator.addChara(0L)
        evaluator.delChara(0L)
        assertEquals(1L, evaluator.addChara(0L))
        assertEquals(2L, evaluator.getInt(VariableRef(VariableCode.CHARANUM)))
    }

    @Test
    fun delCharaRemovesTheCharacterAtItsNumber() {
        evaluator.addChara(0L)
        evaluator.addChara(1L)
        evaluator.setInt(resolve("BASE:1:0"), 42L, 0L)
        evaluator.delChara(0L)
        assertEquals(1L, evaluator.getInt(VariableRef(VariableCode.CHARANUM)))
        // the surviving character moves down: old chara 1 is now chara 0
        assertEquals(42L, evaluator.getInt(resolve("BASE:0:0"), 0L))
    }

    @Test
    fun delCharaDeletesOnlyThatCharacterAndClosesTheGap() {
        repeat(3) { evaluator.addChara(0L) }
        evaluator.setInt(resolve("BASE:0:0"), 10L, 0L)
        evaluator.setInt(resolve("BASE:1:0"), 20L, 0L)
        evaluator.setInt(resolve("BASE:2:0"), 30L, 0L)
        evaluator.setString(resolve("NAME:1"), "Middle")
        evaluator.delChara(1L)
        assertEquals(2L, evaluator.getInt(VariableRef(VariableCode.CHARANUM)))
        assertEquals(10L, evaluator.getInt(resolve("BASE:0:0"), 0L))
        // the later characters move down one, keeping their values
        assertEquals(30L, evaluator.getInt(resolve("BASE:1:0"), 0L))
        assertEquals("chara2", evaluator.getString(resolve("NAME:1")))
        // and the deleted character is gone for good
        assertFailsWith<VmException> { evaluator.getInt(resolve("BASE:2:0"), 0L) }
    }

    @Test
    fun delCharaRejectsANumberNoCharacterHas() {
        evaluator.addChara(0L)
        assertFailsWith<VmException> { evaluator.delChara(1L) }
        assertFailsWith<VmException> { evaluator.delChara(-1L) }
        assertEquals(1L, evaluator.getInt(VariableRef(VariableCode.CHARANUM)))
    }

    @Test
    fun delCharaOnTheOnlyCharacterLeavesNone() {
        evaluator.addChara(0L)
        evaluator.delChara(0L)
        assertEquals(0L, evaluator.getInt(VariableRef(VariableCode.CHARANUM)))
        assertTrue(store.characters.isEmpty())
    }

    @Test
    fun copyCharaCopiesEveryVariable() {
        evaluator.addChara(0L)
        evaluator.addChara(1L)
        evaluator.setInt(resolve("BASE:0:0"), 42L, 0L)
        evaluator.setInt(resolve("BASE:0:1"), 43L, 1L)
        evaluator.setString(resolve("CSTR:0:0"), "hello", 0L)
        evaluator.copyChara(0L, 1L)
        assertEquals(42L, evaluator.getInt(resolve("BASE:1:0"), 0L))
        assertEquals(43L, evaluator.getInt(resolve("BASE:1:1"), 1L))
        assertEquals("hello", evaluator.getString(resolve("CSTR:1:0"), 0L))
        // the source is untouched
        assertEquals(42L, evaluator.getInt(resolve("BASE:0:0"), 0L))
        assertEquals("hello", evaluator.getString(resolve("CSTR:0:0"), 0L))
    }

    @Test
    fun copyCharaCopiesTheScalarCharacterVariablesToo() {
        evaluator.addChara(0L)
        evaluator.addChara(0L)
        evaluator.setString(resolve("NAME:0"), "Yukari")
        evaluator.setString(resolve("CALLNAME:0"), "ゆかり")
        evaluator.setString(resolve("NICKNAME:0"), "隙間")
        evaluator.setString(resolve("MASTERNAME:0"), "主人公")
        evaluator.setInt(resolve("NO:0"), 3L)
        evaluator.setInt(resolve("ISASSI:0"), 1L)
        evaluator.setInt(resolve("TALENT:0:1"), 7L, 1L)
        evaluator.setInt(resolve("CDFLAG:0:0:0"), 9L, 0L, 0L)
        // the target's own values, at indices the source leaves alone
        evaluator.setString(resolve("NAME:1"), "Someone")
        evaluator.setInt(resolve("TALENT:1:1"), 99L, 1L)
        evaluator.setInt(resolve("TALENT:1:2"), 98L, 2L)
        evaluator.copyChara(0L, 1L)

        assertEquals("Yukari", evaluator.getString(resolve("NAME:1")))
        assertEquals("ゆかり", evaluator.getString(resolve("CALLNAME:1")))
        assertEquals("隙間", evaluator.getString(resolve("NICKNAME:1")))
        assertEquals("主人公", evaluator.getString(resolve("MASTERNAME:1")))
        assertEquals(3L, evaluator.getInt(resolve("NO:1")))
        assertEquals(1L, evaluator.getInt(resolve("ISASSI:1")))
        assertEquals(7L, evaluator.getInt(resolve("TALENT:1:1"), 1L))
        assertEquals(9L, evaluator.getInt(resolve("CDFLAG:1:0:0"), 0L, 0L))
        // everything the source left alone became its default on the target
        assertEquals(0L, evaluator.getInt(resolve("TALENT:1:2"), 2L))
        // and the source is untouched
        assertEquals("Yukari", evaluator.getString(resolve("NAME:0")))
        assertEquals(3L, evaluator.getInt(resolve("NO:0")))
    }

    @Test
    fun copyCharaOntoItselfLeavesTheCharacterAsItWas() {
        evaluator.addChara(0L)
        evaluator.setInt(resolve("BASE:0:0"), 42L, 0L)
        evaluator.setString(resolve("NAME:0"), "Yukari")
        evaluator.setInt(resolve("NO:0"), 3L)
        evaluator.copyChara(0L, 0L)
        assertEquals(42L, evaluator.getInt(resolve("BASE:0:0"), 0L))
        assertEquals("Yukari", evaluator.getString(resolve("NAME:0")))
        assertEquals(3L, evaluator.getInt(resolve("NO:0")))
    }

    @Test
    fun copyCharaRejectsACharacterNumberThatDoesNotExist() {
        evaluator.addChara(0L)
        assertFailsWith<VmException> { evaluator.copyChara(0L, 1L) }
        assertFailsWith<VmException> { evaluator.copyChara(1L, 0L) }
        assertFailsWith<VmException> { evaluator.copyChara(-1L, 0L) }
        assertEquals(1L, evaluator.getInt(VariableRef(VariableCode.CHARANUM)))
    }

    @Test
    fun arraySizeReportsEveryDimension() {
        assertContentEquals(longArrayOf(1000L), evaluator.arraySize(resolve("MONEY")))
        assertContentEquals(longArrayOf(10000L), evaluator.arraySize(resolve("FLAG")))
        assertContentEquals(longArrayOf(100L, 100L), evaluator.arraySize(resolve("DA:0:1")))
        assertContentEquals(longArrayOf(100L, 100L, 100L), evaluator.arraySize(resolve("TA:0:1:2")))
        // a scalar has one dimension of length 1
        assertContentEquals(longArrayOf(1L), evaluator.arraySize(VariableRef(VariableCode.CHARANUM)))
    }

    @Test
    fun arraySizeReportsACharacterArray() {
        yukari()
        assertContentEquals(longArrayOf(100L), evaluator.arraySize(resolve("BASE:0:0")))
        assertContentEquals(longArrayOf(100L), evaluator.arraySize(resolve("CSTR:0:0")))
        assertContentEquals(longArrayOf(1L, 1L), evaluator.arraySize(resolve("CDFLAG:0:0:0")))
    }

    @Test
    fun arraySizeReportsAStringArrayAndAScalarCharacterInteger() {
        assertContentEquals(longArrayOf(20000L), evaluator.arraySize(resolve("STR")))
        assertContentEquals(longArrayOf(10000L), evaluator.arraySize(resolve("FLAG")))
        yukari()
        // the scalar character variables report one element, like any scalar
        assertContentEquals(longArrayOf(1L), evaluator.arraySize(resolve("NO:0")))
        assertContentEquals(longArrayOf(1L), evaluator.arraySize(resolve("ISASSI:0")))
        assertContentEquals(longArrayOf(1L), evaluator.arraySize(resolve("NAME:0")))
        assertContentEquals(longArrayOf(1L), evaluator.arraySize(resolve("CALLNAME:0")))
    }

    @Test
    fun arrayClearEmptiesAnArray() {
        evaluator.setInt(resolve("MONEY"), 7L, 0L)
        evaluator.setInt(resolve("MONEY"), 8L, 1L)
        evaluator.arrayClear(resolve("MONEY"), 0L)
        assertEquals(0L, evaluator.getInt(resolve("MONEY"), 0L))
        assertEquals(0L, evaluator.getInt(resolve("MONEY"), 1L))
    }

    @Test
    fun arrayClearEmptiesACharacterArray() {
        yukari()
        evaluator.setInt(resolve("BASE:0:0"), 9L, 0L)
        evaluator.arrayClear(resolve("BASE:0:0"), 0L)
        assertEquals(0L, evaluator.getInt(resolve("BASE:0:0"), 0L))
    }

    @Test
    fun arrayClearEmptiesAStringArray() {
        val str = resolve("STR")
        evaluator.setString(str, "hello", 0L)
        evaluator.setString(str, "world", 1L)
        evaluator.arrayClear(str, 0L)
        assertEquals("", evaluator.getString(str, 0L))
        assertEquals("", evaluator.getString(str, 1L))
    }

    @Test
    fun arrayClearEmptiesA2DAndA3DBuiltInArray() {
        val da = resolve("DA:0:1")
        val ta = resolve("TA:0:1:2")
        evaluator.setInt(da, 1L, 0L, 0L)
        evaluator.setInt(ta, 2L, 0L, 0L, 0L)
        evaluator.arrayClear(da, 0L, 0L)
        evaluator.arrayClear(ta, 0L, 0L, 0L)
        assertEquals(0L, evaluator.getInt(da, 0L, 0L))
        assertEquals(0L, evaluator.getInt(ta, 0L, 0L, 0L))
    }

    @Test
    fun arrayClearEmptiesACharacterStringAnd2DArray() {
        yukari()
        evaluator.setString(resolve("CSTR:0:0"), "hello", 0L)
        evaluator.setInt(resolve("CDFLAG:0:0:0"), 5L, 0L, 0L)
        evaluator.arrayClear(resolve("CSTR:0:0"), 0L)
        evaluator.arrayClear(resolve("CDFLAG:0:0:0"), 0L, 0L)
        assertEquals("", evaluator.getString(resolve("CSTR:0:0"), 0L))
        assertEquals(0L, evaluator.getInt(resolve("CDFLAG:0:0:0"), 0L, 0L))
    }

    @Test
    fun arrayClearResetsAScalarCharacterVariable() {
        yukari()
        evaluator.setInt(resolve("NO:0"), 3L)
        evaluator.setString(resolve("NAME:0"), "Yukari")
        evaluator.arrayClear(resolve("NO:0"))
        evaluator.arrayClear(resolve("NAME:0"))
        assertEquals(0L, evaluator.getInt(resolve("NO:0")))
        assertEquals("", evaluator.getString(resolve("NAME:0")))
    }

    @Test
    fun characterStringsReadAndWrite() {
        yukari()
        val name = resolve("NAME:0")
        assertEquals(0, name.arity)
        evaluator.setString(name, "ゆかり")
        assertEquals("ゆかり", evaluator.getString(name))
        // an unset one reads as empty
        assertEquals("", evaluator.getString(resolve("CALLNAME:0")))
    }

    @Test
    fun charanumTracksTheCharacterCount() {
        assertEquals(0L, evaluator.getInt(VariableRef(VariableCode.CHARANUM)))
        evaluator.addChara(0L)
        assertEquals(1L, evaluator.getInt(VariableRef(VariableCode.CHARANUM)))
    }

    @Test
    fun calcConstantsAreAvailable() {
        assertEquals(Long.MAX_VALUE, evaluator.getInt(VariableRef(VariableCode.__INT_MAX__)))
        assertEquals(Long.MIN_VALUE, evaluator.getInt(VariableRef(VariableCode.__INT_MIN__)))
    }

    @Test
    fun calcWritesAreIgnoredAndCalcStringsReadAsEmpty() {
        val rand = VariableRef(VariableCode.RAND)
        assertEquals(1, rand.arity)
        evaluator.setInt(rand, 999L, 5L)
        assertEquals(0L, evaluator.getInt(rand, 5L))
        assertEquals("", evaluator.getString(VariableRef(VariableCode.GAMEBASE_TITLE)))
    }

    @Test
    fun builtInStringArrayReadsAndWrites() {
        val str = resolve("STR")
        evaluator.setString(str, "hello", 0L)
        assertEquals("hello", evaluator.getString(str, 0L))
    }

    @Test
    fun globalVariablesReachTheStorageEmueraKeepsThemIn() {
        evaluator.setInt(resolve("GLOBAL:0"), 7L, 0L)
        assertEquals(7L, store.globals[0])
        evaluator.setString(resolve("GLOBALS:0"), "hello", 0L)
        assertEquals("hello", store.globalStrings[0])
    }

    // ---- integer arithmetic ----

    @Test
    fun intArithmetic() {
        assertEquals(5L, evaluator.addInt(2L, 3L))
        assertEquals(2L, evaluator.subInt(5L, 3L))
        assertEquals(6L, evaluator.mulInt(2L, 3L))
        assertEquals(3L, evaluator.divInt(6L, 2L))
        assertEquals(1L, evaluator.modInt(5L, 2L))
    }

    @Test
    fun intDivisionByZeroFails() {
        assertFailsWith<VmException> { evaluator.divInt(1L, 0L) }
        assertFailsWith<VmException> { evaluator.modInt(1L, 0L) }
    }

    @Test
    fun intDivisionTruncatesTowardZeroAndTheRemainderTakesTheDividendsSign() {
        assertEquals(-3L, evaluator.divInt(-7L, 2L))
        assertEquals(-1L, evaluator.modInt(-7L, 2L))
        assertEquals(-3L, evaluator.divInt(7L, -2L))
        assertEquals(1L, evaluator.modInt(7L, -2L))
        assertEquals(-2L, evaluator.divInt(-6L, 3L))
        assertEquals(0L, evaluator.modInt(-6L, 3L))
        assertEquals(0L, evaluator.divInt(0L, -5L))
    }

    @Test
    fun intArithmeticWrapsOnOverflowInsteadOfFailing() {
        // Emuera is compiled unchecked, so C# wraps; Kotlin's 64-bit ints wrap the same way.
        assertEquals(Long.MIN_VALUE, evaluator.addInt(Long.MAX_VALUE, 1L))
        assertEquals(Long.MAX_VALUE, evaluator.subInt(Long.MIN_VALUE, 1L))
        assertEquals(-2L, evaluator.mulInt(Long.MAX_VALUE, 2L))
        assertEquals(Long.MIN_VALUE, evaluator.divInt(Long.MIN_VALUE, -1L))
    }

    // ---- string concatenation ----

    @Test
    fun stringConcat() {
        assertEquals("ab", evaluator.concatStrings("a", "b"))
        assertEquals("b", evaluator.concatStrings(null, "b"))
        assertEquals("a", evaluator.concatStrings("a", null))
        assertEquals("", evaluator.concatStrings(null, null))
    }

    // ---- comparison ----

    @Test
    fun comparison() {
        assertTrue(evaluator.compareInts(1L, 2L) < 0)
        assertTrue(evaluator.compareInts(2L, 1L) > 0)
        assertEquals(0, evaluator.compareInts(1L, 1L))
        assertEquals(0, evaluator.compareStrings("x", "x"))
        assertEquals(0, evaluator.compareStrings(null, ""))
        assertTrue(evaluator.compareStrings("a", "b") < 0)
    }
}
