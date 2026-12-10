package erajvm.vm

/**
 * A whole save file read back as a document: the header fields, the character
 * count (Normal / SAVECHARA files only, as `VariableEvaluator.SaveToStreamBinary`
 * writes it), and the entry sequence that follows.
 *
 * [entries] is the body's tail verbatim — every character's entries and its
 * `Eoc`, the game variables section's `Eof`, and Emuera-EM's optional extra
 * section (maps / XML / data tables) with its own `Eof`. Keeping the sequence
 * intact is what makes [writeSave] byte-identical to what Emuera wrote.
 */
class EraSaveDocument(
    val fileType: SaveFileType,
    val gameCode: Long,
    val gameVersion: Long,
    val comment: String,
    /** Characters stored in the file (Normal / CharVar); null for Global / Var. */
    val charaCount: Long?,
    val entries: List<SaveEntry>,
)

/**
 * Reads a whole save body: file type, game code, game version, comment, then —
 * for `SaveFileType.Normal` and `SaveFileType.CharVar` — the character count
 * (`VariableEvaluator.SaveToStreamBinary` writes `CharacterList.Count` before
 * the per-character sections), then every entry until the body ends.
 */
fun EraBinaryReader.readDocument(): EraSaveDocument {
    val fileType = fileType()
    val gameCode = rawInt64()
    val gameVersion = rawInt64()
    val comment = string()
    val charaCount = if (fileType == SaveFileType.Normal || fileType == SaveFileType.CharVar) rawInt64() else null
    val entries = mutableListOf<SaveEntry>()
    while (!atEnd()) entries += entry()
    return EraSaveDocument(fileType, gameCode, gameVersion, comment, charaCount, entries)
}

/** Writes [document] back out as a complete save file (gzip-compressed when [zip]). */
fun writeSave(document: EraSaveDocument, zip: Boolean = false): ByteArray {
    val writer = EraBinaryWriter.begin(
        document.fileType,
        document.gameCode,
        document.gameVersion,
        document.comment,
        zip,
    )
    if (document.charaCount != null) writer.rawInt64(document.charaCount)
    for (entry in document.entries) writeEntry(writer, entry)
    return writer.finish()
}

private fun writeEntry(writer: EraBinaryWriter, entry: SaveEntry) {
    when (entry) {
        is SaveEntry.Var -> writer.variable(entry.key, entry.dims.toIntArray(), entry.toSaveValues())
        is SaveEntry.Map -> writer.map(entry.key, entry.pairs)
        is SaveEntry.Xml -> writer.xml(entry.key, entry.xml)
        is SaveEntry.Dt -> writer.dt(entry.key, entry.schema, entry.data)
        SaveEntry.Separator -> writer.separator()
        SaveEntry.Eoc -> writer.eoc()
        SaveEntry.Eof -> writer.eof()
    }
}

/**
 * Densifies a variable's sparse (flat index, value) pairs into what
 * [EraBinaryWriter.variable] takes. Missing elements are Emuera's implicit
 * 0 / "" and are run-length compressed on the way out, so a save read from
 * disk writes back the same bytes.
 */
fun SaveEntry.Var.toSaveValues(): SaveValues {
    val total = dims.fold(1) { acc, n -> acc * n }
    return if (isStr) {
        val values = arrayOfNulls<String>(if (dims.isEmpty()) 1 else total)
        for ((index, value) in strs) if (index in values.indices) values[index] = value
        SaveValues.Strings(values)
    } else {
        val values = LongArray(if (dims.isEmpty()) 1 else total)
        for ((index, value) in ints) if (index in values.indices) values[index] = value
        SaveValues.Ints(values)
    }
}