package erajvm.vm

import java.io.ByteArrayInputStream
import java.util.zip.GZIPInputStream

/**
 * Emuera's binary save reader (`EraBinaryDataReader`, `Runtime/Utils/EraBinaryDataReader.cs`),
 * so saves made by Emuera (or by [EraBinaryWriter]) can be loaded here.
 *
 * Mirrors `references/emuera-tty/src/vm/erasav.rs` `Reader`.
 *
 * Call [open] to parse the header (validating magic, version, extra count,
 * and decompressing gzip bodies under ZIP_HEADER), then [fileType],
 * [rawInt64], [string], and [entry] to walk the body's entries.
 */
class EraBinaryReader private constructor(
    private val b: ByteArray,
    private var p: Int,
) {
    companion object {
        const val HEADER: Long = 0x0A1A0A0D41524589
        const val ZIP_HEADER: Long = 0x0A50495A41524589
        const val VERSION: Int = 1808

        private const val INT = 0x00
        private const val INT_ARRAY = 0x01
        private const val INT_ARRAY_2D = 0x02
        private const val INT_ARRAY_3D = 0x03
        private const val STR = 0x10
        private const val STR_ARRAY = 0x11
        private const val STR_ARRAY_2D = 0x12
        private const val STR_ARRAY_3D = 0x13
        private const val MAP = 0x20
        private const val XML = 0x21
        private const val DT = 0x22
        private const val SEPARATOR = 0xFD
        private const val EOC = 0xFE
        private const val EOF = 0xFF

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

        /** Opens a save file, validating the header. Returns null if it isn't an Emuera binary save. */
        fun open(bytes: ByteArray): EraBinaryReader? {
            if (bytes.size < 16) return null
            val magic = readLeU64(bytes, 0)
            if (magic != HEADER && magic != ZIP_HEADER) return null
            if (readLeU32(bytes, 8) != VERSION.toLong()) return null
            val extra = readLeU32(bytes, 12).toInt()
            val start = 16L + extra.toLong() * 4
            if (start > bytes.size.toLong()) return null
            val rest = bytes.copyOfRange(start.toInt(), bytes.size)
            val body = if (magic == ZIP_HEADER) {
                GZIPInputStream(ByteArrayInputStream(rest)).use { it.readBytes() }
            } else {
                rest
            }
            return EraBinaryReader(body, 0)
        }
    }

    /** Nothing left to read (Emuera's `EOF()`: the optional Emuera-EM section). */
    fun atEnd(): Boolean = p >= b.size

    private fun take(n: Int): ByteArray {
        if (n < 0 || p + n > b.size) throw IllegalArgumentException("save data ends early")
        val result = b.copyOfRange(p, p + n)
        p += n
        return result
    }

    private fun u8(): Int = take(1)[0].toInt() and 0xFF

    /** Uncompressed little-endian i64 (header fields, character counts). */
    fun rawInt64(): Long {
        val bytes = take(8)
        var v = 0L
        repeat(8) { i ->
            v = v or ((bytes[i].toInt() and 0xFF).toLong() shl (i * 8))
        }
        return v
    }

    /** The body's file type (Normal / Global / Var / CharVar). */
    fun fileType(): SaveFileType {
        return when (u8()) {
            0 -> SaveFileType.Normal
            1 -> SaveFileType.Global
            2 -> SaveFileType.Var
            3 -> SaveFileType.CharVar
            else -> throw IllegalArgumentException("broken save data")
        }
    }

    /** A .NET-style string: 7-bit varint byte count, then UTF-16LE. */
    fun string(): String {
        var n = 0L
        var shift = 0
        while (true) {
            val bb = u8()
            n = n or ((bb and 0x7F).toLong() shl shift)
            if (bb and 0x80 == 0) break
            shift += 7
            if (shift > 28) throw IllegalArgumentException("broken save data")
        }
        val byteCount = n.toInt()
        val bytes = take(byteCount)
        val chars = CharArray(byteCount / 2)
        for (i in chars.indices) {
            val low = bytes[i * 2].toInt() and 0xFF
            val high = bytes[i * 2 + 1].toInt() and 0xFF
            chars[i] = (low or (high shl 8)).toChar()
        }
        return String(chars)
    }

    private fun intAfter(bb: Int): Long {
        return when {
            bb in 0..B_MAX_BYTE -> bb.toLong()
            bb == B_INT16 -> {
                val bytes = take(2)
                ((bytes[0].toInt() and 0xFF) or ((bytes[1].toInt() and 0xFF) shl 8)).toShort().toLong()
            }
            bb == B_INT32 -> i32().toLong()
            bb == B_INT64 -> rawInt64()
            else -> throw IllegalArgumentException("broken save data")
        }
    }

    /** A compressed integer. */
    fun int(): Long = intAfter(u8())

    private fun count(): Int {
        val n = int()
        if (n < 0) throw IllegalArgumentException("broken save data")
        return n.toInt()
    }

    private fun i32(): Int {
        val bytes = take(4)
        var v = 0
        repeat(4) { i ->
            v = v or ((bytes[i].toInt() and 0xFF) shl (i * 8))
        }
        return v
    }

    /** The next entry of the current section. */
    fun entry(): SaveEntry {
        val kind = u8()
        return when {
            kind == EOF -> SaveEntry.Eof
            kind == EOC -> SaveEntry.Eoc
            kind == SEPARATOR -> SaveEntry.Separator
            else -> {
                val key = string()
                when (kind) {
                    INT -> SaveEntry.Var(key, emptyList(), listOf(0 to int()), emptyList(), false)
                    STR -> SaveEntry.Var(key, emptyList(), emptyList(), listOf(0 to string()), true)
                    INT_ARRAY, INT_ARRAY_2D, INT_ARRAY_3D,
                    STR_ARRAY, STR_ARRAY_2D, STR_ARRAY_3D -> {
                        val nd = kind and 0x0F
                        val isStr = (kind and 0x10) != 0
                        val dims = List(nd) { i32().also { if (it < 0) throw IllegalArgumentException("broken save data") } }
                        val (ints, strs) = array(dims, isStr)
                        SaveEntry.Var(key, dims, ints, strs, isStr)
                    }
                    MAP -> {
                        val n = i32().coerceAtLeast(0)
                        val pairs = List(n) { string() to string() }
                        SaveEntry.Map(key, pairs)
                    }
                    XML -> SaveEntry.Xml(key, string())
                    DT -> {
                        val schema = string()
                        val data = string()
                        SaveEntry.Dt(key, schema, data)
                    }
                    else -> throw IllegalArgumentException("broken save data")
                }
            }
        }
    }

    /** Array data for `dims` (1 to 3): the non-zero elements by flat index. */
    private fun array(dims: List<Int>, isStr: Boolean): Pair<List<Pair<Int, Long>>, List<Pair<Int, String>>> {
        val ints = mutableListOf<Pair<Int, Long>>()
        val strs = mutableListOf<Pair<Int, String>>()
        val l1 = if (dims.size >= 2) dims[1] else 1
        val l2 = if (dims.size >= 3) dims[2] else 1
        var x = 0
        var y = 0
        var z = 0
        val nd = dims.size
        while (true) {
            val bb = u8()
            when {
                bb == B_EOD -> break
                bb == B_ZERO_A2 && nd == 3 -> {
                    x += count()
                    y = 0
                    z = 0
                }
                bb == B_EOA2 && nd == 3 -> {
                    x += 1
                    y = 0
                    z = 0
                }
                bb == B_ZERO_A1 && nd >= 2 -> {
                    val n = count()
                    if (nd == 2) {
                        x += n
                        y = 0
                    } else {
                        y += n
                        z = 0
                    }
                }
                bb == B_EOA1 && nd >= 2 -> {
                    if (nd == 2) {
                        x += 1
                        y = 0
                    } else {
                        y += 1
                        z = 0
                    }
                }
                bb == B_ZERO -> {
                    val n = count()
                    when (nd) {
                        1 -> x += n
                        2 -> y += n
                        else -> z += n
                    }
                }
                else -> {
                    val flat = when (nd) {
                        1 -> x
                        2 -> x * l1 + y
                        else -> (x * l1 + y) * l2 + z
                    }
                    if (isStr) {
                        if (bb != B_STRING) throw IllegalArgumentException("broken save data")
                        strs += flat to string()
                    } else {
                        ints += flat to intAfter(bb)
                    }
                    when (nd) {
                        1 -> x += 1
                        2 -> y += 1
                        else -> z += 1
                    }
                }
            }
        }
        return ints to strs
    }
}

/** One entry read from a save body. */
sealed class SaveEntry {
    data class Var(
        val key: String,
        val dims: List<Int>,
        val ints: List<Pair<Int, Long>>,
        val strs: List<Pair<Int, String>>,
        val isStr: Boolean,
    ) : SaveEntry()
    data class Map(val key: String, val pairs: List<Pair<String, String>>) : SaveEntry()
    data class Xml(val key: String, val xml: String) : SaveEntry()
    data class Dt(val key: String, val schema: String, val data: String) : SaveEntry()
    object Separator : SaveEntry()
    object Eoc : SaveEntry()
    object Eof : SaveEntry()
}

// ================================================================ private helpers

private fun readLeU64(bytes: ByteArray, offset: Int): Long {
    var v = 0L
    repeat(8) { i ->
        v = v or ((bytes[offset + i].toInt() and 0xFF).toLong() shl (i * 8))
    }
    return v
}

private fun readLeU32(bytes: ByteArray, offset: Int): Long {
    var v = 0L
    repeat(4) { i ->
        v = v or ((bytes[offset + i].toInt() and 0xFF).toLong() shl (i * 8))
    }
    return v
}
