package erajvm.vm

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

/** EraTextReader matches Emuera's EraDataReader — task 7.3. */
@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class EraTextReaderTest {

    @Test
    fun looksLikeDetectsTextSave() {
        assertTrue(EraTextReader.looksLike("123\n1000\ncomment".toByteArray()))
        assertTrue(EraTextReader.looksLike("-5\n1000\ncomment".toByteArray()))
        assertTrue(!EraTextReader.looksLike(byteArrayOf(0, 1)))
        assertTrue(!EraTextReader.looksLike("abc\n1000\ncomment".toByteArray()))
    }

    @Test
    fun headerParsesFirstThreeLines() {
        val (code, version, comment) = EraTextReader.header("123\n1000\na comment\n".toByteArray())
        assertEquals(123L, code)
        assertEquals(1000L, version)
        assertEquals("a comment", comment)
    }

    @Test
    fun readIntAndString() {
        val reader = EraTextReader.create(listOf("42", "hello"))
        assertEquals(42L, reader.readInt())
        assertEquals("hello", reader.readString())
    }

    @Test
    fun readIntArrayUntilFinisher() {
        val reader = EraTextReader.create(listOf("1", "0", "3", "__FINISHED"))
        assertEquals(listOf(1L, 0L, 3L), reader.readIntArray().toList())
    }

    @Test
    fun readEmptyIntArray() {
        val reader = EraTextReader.create(listOf("__FINISHED"))
        assertEquals(emptyList<Long>(), reader.readIntArray().toList())
    }

    @Test
    fun readStringArrayUntilFinisher() {
        val reader = EraTextReader.create(listOf("a", "", "c", "__FINISHED"))
        assertEquals(listOf("a", "", "c"), reader.readStringArray())
    }

    @Test
    fun seekEmuStartFindsMarker() {
        val reader = EraTextReader.create(listOf("garbage", "__EMUERA_1808_STRAT__", "more"))
        assertEquals(1808, reader.seekEmuStart())
        assertEquals("more", reader.readString())
    }

    @Test
    fun seekEmuStartFinds1700Marker() {
        val reader = EraTextReader.create(listOf("__EMUERA_STRAT__"))
        assertEquals(1700, reader.seekEmuStart())
    }

    @Test
    fun seekEmuStartReturnsNullWhenAbsent() {
        val reader = EraTextReader.create(listOf("a", "b", "c"))
        assertEquals(null, reader.seekEmuStart())
    }

    @Test
    fun readStringExtendedUntilSeparator() {
        val reader = EraTextReader.create(listOf("DAY:7", "MONEY:500", "__EMU_SEPARATOR__"))
        assertEquals(mapOf("DAY" to "7", "MONEY" to "500"), reader.readStringExtended())
    }

    @Test
    fun readInt64ExtendedUntilSeparator() {
        val reader = EraTextReader.create(listOf("DAY:7", "MONEY:500", "__EMU_SEPARATOR__"))
        assertEquals(mapOf("DAY" to 7L, "MONEY" to 500L), reader.readInt64Extended())
    }

    @Test
    fun readInt64ArrayExtendedUntilSeparator() {
        val reader = EraTextReader.create(listOf(
            "FLAG", "1", "0", "3", "__FINISHED",
            "ITEM", "5", "__FINISHED",
            "__EMU_SEPARATOR__",
        ))
        val result = reader.readInt64ArrayExtended()
        assertEquals(2, result.size)
        assertEquals(listOf(1L, 0L, 3L), result["FLAG"]!!.toList())
        assertEquals(listOf(5L), result["ITEM"]!!.toList())
    }

    @Test
    fun readStringArrayExtendedUntilSeparator() {
        val reader = EraTextReader.create(listOf(
            "SAVESTR", "saved", "", "__FINISHED",
            "__EMU_SEPARATOR__",
        ))
        assertEquals(mapOf("SAVESTR" to listOf("saved", "")), reader.readStringArrayExtended())
    }

    @Test
    fun readInt64Array2DExtended() {
        val reader = EraTextReader.create(listOf(
            "DAY", "1,2", "", "4,5", "__FINISHED",
            "__EMU_SEPARATOR__",
        ))
        val result = reader.readInt64Array2DExtended()
        assertEquals(1, result.size)
        assertEquals(listOf(listOf(1L, 2L), emptyList(), listOf(4L, 5L)), result["DAY"]!!.map { it.toList() })
    }

    @Test
    fun readInt64Array3DExtended() {
        val reader = EraTextReader.create(listOf(
            "BASE", "0{", "1,2", "", "}", "1{", "", "3,4", "}", "__FINISHED",
            "__EMU_SEPARATOR__",
        ))
        val result = reader.readInt64Array3DExtended()
        assertEquals(1, result.size)
        assertEquals(listOf(
            listOf(listOf(1L, 2L), emptyList()),
            listOf(emptyList(), listOf(3L, 4L)),
        ), result["BASE"]!!.map { plane -> plane.map { row -> row.toList() } })
    }

    @Test
    fun malformedDataThrows() {
        val reader = EraTextReader.create(listOf("not a number"))
        assertFailsWith<IllegalArgumentException> { reader.readInt() }
    }

    @Test
    fun missingColonThrows() {
        val reader = EraTextReader.create(listOf("no colon here", "__EMU_SEPARATOR__"))
        assertFailsWith<IllegalArgumentException> { reader.readStringExtended() }
    }

    @Test
    fun truncatedArrayThrows() {
        val reader = EraTextReader.create(listOf("1", "2"))
        assertFailsWith<IllegalArgumentException> { reader.readIntArray() }
    }
}
