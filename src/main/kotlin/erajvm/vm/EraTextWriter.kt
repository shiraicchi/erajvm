package erajvm.vm

/**
 * Emuera's text save writer (`EraDataWriter`, `Runtime/Utils/EraDataStream.cs`),
 * one value per line. Mirrors `references/emuera-tty/src/vm/textsav.rs`.
 *
 * Format (version 1808):
 *   line 1: game code (i64)
 *   line 2: game version (i64)
 *   line 3: comment
 *   line 4: character count
 *   per character: NAME, CALLNAME (str); ISASSI, NO (int); int arrays (each ends with __FINISHED)
 *   per GLOBAL_INT_ARR entry: int arrays (each ends with __FINISHED), empty names skipped
 *   SAVESTR: string array ending with __FINISHED
 *   __EMUERA_1808_STRAT__
 *   per character + globals:
 *     scalars (str): key:value lines until __EMU_SEPARATOR__
 *     scalars (int): key:value lines until __EMU_SEPARATOR__
 *     arrays (int): key line, values until __FINISHED, until __EMU_SEPARATOR__
 *     arrays (str): key line, values until __FINISHED, until __EMU_SEPARATOR__
 *     (string 2D/3D: never written — skip section)
 *     arrays2d (int): key line, comma rows until __FINISHED
 *     arrays3d (int): key line, x{ ... } blocks until __FINISHED
 *   then user SAVEDATA arrays for emu >= 1808
 */
class EraTextWriter private constructor(internal val out: StringBuilder) {
    companion object {
        const val FINISHER = "__FINISHED"
        const val EMU_START = "__EMUERA_1808_STRAT__"
        const val SEPARATOR = "__EMU_SEPARATOR__"

        private val CHARA_STR = listOf("NAME", "CALLNAME")
        private val CHARA_INT = listOf("ISASSI", "NO")
        private val CHARA_INT_ARR = listOf(
            "BASE", "MAXBASE", "ABL", "TALENT", "EXP", "MARK", "PALAM", "SOURCE", "EX",
            "CFLAG", "JUEL", "RELATION", "EQUIP", "TEQUIP", "STAIN", "GOTJUEL", "NOWEX",
        )
        private val GLOBAL_INT_ARR = listOf(
            "DAY", "MONEY", "ITEM", "FLAG", "TFLAG", "UP", "PALAMLV", "EXPLV", "EJAC", "DOWN",
            "RESULT", "COUNT", "TARGET", "ASSI", "MASTER", "NOITEM", "LOSEBASE", "SELECTCOM",
            "ASSIPLAY", "PREVCOM", "", "", "TIME", "ITEMSALES", "PLAYER", "NEXTCOM", "PBAND",
            "BOUGHT", "", "", "A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M",
            "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z", "", "", "", "",
        )

        fun create(): EraTextWriter = EraTextWriter(StringBuilder())
    }

    // ==== eramaker header ====

    fun header(gameCode: Long, gameVersion: Long, comment: String, charCount: Int) {
        out.appendLine(gameCode.toString())
        out.appendLine(gameVersion.toString())
        out.appendLine(comment)
        out.appendLine(charCount.toString())
    }

    // ==== eramaker character section (fixed order) ====

    fun character(strValues: List<String>, intValues: List<Long>, intArrays: List<List<Long>>) {
        for (s in strValues) out.appendLine(s)
        for (i in intValues) out.appendLine(i.toString())
        for (arr in intArrays) writeIntArray(arr.toLongArray())
    }

    // ==== eramaker globals section ====

    fun globals(intArrays: List<List<Long>>, saveStr: List<String>) {
        var gi = 0
        for (name in GLOBAL_INT_ARR) {
            if (name.isNotEmpty()) {
                if (gi >= intArrays.size) break
                writeIntArray(intArrays[gi].toLongArray())
                gi++
            }
        }
        writeStringArray(saveStr.toTypedArray())
    }

    // ==== Emuera markers ====

    fun emuStart() { out.appendLine(EMU_START) }
    fun separator() { out.appendLine(SEPARATOR) }

    // ==== basic line writes ====

    fun writeInt(v: Long) { out.appendLine(v.toString()) }
    fun writeString(s: String) { out.appendLine(s) }

    // ==== arrays ending with FINISHER ====

    /** Writes values up to the last non-zero element, then __FINISH__. */
    fun writeIntArray(values: LongArray) {
        var last = -1
        for (i in values.indices) if (values[i] != 0L) last = i
        val count = last + 1
        for (i in 0 until count) out.appendLine(values[i].toString())
        out.appendLine(FINISHER)
    }

    /** Writes values up to the last non-empty element, then __FINISH__. */
    fun writeStringArray(values: Array<String?>) {
        var last = -1
        for (i in values.indices) if (values[i]?.isNotEmpty() == true) last = i
        val count = last + 1
        for (i in 0 until count) out.appendLine(values[i] ?: "")
        out.appendLine(FINISHER)
    }

    // ==== extended key:value scalars ====

    fun extended(key: String, value: Long) {
        if (value != 0L) out.appendLine("$key:$value")
    }

    fun extended(key: String, value: String) {
        if (value.isNotBlank()) out.appendLine("$key:$value")
    }

    // ==== extended arrays ====

    /** Writes key, then values up to the last non-zero, then __FINISH__. Omits all-zero arrays. */
    fun extended(key: String, values: LongArray) {
        var last = -1
        for (i in values.indices) if (values[i] != 0L) last = i
        val count = last + 1
        if (count == 0) return
        out.appendLine(key)
        for (i in 0 until count) out.appendLine(values[i].toString())
        out.appendLine(FINISHER)
    }

    /** Writes key, then values up to the last non-empty, then __FINISH__. Omits all-empty arrays. */
    fun extended(key: String, values: Array<String?>) {
        var last = -1
        for (i in values.indices) if (values[i]?.isNotEmpty() == true) last = i
        val count = last + 1
        if (count == 0) return
        out.appendLine(key)
        for (i in 0 until count) out.appendLine(values[i] ?: "")
        out.appendLine(FINISHER)
    }

    /** Writes key, then comma-separated rows up to the last non-zero row, then __FINISH__. */
    fun extended2D(key: String, rows: List<LongArray>) {
        var lastRow = -1
        for (i in rows.indices) if (rows[i].any { it != 0L }) lastRow = i
        if (lastRow < 0) return
        out.appendLine(key)
        for (i in 0..lastRow) {
            val row = rows[i]
            var lastCol = -1
            for (j in row.indices) if (row[j] != 0L) lastCol = j
            if (lastCol < 0) {
                out.appendLine("")
            } else {
                out.appendLine(row.copyOfRange(0, lastCol + 1).joinToString(","))
            }
        }
        out.appendLine(FINISHER)
    }

    /** Writes key, then x{ ... } blocks of comma rows, then __FINISH__. Omits all-zero arrays. */
    fun extended3D(key: String, planes: List<List<LongArray>>) {
        var lastPlane = -1
        for (i in planes.indices) {
            if (planes[i].any { row -> row.any { it != 0L } }) lastPlane = i
        }
        if (lastPlane < 0) return
        out.appendLine(key)
        for (x in 0..lastPlane) {
            val plane = planes[x]
            out.appendLine("$x{")
            var lastRow = -1
            for (y in plane.indices) if (plane[y].any { it != 0L }) lastRow = y
            if (lastRow < 0) {
                out.appendLine("}")
                continue
            }
            for (y in 0..lastRow) {
                val row = plane[y]
                var lastCol = -1
                for (z in row.indices) if (row[z] != 0L) lastCol = z
                if (lastCol < 0) {
                    out.appendLine("")
                } else {
                    out.appendLine(row.copyOfRange(0, lastCol + 1).joinToString(","))
                }
            }
            out.appendLine("}")
        }
        out.appendLine(FINISHER)
    }

    fun build(): String = out.toString()
}
