package erajvm.vm

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

/** EraBinaryReader wire format matches Emuera's EraBinaryDataReader — task 7.2. */
@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class EraBinaryReaderTest {

    private fun b(vararg nums: Int): ByteArray = nums.map { it.toByte() }.toByteArray()
    private fun assertBytes(expected: ByteArray, actual: ByteArray) =
        assertTrue(expected.contentEquals(actual), "expected ${expected.toList()} but was ${actual.toList()}")

    @Test
    fun rejectsNonSaveData() {
        assertNull(EraBinaryReader.open(byteArrayOf()))
        assertNull(EraBinaryReader.open(b(0, 0, 0, 0, 0, 0, 0, 0)))
        // wrong version (1809 instead of 1808)
        assertNull(EraBinaryReader.open(b(
            0x89, 0x45, 0x52, 0x41, 0x0D, 0x0A, 0x1A, 0x0A,
            0x11, 0x07, 0x00, 0x00,
            0x00, 0x00, 0x00, 0x00,
        )))
    }

    @Test
    fun headerAndEntriesMatchEmueraFormat() {
        val bytes = EraBinaryWriter.begin(SaveFileType.Normal, 0L, 0L, "test").apply {
            variable("abc", intArrayOf(), SaveValues.Ints(longArrayOf(5)))
            variable("name", intArrayOf(), SaveValues.Strings(arrayOf("hi")))
            eoc()
            eof()
        }.finish()

        // header
        assertBytes(b(
            0x89, 0x45, 0x52, 0x41, 0x0D, 0x0A, 0x1A, 0x0A,
            0x10, 0x07, 0x00, 0x00,
            0x00, 0x00, 0x00, 0x00,
        ), bytes.copyOfRange(0, 16))

        val reader = EraBinaryReader.open(bytes)!!
        assertEquals(SaveFileType.Normal, reader.fileType())
        assertEquals(0L, reader.rawInt64())
        assertEquals(0L, reader.rawInt64())
        assertEquals("test", reader.string())

        val e1 = reader.entry() as SaveEntry.Var
        assertEquals("abc", e1.key)
        assertEquals(listOf(0 to 5L), e1.ints)
        assertFalse(e1.isStr)

        val e2 = reader.entry() as SaveEntry.Var
        assertEquals("name", e2.key)
        assertEquals(listOf(0 to "hi"), e2.strs)
        assertTrue(e2.isStr)

        assertEquals(SaveEntry.Eoc, reader.entry())
        assertEquals(SaveEntry.Eof, reader.entry())
        assertTrue(reader.atEnd())
    }

    @Test
    fun rawInt64Roundtrip() {
        val bytes = EraBinaryWriter.begin(SaveFileType.Normal, 0x0102030405060708, 0L, "").apply {
            eof()
        }.finish()

        val reader = EraBinaryReader.open(bytes)!!
        reader.fileType()
        assertEquals(0x0102030405060708, reader.rawInt64())
        assertEquals(0L, reader.rawInt64())
        assertEquals("", reader.string())
        assertEquals(SaveEntry.Eof, reader.entry())
    }

    @Test
    fun zipRoundtrip() {
        val bytes = EraBinaryWriter.begin(SaveFileType.Normal, 42L, 7L, "comment", zip = true).apply {
            variable("v", intArrayOf(), SaveValues.Ints(longArrayOf(99)))
            eoc()
            eof()
        }.finish()

        val reader = EraBinaryReader.open(bytes)!!
        assertEquals(SaveFileType.Normal, reader.fileType())
        assertEquals(42L, reader.rawInt64())
        assertEquals(7L, reader.rawInt64())
        assertEquals("comment", reader.string())
        val v = reader.entry() as SaveEntry.Var
        assertEquals("v", v.key)
        assertEquals(listOf(0 to 99L), v.ints)
        assertEquals(SaveEntry.Eoc, reader.entry())
        assertEquals(SaveEntry.Eof, reader.entry())
    }

    @Test
    fun knownBytesIntArray() {
        // DAY[1] = 5: kind 0x01, key "DAY" (6 bytes UTF-16), dim 1, value 5, end of data
        val bytes = EraBinaryWriter.begin(SaveFileType.Normal, 0L, 0L, "").apply {
            variable("DAY", intArrayOf(1), SaveValues.Ints(longArrayOf(5)))
            eof()
        }.finish()

        val reader = EraBinaryReader.open(bytes)!!
        reader.fileType()
        reader.rawInt64()
        reader.rawInt64()
        reader.string()
        val entry = reader.entry() as SaveEntry.Var
        assertEquals(listOf(1), entry.dims)
        assertEquals(listOf(0 to 5L), entry.ints)
        assertFalse(entry.isStr)
        assertEquals(SaveEntry.Eof, reader.entry())
    }

    @Test
    fun arrayRoundtrip3D() {
        val values = LongArray(3 * 4 * 5)
        values[7] = 1
        values[13] = -70000
        values[59] = Long.MAX_VALUE

        val bytes = EraBinaryWriter.begin(SaveFileType.Normal, 0L, 0L, "").apply {
            variable("A", intArrayOf(3, 4, 5), SaveValues.Ints(values))
            eof()
        }.finish()

        val reader = EraBinaryReader.open(bytes)!!
        reader.fileType()
        reader.rawInt64()
        reader.rawInt64()
        reader.string()
        val entry = reader.entry() as SaveEntry.Var
        assertEquals(listOf(3, 4, 5), entry.dims)
        assertEquals(listOf(7 to 1L, 13 to -70000L, 59 to Long.MAX_VALUE), entry.ints)
        assertEquals(SaveEntry.Eof, reader.entry())
    }

    @Test
    fun stringArrayRoundtrip2D() {
        val values = arrayOfNulls<String>(12)
        values[0] = "a"
        values[11] = "名前"

        val bytes = EraBinaryWriter.begin(SaveFileType.Normal, 0L, 0L, "").apply {
            variable("S", intArrayOf(4, 3), SaveValues.Strings(values))
            eof()
        }.finish()

        val reader = EraBinaryReader.open(bytes)!!
        reader.fileType()
        reader.rawInt64()
        reader.rawInt64()
        reader.string()
        val entry = reader.entry() as SaveEntry.Var
        assertTrue(entry.isStr)
        assertEquals(listOf(4, 3), entry.dims)
        assertEquals(listOf(0 to "a", 11 to "名前"), entry.strs)
    }

    @Test
    fun scalarStringRoundtrip() {
        val bytes = EraBinaryWriter.begin(SaveFileType.Normal, 0L, 0L, "").apply {
            variable("name", intArrayOf(), SaveValues.Strings(arrayOf("霊夢")))
            eof()
        }.finish()

        val reader = EraBinaryReader.open(bytes)!!
        reader.fileType()
        reader.rawInt64()
        reader.rawInt64()
        reader.string()
        val entry = reader.entry() as SaveEntry.Var
        assertTrue(entry.dims.isEmpty())
        assertEquals(listOf(0 to "霊夢"), entry.strs)
    }

    @Test
    fun mapRoundtrip() {
        val bytes = EraBinaryWriter.begin(SaveFileType.Normal, 0L, 0L, "").apply {
            map("mymap", listOf("key1" to "val1", "key2" to "val2"))
            eof()
        }.finish()

        val reader = EraBinaryReader.open(bytes)!!
        reader.fileType()
        reader.rawInt64()
        reader.rawInt64()
        reader.string()
        val entry = reader.entry()
        assertTrue(entry is SaveEntry.Map)
        val m = entry as SaveEntry.Map
        assertEquals("mymap", m.key)
        assertEquals(listOf("key1" to "val1", "key2" to "val2"), m.pairs)
    }

    @Test
    fun xmlRoundtrip() {
        val bytes = EraBinaryWriter.begin(SaveFileType.Normal, 0L, 0L, "").apply {
            xml("myxml", "<doc><x>1</x></doc>")
            eof()
        }.finish()

        val reader = EraBinaryReader.open(bytes)!!
        reader.fileType()
        reader.rawInt64()
        reader.rawInt64()
        reader.string()
        val entry = reader.entry()
        assertTrue(entry is SaveEntry.Xml)
        val x = entry as SaveEntry.Xml
        assertEquals("myxml", x.key)
        assertEquals("<doc><x>1</x></doc>", x.xml)
    }

    @Test
    fun dtRoundtrip() {
        val bytes = EraBinaryWriter.begin(SaveFileType.Normal, 0L, 0L, "").apply {
            dt("mydt", "<schema/>", "<data/>")
            eof()
        }.finish()

        val reader = EraBinaryReader.open(bytes)!!
        reader.fileType()
        reader.rawInt64()
        reader.rawInt64()
        reader.string()
        val entry = reader.entry()
        assertTrue(entry is SaveEntry.Dt)
        val d = entry as SaveEntry.Dt
        assertEquals("mydt", d.key)
        assertEquals("<schema/>", d.schema)
        assertEquals("<data/>", d.data)
    }

    @Test
    fun separatorAndEoc() {
        val bytes = EraBinaryWriter.begin(SaveFileType.CharVar, 0L, 0L, "").apply {
            variable("v", intArrayOf(), SaveValues.Ints(longArrayOf(1)))
            separator()
            eoc()
            eof()
        }.finish()

        val reader = EraBinaryReader.open(bytes)!!
        reader.fileType()
        reader.rawInt64()
        reader.rawInt64()
        reader.string()
        val entry = reader.entry() as SaveEntry.Var
        assertEquals(1L, entry.ints.single().second)
        assertEquals(SaveEntry.Separator, reader.entry())
        assertEquals(SaveEntry.Eoc, reader.entry())
        assertEquals(SaveEntry.Eof, reader.entry())
    }

    @Test
    fun longStringUsesMultibyteLength() {
        val long = "x".repeat(200)
        val bytes = EraBinaryWriter.begin(SaveFileType.Global, 1L, 2L, long).apply {
            eof()
        }.finish()

        val reader = EraBinaryReader.open(bytes)!!
        reader.fileType()
        assertEquals(1L, reader.rawInt64())
        assertEquals(2L, reader.rawInt64())
        assertEquals(long, reader.string())
        assertEquals(SaveEntry.Eof, reader.entry())
    }

    @Test
    fun malformedDataThrows() {
        val bytes = EraBinaryWriter.begin(SaveFileType.Normal, 0L, 0L, "").apply { eof() }.finish()
        // header + fileType + gameCode intact, but truncated mid-gameVersion
        val truncated = bytes.copyOfRange(0, 26)
        val reader = EraBinaryReader.open(truncated)!!
        reader.fileType()
        reader.rawInt64()
        assertFailsWith<IllegalArgumentException> { reader.rawInt64() }
    }
}
