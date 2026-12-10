package erajvm.vm

import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.GZIPOutputStream

/**
 * Emuera's binary save writer (`EraBinaryDataWriter`, `Runtime/Utils/EraBinaryDataWriter.cs`),
 * so saves made here load in Emuera and the other way round.
 *
 * Wire format (version 1808, little-endian throughout), mirroring
 * `references/emuera-tty/src/vm/erasav.rs`:
 *
 *   u64  magic        0x0A1A0A0D41524589 ("ERA" + PNG-like tail)
 *   u32  version      1808
 *   u32  extraCount   0  (plus that many u32)
 *   body:
 *     u8   fileType   0=Normal, 1=Global, 2=Var, 3=CharVar
 *     i64  gameCode
 *     i64  gameVersion
 *     string comment  .NET style: 7-bit varint byte count, then UTF-16LE
 *     entries … terminated by 0xFF (EOF) / 0xFE (EOC)
 *
 * Integers are compressed: 0..=0xCF as one byte, else 0xD0+i16LE / 0xD1+i32LE / 0xD2+i64LE.
 * Arrays store their lengths, then values with runs of zeros replaced by counts.
 * Strings inside arrays are prefixed with 0xD8.
 *
 * Call [begin] to start a body, add entries with [variable]/[map]/[xml]/[dt] and
 * the [separator]/[eoc]/[eof] markers, then [finish] to get the complete file bytes.
 */
class EraBinaryWriter private constructor(
    private val body: ByteArrayOutputStream,
    private val zip: Boolean
) {

    companion object {
        const val HEADER: Long = 0x0A1A0A0D41524589
        const val ZIP_HEADER: Long = 0x0A50495A41524589
        const val VERSION: Int = 1808

        // Entry kinds (EraSaveDataType)
        private const val INT = 0x00.toByte()
        private const val INT_ARRAY = 0x01.toByte()
        private const val INT_ARRAY_2D = 0x02.toByte()
        private const val INT_ARRAY_3D = 0x03.toByte()
        private const val STR = 0x10.toByte()
        private const val STR_ARRAY = 0x11.toByte()
        private const val STR_ARRAY_2D = 0x12.toByte()
        private const val STR_ARRAY_3D = 0x13.toByte()
        private const val MAP = 0x20.toByte()
        private const val XML = 0x21.toByte()
        private const val DT = 0x22.toByte()
        private const val SEPARATOR = 0xFD.toByte()
        private const val EOC = 0xFE.toByte()
        private const val EOF = 0xFF.toByte()

        // Compression markers inside array data (Ebdb)
        private const val B_MAX_BYTE = 0xCF
        private const val B_INT16 = 0xD0
        private const val B_INT32 = 0xD1
        private const val B_INT64 = 0xD2
        private const val B_STRING = 0xD8
        private const val B_EOA1 = 0xE0
        private const val B_EOA2 = 0xE1
        private const val B_ZERO = 0xF0
        private const val B_ZERO_A1 = 0xF1
        private const val B_ZERO_A2 = 0xF2
        private const val B_EOD = 0xFF

        /** Starts a save body: file type, game code, game version, comment. */
        fun begin(
            fileType: SaveFileType,
            gameCode: Long,
            gameVersion: Long,
            comment: String,
            zip: Boolean = false,
        ): EraBinaryWriter {
            val out = ByteArrayOutputStream()
            out.write(fileType.ordinal.toInt())
            writeRawInt64(out, gameCode)
            writeRawInt64(out, gameVersion)
            writeString(out, comment)
            return EraBinaryWriter(out, zip)
        }
    }

    /** Appends an uncompressed little-endian i64 (header fields, character counts). */
    fun rawInt64(v: Long) {
        writeRawInt64(body, v)
    }

    /** A .NET-style string: 7-bit varint byte count, then UTF-16LE. */
    fun string(s: String) {
        writeString(body, s)
    }

    fun separator() {
        body.write(SEPARATOR.toInt())
    }

    fun eoc() {
        body.write(EOC.toInt())
    }

    fun eof() {
        body.write(EOF.toInt())
    }

    /**
     * One variable entry. `dims` empty means a scalar; up to 3 dims.
     * Missing elements are saved as 0 / "" and are run-length compressed.
     */
    fun variable(key: String, dims: IntArray, values: SaveValues) {
        val kind = when (values) {
            is SaveValues.Ints -> when (dims.size) {
                0 -> INT
                1 -> INT_ARRAY
                2 -> INT_ARRAY_2D
                else -> INT_ARRAY_3D
            }
            is SaveValues.Strings -> when (dims.size) {
                0 -> STR
                1 -> STR_ARRAY
                2 -> STR_ARRAY_2D
                else -> STR_ARRAY_3D
            }
        }
        body.write(kind.toInt())
        writeString(body, key)

        if (dims.isEmpty()) {
            when (values) {
                is SaveValues.Ints -> writeInt(body, values.values.getOrElse(0) { 0L })
                is SaveValues.Strings -> writeString(body, values.values.getOrNull(0) ?: "")
            }
            return
        }

        // Shape as Emuera sees it: at most 3 dims (deeper ones folded in)
        val d = dims.toList().toMutableList()
        while (d.size > 3) {
            val last = d.removeAt(d.lastIndex)
            d[d.lastIndex] *= last
        }
        for (n in d) {
            writeRawInt32(body, n.toLong())
        }

        val total = d.fold(1) { acc, i -> acc * i }
        val isZero: (Int) -> Boolean = when (values) {
            is SaveValues.Ints -> { i -> i < 0 || i >= values.values.size || values.values[i] == 0L }
            is SaveValues.Strings -> {
                { i -> i < 0 || i >= values.values.size || values.values[i] == null || values.values[i]!!.isEmpty() }
            }
        }
        val put = { i: Int ->
            when (values) {
                is SaveValues.Ints -> writeInt(body, values.values[i])
                is SaveValues.Strings -> {
                    body.write(B_STRING.toInt())
                    writeString(body, values.values[i] ?: "")
                }
            }
        }

        when (d.size) {
            1 -> writeArray1D(body, d[0], total, isZero, put)
            2 -> writeArray2D(body, d[0], d[1], total, isZero, put)
            else -> writeArray3D(body, d[0], d[1], d[2], total, isZero, put)
        }
        body.write(B_EOD.toInt())
    }

    /** Emuera-EM string map (MAP_*). */
    fun map(key: String, pairs: List<Pair<String, String>>) {
        body.write(MAP.toInt())
        writeString(body, key)
        writeRawInt32(body, pairs.size.toLong())
        for ((k, v) in pairs) {
            writeString(body, k)
            writeString(body, v)
        }
    }

    /** Emuera-EM XML document (XML_DOCUMENT). */
    fun xml(key: String, xml: String) {
        body.write(XML.toInt())
        writeString(body, key)
        writeString(body, xml)
    }

    /** Emuera-EM data table (schema + data as XML). */
    fun dt(key: String, schema: String, data: String) {
        body.write(DT.toInt())
        writeString(body, key)
        writeString(body, schema)
        writeString(body, data)
    }

    /** Header + body, the body gzip-compressed when [zip] was set at [begin]. */
    fun finish(): ByteArray {
        val out = ByteArrayOutputStream()
        writeRawInt64(out, if (zip) ZIP_HEADER else HEADER)
        writeRawInt32(out, VERSION.toLong())
        writeRawInt32(out, 0L)
        val bodyBytes = body.toByteArray()
        if (zip) {
            val gz = ByteArrayOutputStream()
            GZIPOutputStream(gz).use { it.write(bodyBytes) }
            out.write(gz.toByteArray())
        } else {
            out.write(bodyBytes)
        }
        return out.toByteArray()
    }
}

/** A variable's saved values: integers or strings, dense and indexed by flat index. */
sealed class SaveValues {
    data class Ints(val values: LongArray) : SaveValues()
    data class Strings(val values: Array<String?>) : SaveValues()
}

/** The kind of save file (EraSaveFileType). */
enum class SaveFileType { Normal, Global, Var, CharVar }

// ================================================================ private helpers

private fun writeRawInt64(out: OutputStream, v: Long) {
    out.write((v and 0xFF).toInt())
    out.write((v ushr 8 and 0xFF).toInt())
    out.write((v ushr 16 and 0xFF).toInt())
    out.write((v ushr 24 and 0xFF).toInt())
    out.write((v ushr 32 and 0xFF).toInt())
    out.write((v ushr 40 and 0xFF).toInt())
    out.write((v ushr 48 and 0xFF).toInt())
    out.write((v ushr 56 and 0xFF).toInt())
}

private fun writeRawInt32(out: OutputStream, v: Long) {
    out.write((v and 0xFF).toInt())
    out.write((v ushr 8 and 0xFF).toInt())
    out.write((v ushr 16 and 0xFF).toInt())
    out.write((v ushr 24 and 0xFF).toInt())
}

/** Compressed integer (`m_WriteInt`): 0..=0xCF as one byte, else marker + LE bytes. */
private fun writeInt(out: OutputStream, v: Long) {
    if (v in 0L..0xCF) {
        out.write(v.toInt())
    } else if (v >= Short.MIN_VALUE.toLong() && v <= Short.MAX_VALUE.toLong()) {
        out.write(B_INT16)
        out.write((v and 0xFF).toInt())
        out.write((v ushr 8 and 0xFF).toInt())
    } else if (v >= Int.MIN_VALUE.toLong() && v <= Int.MAX_VALUE.toLong()) {
        out.write(B_INT32)
        out.write((v and 0xFF).toInt())
        out.write((v ushr 8 and 0xFF).toInt())
        out.write((v ushr 16 and 0xFF).toInt())
        out.write((v ushr 24 and 0xFF).toInt())
    } else {
        out.write(B_INT64)
        writeRawInt64(out, v)
    }
}

/** A .NET-style string: 7-bit varint byte count, then UTF-16LE. */
private fun writeString(out: OutputStream, s: String) {
    val units = s.toByteArray(StandardCharsets.UTF_16LE)
    var n = units.size
    while (true) {
        var b = (n and 0x7F).toInt()
        n = n ushr 7
        if (n == 0) {
            out.write(b)
            break
        }
        out.write(b or 0x80)
    }
    out.write(units)
}

private const val B_INT16 = 0xD0
private const val B_INT32 = 0xD1
private const val B_INT64 = 0xD2
private const val B_STRING = 0xD8
private const val B_EOA1 = 0xE0
private const val B_EOA2 = 0xE1
private const val B_ZERO = 0xF0
private const val B_ZERO_A1 = 0xF1
private const val B_ZERO_A2 = 0xF2
private const val B_EOD = 0xFF

private fun writeArray1D(
    out: OutputStream,
    l0: Int,
    total: Int,
    isZero: (Int) -> Boolean,
    put: (Int) -> Unit,
) {
    var zeros = 0
    for (i in 0 until total) {
        if (isZero(i)) {
            zeros++
        } else {
            if (zeros > 0) {
                out.write(B_ZERO)
                writeInt(out, zeros.toLong())
                zeros = 0
            }
            put(i)
        }
    }
}

private fun writeArray2D(
    out: OutputStream,
    l0: Int,
    l1: Int,
    total: Int,
    isZero: (Int) -> Boolean,
    put: (Int) -> Unit,
) {
    var zeros = 0
    var zeroRows = 0
    for (x in 0 until l0) {
        for (y in 0 until l1) {
            val i = x * l1 + y
            if (isZero(i)) {
                zeros++
            } else {
                if (zeroRows > 0) {
                    out.write(B_ZERO_A1)
                    writeInt(out, zeroRows.toLong())
                    zeroRows = 0
                }
                if (zeros > 0) {
                    out.write(B_ZERO)
                    writeInt(out, zeros.toLong())
                    zeros = 0
                }
                put(i)
            }
        }
        if (zeros == l1) {
            zeroRows++
        } else {
            out.write(B_EOA1)
        }
        zeros = 0
    }
}

private fun writeArray3D(
    out: OutputStream,
    l0: Int,
    l1: Int,
    l2: Int,
    total: Int,
    isZero: (Int) -> Boolean,
    put: (Int) -> Unit,
) {
    var zeros = 0
    var zeroRows = 0
    var zeroPlanes = 0
    for (x in 0 until l0) {
        for (y in 0 until l1) {
            for (z in 0 until l2) {
                val i = (x * l1 + y) * l2 + z
                if (isZero(i)) {
                    zeros++
                } else {
                    if (zeroPlanes > 0) {
                        out.write(B_ZERO_A2)
                        writeInt(out, zeroPlanes.toLong())
                        zeroPlanes = 0
                    }
                    if (zeroRows > 0) {
                        out.write(B_ZERO_A1)
                        writeInt(out, zeroRows.toLong())
                        zeroRows = 0
                    }
                    if (zeros > 0) {
                        out.write(B_ZERO)
                        writeInt(out, zeros.toLong())
                        zeros = 0
                    }
                    put(i)
                }
            }
            if (zeros == l2) {
                zeroRows++
            } else {
                out.write(B_EOA1)
            }
            zeros = 0
        }
        if (zeroRows == l1) {
            zeroPlanes++
        } else {
            out.write(B_EOA2)
        }
        zeroRows = 0
    }
}
