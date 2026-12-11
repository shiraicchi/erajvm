package erajvm.resources.csvtables

/**
 * Graphic resource type, mirroring Emuera's GRAPHICS.CSV Type column.
 */
enum class GraphicType {
    SPRITE, BACKGROUND
}

/**
 * Sound resource type, mirroring Emuera's SOUND.CSV Type column.
 */
enum class SoundType {
    BGM, SE
}

/**
 * Font style, mirroring Emuera's FONT.CSV Style column.
 */
enum class FontStyle {
    REGULAR, BOLD, ITALIC, BOLD_ITALIC
}

/**
 * A single graphic resource row from GRAPHICS.CSV (or SPRITE.CSV).
 */
data class GraphicRes(
    val id: Int,
    val file: String,
    val type: GraphicType = GraphicType.SPRITE,
    val width: Int? = null,
    val height: Int? = null,
)

/**
 * A single sound resource row from SOUND.CSV.
 */
data class SoundRes(
    val id: Int,
    val file: String,
    val type: SoundType = SoundType.SE,
    val volume: Int = 100,
    val loop: Boolean = false,
)

/**
 * A single font resource row from FONT.CSV.
 */
data class FontRes(
    val id: Int,
    val name: String,
    val size: Int = 12,
    val style: FontStyle = FontStyle.REGULAR,
)

/**
 * Container for all resource tables, loaded once per game from CSV files.
 *
 * Provides ID→resource maps and reverse name→ID lookups used by VM functions
 * (`GRAPHICSEXIST`, `SOUNDEXIST`, `FONTEXIST`) and by the frontend.
 */
data class ResourceTables(
    val graphics: Map<Int, GraphicRes> = emptyMap(),
    val graphicsByName: Map<String, Int> = emptyMap(),
    val sounds: Map<Int, SoundRes> = emptyMap(),
    val soundsByName: Map<String, Int> = emptyMap(),
    val fonts: Map<Int, FontRes> = emptyMap(),
    val fontsByName: Map<String, Int> = emptyMap(),
) {
    fun graphicId(name: String): Int? = graphicsByName[name]
    fun soundId(name: String): Int? = soundsByName[name]
    fun fontId(name: String): Int? = fontsByName[name]
}

/**
 * Parses Emuera resource CSV files (GRAPHICS.CSV, SOUND.CSV, FONT.CSV, etc.).
 *
 * Encoding detection mirrors `ConfigEncoding` (BOM → UTF-8, strict UTF-8 → UTF-8,
 * otherwise Shift-JIS). Supports RFC-4180 quoted fields (commas/quotes/newlines
 * inside quotes) and trims whitespace around unquoted values. The first row is
 * treated as a header mapping column names to indexes; columns are read by name.
 */
object CsvResourceParser {

    private val BOM = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())

    private fun detectEncoding(bytes: ByteArray): String {
        if (bytes.size >= 3 && bytes[0] == BOM[0] && bytes[1] == BOM[1] && bytes[2] == BOM[2]) {
            return "UTF-8"
        }
        val decoder = java.nio.charset.Charset.forName("UTF-8").newDecoder()
            .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
            .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
        return try {
            decoder.decode(java.nio.ByteBuffer.wrap(bytes))
            "UTF-8"
        } catch (_: Exception) {
            "Shift_JIS"
        }
    }

    /** Splits one CSV line into fields, honouring double-quoted fields. */
    private fun splitLine(line: String): List<String> {
        val fields = mutableListOf<String>()
        var i = 0
        while (i <= line.lastIndex) {
            if (line[i] == '"') {
                // Quoted field.
                val sb = StringBuilder()
                i++ // skip opening quote
                while (i <= line.lastIndex) {
                    if (line[i] == '"') {
                        if (i + 1 <= line.lastIndex && line[i + 1] == '"') {
                            sb.append('"')
                            i += 2
                        } else {
                            i++ // skip closing quote
                            break
                        }
                    } else {
                        sb.append(line[i])
                        i++
                    }
                }
                fields.add(sb.toString())
                // Skip optional comma after closing quote.
                if (i <= line.lastIndex && line[i] == ',') i++
            } else {
                // Unquoted field: read to next comma or end.
                val end = line.indexOf(',', i)
                if (end < 0) {
                    fields.add(line.substring(i).trim())
                    i = line.lastIndex + 1
                } else {
                    fields.add(line.substring(i, end).trim())
                    i = end + 1
                }
            }
        }
        return fields
    }

    /**
     * Parses CSV content into a list of rows, each a `Map<columnName, value>`.
     * The first non-blank line is the header.
     */
    fun parse(content: String): List<Map<String, String>> {
        val lines = content.lines()
        var header: List<String>? = null
        val rows = mutableListOf<Map<String, String>>()

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isBlank() || line.first() == ';' || line.first() == '#') continue

            val fields = splitLine(line)
            if (header == null) {
                header = fields
            } else {
                val row = mutableMapOf<String, String>()
                for ((idx, col) in header.withIndex()) {
                    if (idx < fields.size) {
                        row[col] = fields[idx]
                    }
                }
                rows.add(row)
            }
        }

        return rows
    }

    /** Loads and parses a CSV file from disk with encoding detection. */
    fun parseFile(file: java.io.File): List<Map<String, String>> {
        val bytes = file.readBytes()
        val charset = java.nio.charset.Charset.forName(detectEncoding(bytes))
        val content = String(bytes, charset)
        return parse(content)
    }

    /** Convenience: get an Int column value from a row, or `default` if missing/invalid. */
    fun intOrNull(row: Map<String, String>, column: String): Int? {
        return row[column]?.trim()?.toIntOrNull()
    }

    fun intOrDefault(row: Map<String, String>, column: String, default: Int): Int {
        return intOrNull(row, column) ?: default
    }

    fun boolOrDefault(row: Map<String, String>, column: String, default: Boolean): Boolean {
        val v = row[column]?.trim() ?: return default
        return when (v.lowercase()) {
            "true", "1", "yes", "on" -> true
            "false", "0", "no", "off" -> false
            else -> default
        }
    }

    // ---- Typed table builders -------------------------------------------

    fun parseGraphics(rows: List<Map<String, String>>): Map<Int, GraphicRes> {
        return rows.associateBy(
            keySelector = { intOrDefault(it, "ID", -1) },
            valueTransform = {
                GraphicRes(
                    id = intOrDefault(it, "ID", -1),
                    file = it["FileName"] ?: it["Filename"] ?: it["file"] ?: "",
                    type = when (it["Type"]?.lowercase()) {
                        "background" -> GraphicType.BACKGROUND
                        else -> GraphicType.SPRITE
                    },
                    width = intOrNull(it, "Width"),
                    height = intOrNull(it, "Height"),
                )
            },
        )
    }

    fun parseSounds(rows: List<Map<String, String>>): Map<Int, SoundRes> {
        return rows.associateBy(
            keySelector = { intOrDefault(it, "ID", -1) },
            valueTransform = {
                SoundRes(
                    id = intOrDefault(it, "ID", -1),
                    file = it["FileName"] ?: it["Filename"] ?: it["file"] ?: "",
                    type = when (it["Type"]?.lowercase()) {
                        "bgm" -> SoundType.BGM
                        else -> SoundType.SE
                    },
                    volume = intOrDefault(it, "Volume", 100),
                    loop = boolOrDefault(it, "Loop", false),
                )
            },
        )
    }

    fun parseFonts(rows: List<Map<String, String>>): Map<Int, FontRes> {
        return rows.associateBy(
            keySelector = { intOrDefault(it, "ID", -1) },
            valueTransform = {
                FontRes(
                    id = intOrDefault(it, "ID", -1),
                    name = it["FontName"] ?: it["Name"] ?: it["font"] ?: "",
                    size = intOrDefault(it, "Size", 12),
                    style = when (it["Style"]?.lowercase()) {
                        "bold" -> FontStyle.BOLD
                        "italic" -> FontStyle.ITALIC
                        "bolditalic", "bold_italic" -> FontStyle.BOLD_ITALIC
                        else -> FontStyle.REGULAR
                    },
                )
            },
        )
    }

    /** Builds a `ResourceTables` from the three parsed CSV row-lists. */
    fun buildTables(
        graphics: List<Map<String, String>>,
        sounds: List<Map<String, String>>,
        fonts: List<Map<String, String>>,
    ): ResourceTables {
        val g = parseGraphics(graphics)
        val s = parseSounds(sounds)
        val f = parseFonts(fonts)
        return ResourceTables(
            graphics = g,
            graphicsByName = g.entries.associate { it.value.file to it.key },
            sounds = s,
            soundsByName = s.entries.associate { it.value.file to it.key },
            fonts = f,
            fontsByName = f.entries.associate { it.value.name to it.key },
        )
    }
}
