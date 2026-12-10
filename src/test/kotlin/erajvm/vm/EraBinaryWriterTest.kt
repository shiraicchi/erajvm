package erajvm.vm

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

/** EraBinaryWriter wire format matches Emuera's EraBinaryDataWriter — task 7.1. */
@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class EraBinaryWriterTest {

    private fun b(vararg nums: Int): ByteArray = nums.map { it.toByte() }.toByteArray()
    private fun assertBytes(expected: ByteArray, actual: ByteArray) =
        assertTrue(expected.contentEquals(actual), "expected ${expected.toList()} but was ${actual.toList()}")

    @Test
    fun headerAndScalarEntriesMatchEmueraFormat() {
        val bytes = EraBinaryWriter.begin(SaveFileType.Normal, 0L, 0L, "test").apply {
            variable("abc", intArrayOf(), SaveValues.Ints(longArrayOf(5)))
            variable("name", intArrayOf(), SaveValues.Strings(arrayOf("hi")))
            eoc()
            eof()
        }.finish()

        // u64 magic LE, u32 version 1808, u32 extra 0
        assertBytes(b(
            0x89, 0x45, 0x52, 0x41, 0x0D, 0x0A, 0x1A, 0x0A,
            0x10, 0x07, 0x00, 0x00,
            0x00, 0x00, 0x00, 0x00,
        ), bytes.copyOfRange(0, 16))

        // whole body: fileType, gameCode, gameVersion, comment, then entries + EOC + EOF
        assertBytes(b(
            0x00, // fileType Normal
            0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, // gameCode
            0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, // gameVersion
            0x08, 0x74, 0x00, 0x65, 0x00, 0x73, 0x00, 0x74, 0x00, // comment "test"
            0x00, // INT
            0x06, 0x61, 0x00, 0x62, 0x00, 0x63, 0x00, // "abc"
            0x05, // 5
            0x10, // STR
            0x08, 0x6e, 0x00, 0x61, 0x00, 0x6d, 0x00, 0x65, 0x00, // "name"
            0x04, 0x68, 0x00, 0x69, 0x00, // "hi"
            0xFE, // EOC
            0xFF, // EOF
        ), bytes.copyOfRange(16, bytes.size))
    }

    @Test
    fun rawInt64IsLittleEndian() {
        val bytes = EraBinaryWriter.begin(SaveFileType.Normal, 0L, 0L, "").apply {
            rawInt64(0x0102030405060708)
            eof()
        }.finish()

        // body: fileType(16), gameCode(17-24), gameVersion(25-32), comment varint(33),
        // rawInt64 LE at 34-41, EOF at 42
        assertBytes(b(0x08, 0x07, 0x06, 0x05, 0x04, 0x03, 0x02, 0x01),
            bytes.copyOfRange(34, 42))
    }

    @Test
    fun zipUsesZipHeader() {
        val zipped = EraBinaryWriter.begin(SaveFileType.Normal, 0L, 0L, "", zip = true).apply { eof() }.finish()
        val plain = EraBinaryWriter.begin(SaveFileType.Normal, 0L, 0L, "").apply { eof() }.finish()

        assertEquals(0x0A50495A41524589L, headerAsLong(zipped))
        assertEquals(0x0A1A0A0D41524589L, headerAsLong(plain))
        assertEquals(1808, versionAsInt(plain))
    }

    private fun headerAsLong(bytes: ByteArray): Long {
        var v = 0L
        repeat(8) { i ->
            v = v or ((bytes[i].toInt() and 0xFF).toLong() shl (i * 8))
        }
        return v
    }

    private fun versionAsInt(bytes: ByteArray): Int =
        (bytes[8].toInt() and 0xFF) or
            ((bytes[9].toInt() and 0xFF) shl 8) or
            ((bytes[10].toInt() and 0xFF) shl 16) or
            ((bytes[11].toInt() and 0xFF) shl 24)
}
