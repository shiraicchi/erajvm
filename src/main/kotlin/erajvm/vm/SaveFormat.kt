package erajvm.vm

import java.io.File

/**
 * Metadata read from a save slot file: game code, version, title and the
 * raw comment (which Emuera encodes as `YYYY/MM/DD HH:MM:SS N日目 名前`).
 *
 * Mirrors Emuera's save header parsing — `EraBinaryReader` reads Emuera's
 * binary save header (`fileType`, `gameCode`, `gameVersion`, `comment`),
 * and EraJVM's own text saves expose `gameCode`, `version`, `title` on the
 * first three lines.
 *
 * [SaveFormat] is format-agnostic: it tries Emuera's binary save first, then
 * falls back to EraJVM's text save format, so slots written by either Emuera
 * or EraJVM can be listed.
 */
data class SaveMeta(
    /** The save slot number. */
    val slot: Int,
    /** Game code from the save header (Emuera's `GAMEBASE_CODE`). */
    val gameCode: Long,
    /** Game version from the save header. */
    val gameVersion: Long,
    /** Game title from the save header. */
    val title: String,
    /** Raw comment string from the save header (timestamp + location in Emuera saves). */
    val comment: String,
)

/**
 * Reads save-slot metadata from [saveDir].
 *
 * Slot files are named `SAVE00.sav`, `SAVE01.sav`, … ([SystemProc.slotFileName]).
 * Returns null when the slot has no save file or the file can't be parsed.
 */
class SaveFormat(private val saveDir: File) {

    /** Reads metadata for [slot], or null when the slot is empty or unreadable. */
    fun readMetadata(slot: Int): SaveMeta? {
        val file = File(saveDir, "SAVE${"%02d".format(slot)}.sav")
        if (!file.exists()) return null
        return readBinaryMetadata(slot, file) ?: readTextMetadata(slot, file)
    }

    /** Tries to read the file as Emuera's binary save (ERA magic, version 1808). */
    private fun readBinaryMetadata(slot: Int, file: File): SaveMeta? {
        return try {
            val bytes = file.readBytes()
            EraBinaryReader.open(bytes)?.let { reader ->
                // Body order: u8 fileType, i64 gameCode, i64 gameVersion, string comment.
                reader.fileType()
                val gameCode = reader.rawInt64()
                val gameVersion = reader.rawInt64()
                val comment = reader.string()
                SaveMeta(slot, gameCode, gameVersion, "", comment)
            }
        } catch (_: Exception) {
            null
        }
    }

    /** Falls back to EraJVM's text save format (`gameCode`, `version`, `title` on lines 1-3). */
    private fun readTextMetadata(slot: Int, file: File): SaveMeta? {
        return try {
            val lines = file.readLines()
            if (lines.size < 3) return null
            val gameCode = lines[0].toLongOrNull() ?: 0
            val gameVersion = lines[1].toLongOrNull() ?: 0
            val title = lines[2]
            SaveMeta(slot, gameCode, gameVersion, title, title)
        } catch (_: Exception) {
            null
        }
    }
}
