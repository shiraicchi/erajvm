package erajvm.vm

import java.io.File

/**
 * Emuera's text save format persisted to disk, wired to the VM's [SaveWrite] /
 * [SaveRead] seams (task 2.13, task 7.4).
 *
 * Mirrors Emuera's `VariableEvaluator.SaveTo` / `LoadFrom` via
 * `Runtime/Utils/EraDataStream.cs` and emuera-tty's `vm/textsav.rs`: a save
 * file is an eramaker-compatible text block (header, empty character and
 * globals sections) followed by `__EMUERA_1808_STRAT__`, positional
 * `V0:…`, `V1:…` key:value scalars, and `__EMU_SEPARATOR__`.
 *
 * Values are written unconditionally (zeros and empty strings are preserved),
 * unlike the `extended` shorthand which omits them — a SAVEDATA value of `0`
 * or `""` must round-trip.
 */
class EraTextSave(
    /** Where save files live (Emuera's `Config.SavDir`: the game folder or its `sav/` subfolder). */
    private val saveDir: File,
    /** Game metadata for the header (game code, version, comment). */
    private val gameBase: GameBase = GameBase(),
) : SaveWrite, SaveRead {

    override fun save(fileName: String, values: Array<Any>) {
        val writer = EraTextWriter.create()
        writer.header(gameBase.code, gameBase.version.toLongOrNull() ?: 0L, gameBase.title, 0)
        // No characters and no globals in a SAVEDATA file — the eramaker part
        // is a header followed by empty character/globals sections.
        writer.emuStart()
        for ((i, value) in values.withIndex()) {
            when (value) {
                is Long -> writer.extendedRaw("V$i", value)
                is String -> writer.extendedRaw("V$i", value)
                else -> writer.extendedRaw("V$i", value.toString())
            }
        }
        writer.separator()
        val file = File(saveDir, fileName)
        file.parentFile?.mkdirs()
        file.writeText(writer.build())
    }

    override fun load(fileName: String): Array<Any>? {
        val file = File(saveDir, fileName)
        if (!file.exists()) return null
        val lines = file.readLines()
        val reader = EraTextReader.create(lines)
        reader.seekEmuStart() ?: return null
        val extended = reader.readExtendedValues()
        val values = mutableListOf<Any>()
        var i = 0
        while (true) {
            val v = extended["V$i"] ?: break
            values.add(v)
            i++
        }
        return values.toTypedArray()
    }
}

/** Writes key:value unconditionally — for SAVEDATA where zeros and empty strings must be preserved. */
fun EraTextWriter.extendedRaw(key: String, value: Long) {
    out.appendLine("$key:$value")
}

/** Writes key:value unconditionally — for SAVEDATA where zeros and empty strings must be preserved. */
fun EraTextWriter.extendedRaw(key: String, value: String) {
    out.appendLine("$key:$value")
}
