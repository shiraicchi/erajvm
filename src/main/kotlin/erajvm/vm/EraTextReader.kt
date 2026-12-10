package erajvm.vm

import java.nio.charset.StandardCharsets

/**
 * Emuera's text save reader (`EraDataReader`, `Runtime/Utils/EraDataStream.cs`),
 * one value per line. Mirrors `references/emuera-tty/src/vm/textsav.rs`.
 *
 * Reads the eramaker part (fixed-order character/globals variables) and the
 * Emuera part (named key:value sections). String 2D/3D arrays are not
 * supported — Emuera never writes them.
 */
class EraTextReader private constructor(
    private val lines: List<String>,
    private var index: Int = 0,
) {
    companion object {
        private const val MAX_PEEK = 64
        const val FINISHER = "__FINISHED"
        const val SEPARATOR = "__EMU_SEPARATOR__"
        const val EMU_1700_START = "__EMUERA_STRAT__"
        const val EMU_1708_START = "__EMUERA_1708_STRAT__"
        const val EMU_1729_START = "__EMUERA_1729_STRAT__"
        const val EMU_1803_START = "__EMUERA_1803_STRAT__"
        const val EMU_1808_START = "__EMUERA_1808_STRAT__"

        private val charset = StandardCharsets.UTF_8

        fun create(lines: List<String>): EraTextReader = EraTextReader(lines)

        /** True if the first non-empty line is an integer (game code). */
        fun looksLike(bytes: ByteArray): Boolean {
            val len = bytes.size.coerceAtMost(MAX_PEEK)
            val text = String(bytes, 0, len, charset)
            val first = text.lines().firstOrNull()?.trim()
            return first != null &&
                first.isNotEmpty() &&
                first.trimStart('-').all { it.isDigit() }
        }

        /** (game code, game version, comment) from the first three lines. */
        fun header(bytes: ByteArray): Triple<Long, Long, String> {
            val text = String(bytes, charset)
            val it = text.lines().iterator()
            val codeLine = if (it.hasNext()) it.next() else throw IllegalArgumentException("save data ends too early")
            val code = codeLine.trim().toLongOrNull()
                ?: throw IllegalArgumentException("not a number: $codeLine")
            val versionLine = if (it.hasNext()) it.next() else throw IllegalArgumentException("save data ends too early")
            val version = versionLine.trim().toLongOrNull()
                ?: throw IllegalArgumentException("not a number: $versionLine")
            val comment = if (it.hasNext()) it.next() else throw IllegalArgumentException("save data ends too early")
            return Triple(code, version, comment)
        }
    }

    private fun nextLine(): String {
        if (index >= lines.size) throw IllegalArgumentException("save data ends too early")
        return lines[index++].trimEnd('\r')
    }

    fun readString(): String = nextLine()

    fun readInt(): Long {
        val s = nextLine()
        return s.toLongOrNull() ?: throw IllegalArgumentException("not a number: $s")
    }

    /** Read an int array until __FINISH__. */
    fun readIntArray(): LongArray {
        val values = mutableListOf<Long>()
        while (true) {
            val s = nextLine()
            if (s == FINISHER) break
            values.add(s.toLongOrNull() ?: throw IllegalArgumentException("not a number: $s"))
        }
        return values.toLongArray()
    }

    /** Read a string array until __FINISH__. */
    fun readStringArray(): List<String> {
        val values = mutableListOf<String>()
        while (true) {
            val s = nextLine()
            if (s == FINISHER) break
            values.add(s)
        }
        return values
    }

    /**
     * Find the __EMUERA_*_STRAT__ marker, consuming lines as it goes.
     * Returns the version (1700/1708/1729/1803/1808) or null if absent.
     */
    fun seekEmuStart(): Int? {
        while (index < lines.size) {
            val s = lines[index++].trimEnd('\r')
            return when (s) {
                EMU_1700_START -> 1700
                EMU_1708_START -> 1708
                EMU_1729_START -> 1729
                EMU_1803_START -> 1803
                EMU_1808_START -> 1808
                else -> continue
            }
        }
        return null
    }

    /** Read key:value string scalars until __EMU_SEPARATOR__. */
    fun readStringExtended(): Map<String, String> {
        val map = linkedMapOf<String, String>()
        while (true) {
            val s = nextLine()
            if (s == SEPARATOR) break
            if (s == FINISHER) throw IllegalArgumentException("invalid save data format")
            val idx = s.indexOf(':')
            if (idx < 0) throw IllegalArgumentException("invalid save data format")
            map[s.substring(0, idx)] = s.substring(idx + 1)
        }
        return map
    }

    /** Read key:value scalars (int or string) until __EMU_SEPARATOR__, preserving zeros and empty strings. */
    fun readExtendedValues(): Map<String, Any?> {
        val map = linkedMapOf<String, Any?>()
        while (true) {
            val s = nextLine()
            if (s == SEPARATOR) break
            if (s == FINISHER) throw IllegalArgumentException("invalid save data format")
            val idx = s.indexOf(':')
            if (idx < 0) throw IllegalArgumentException("invalid save data format")
            map[s.substring(0, idx)] = s.substring(idx + 1).toLongOrNull() ?: s.substring(idx + 1)
        }
        return map
    }

    /** Read key:int64 scalars until __EMU_SEPARATOR__. */
    fun readInt64Extended(): Map<String, Long> {
        val map = linkedMapOf<String, Long>()
        while (true) {
            val s = nextLine()
            if (s == SEPARATOR) break
            if (s == FINISHER) throw IllegalArgumentException("invalid save data format")
            val idx = s.indexOf(':')
            if (idx < 0) throw IllegalArgumentException("invalid save data format")
            map[s.substring(0, idx)] = s.substring(idx + 1).toLongOrNull()
                ?: throw IllegalArgumentException("invalid array")
        }
        return map
    }

    /** Read key:int-array sections until __EMU_SEPARATOR__. */
    fun readInt64ArrayExtended(): Map<String, LongArray> {
        val map = linkedMapOf<String, LongArray>()
        while (true) {
            val key = nextLine()
            if (key == SEPARATOR) break
            if (key == FINISHER) throw IllegalArgumentException("invalid save data format")
            val values = mutableListOf<Long>()
            while (true) {
                val s = nextLine()
                if (s == SEPARATOR) throw IllegalArgumentException("invalid save data format")
                if (s == FINISHER) break
                values.add(s.toLongOrNull() ?: throw IllegalArgumentException("invalid array"))
            }
            map[key] = values.toLongArray()
        }
        return map
    }

    /** Read key:string-array sections until __EMU_SEPARATOR__. */
    fun readStringArrayExtended(): Map<String, List<String>> {
        val map = linkedMapOf<String, List<String>>()
        while (true) {
            val key = nextLine()
            if (key == SEPARATOR) break
            if (key == FINISHER) throw IllegalArgumentException("invalid save data format")
            val values = mutableListOf<String>()
            while (true) {
                val s = nextLine()
                if (s == SEPARATOR) throw IllegalArgumentException("invalid save data format")
                if (s == FINISHER) break
                values.add(s)
            }
            map[key] = values
        }
        return map
    }

    /** Read key:2D-int-array sections until __EMU_SEPARATOR__ (emu >= 1708). */
    fun readInt64Array2DExtended(): Map<String, List<LongArray>> {
        val map = linkedMapOf<String, List<LongArray>>()
        while (true) {
            val key = nextLine()
            if (key == SEPARATOR) break
            if (key == FINISHER) throw IllegalArgumentException("invalid save data format")
            val rows = mutableListOf<LongArray>()
            while (true) {
                val s = nextLine()
                if (s == SEPARATOR) throw IllegalArgumentException("invalid save data format")
                if (s == FINISHER) break
                if (s.isEmpty()) {
                    rows.add(longArrayOf())
                    continue
                }
                val tokens = s.split(",")
                val intTokens = LongArray(tokens.size) {
                    tokens[it].trim().toLongOrNull()
                        ?: throw IllegalArgumentException("cannot interpret number value: ${tokens[it]}")
                }
                rows.add(intTokens)
            }
            map[key] = rows
        }
        return map
    }

    /** Read key:3D-int-array sections until __EMU_SEPARATOR__ (emu >= 1729). */
    fun readInt64Array3DExtended(): Map<String, List<List<LongArray>>> {
        val map = linkedMapOf<String, List<List<LongArray>>>()
        while (true) {
            val key = nextLine()
            if (key == SEPARATOR) break
            if (key == FINISHER) throw IllegalArgumentException("invalid save data format")
            val planes = mutableListOf<List<LongArray>>()
            while (true) {
                val s = nextLine()
                if (s == SEPARATOR) throw IllegalArgumentException("invalid save data format")
                if (s == FINISHER) break
                if (s.contains('{')) {
                    val rows = mutableListOf<LongArray>()
                    while (true) {
                        val r = nextLine()
                        if (r == "}") break
                        if (r.isEmpty()) {
                            rows.add(longArrayOf())
                            continue
                        }
                        val tokens = r.split(",")
                        val intTokens = LongArray(tokens.size) {
                            tokens[it].trim().toLongOrNull()
                                ?: throw IllegalArgumentException("cannot interpret number value: ${tokens[it]}")
                        }
                        rows.add(intTokens)
                    }
                    planes.add(rows)
                }
            }
            map[key] = planes
        }
        return map
    }

    fun atEnd(): Boolean = index >= lines.size
}
