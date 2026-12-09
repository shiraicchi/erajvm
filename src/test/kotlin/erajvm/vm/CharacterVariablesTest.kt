package erajvm.vm

import java.util.concurrent.TimeUnit.SECONDS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import org.junit.jupiter.api.Timeout

/** Per-character variable access (task 3.4). */
@Timeout(value = 10, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class CharacterVariablesTest {
    // 10 seconds: pure data checks, no instruction execution.

    @Test
    fun `a code picks the array Emuera keeps it in`() {
        val character = CharacterVariables()
        assertSame(character.data.dataIntegerArray[VariableCode.BASE.index], character.integers(VariableCode.BASE))
        assertSame(character.data.dataStringArray[VariableCode.CSTR.index], character.strings(VariableCode.CSTR))
        assertSame(character.data.dataIntegerArray2D[VariableCode.CDFLAG.index], character.integers2D(VariableCode.CDFLAG))
    }

    @Test
    fun `integer and string arrays default to their Emuera sizes`() {
        val character = CharacterVariables()
        assertEquals(100, character.integerLength(VariableCode.BASE))
        assertEquals(1000, character.integerLength(VariableCode.TALENT))
        assertEquals(1000, character.integerLength(VariableCode.CFLAG))
        assertEquals(200, character.integerLength(VariableCode.JUEL))
        assertEquals(200, character.integerLength(VariableCode.GOTJUEL))
        assertEquals(100, character.stringLength(VariableCode.CSTR))
    }

    @Test
    fun `a 1D integer variable reads and writes by index`() {
        val character = CharacterVariables()
        assertEquals(0L, character.intAt(VariableCode.BASE, 0))
        character.setInt(VariableCode.BASE, 0, 1200L)
        character.setInt(VariableCode.BASE, 1, 800L)
        assertEquals(1200L, character.intAt(VariableCode.BASE, 0))
        assertEquals(800L, character.intAt(VariableCode.BASE, 1))
    }

    @Test
    fun `a read past the end of a character array is zero, as Emuera's size keeps it in range`() {
        val character = CharacterVariables()
        assertEquals(0L, character.intAt(VariableCode.BASE, 9999))
        assertEquals("", character.stringAt(VariableCode.CSTR, 9999))
    }

    @Test
    fun `a write past the end of a character array fails`() {
        val character = CharacterVariables()
        assertFailsWith<VmException> { character.setInt(VariableCode.BASE, 100, 1L) }
        assertFailsWith<VmException> { character.setString(VariableCode.CSTR, 100, "x") }
    }

    @Test
    fun `a 1D string variable reads unset as empty`() {
        val character = CharacterVariables()
        assertEquals("", character.stringAt(VariableCode.CSTR, 0))
        character.setString(VariableCode.CSTR, 0, "母親")
        assertEquals("母親", character.stringAt(VariableCode.CSTR, 0))
    }

    @Test
    fun `the scalar character variables are available by name`() {
        val character = CharacterVariables()
        assertEquals(0L, character.no)
        character.no = 12L
        assertEquals(12L, character.no)
        assertEquals(12L, character.data.dataInteger[VariableCode.NO.index])
        assertEquals(0L, character.isAssi)
        character.isAssi = 1L
        assertNull(character.name)
        character.name = "Yukari"
        assertEquals("Yukari", character.name)
        character.callName = "ゆかり"
        assertEquals("ゆかり", character.callName)
    }

    @Test
    fun `two characters do not share their arrays`() {
        val first = CharacterVariables()
        val second = CharacterVariables()
        first.setInt(VariableCode.TALENT, 0, 1L)
        assertEquals(1L, first.intAt(VariableCode.TALENT, 0))
        assertEquals(0L, second.intAt(VariableCode.TALENT, 0))
    }
}