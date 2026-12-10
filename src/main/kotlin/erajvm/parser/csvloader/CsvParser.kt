package erajvm.parser.csvloader

import java.nio.file.Files

/**
 * Parses era CSV files into rows of fields.
 *
 * Supports quoted fields (`"a, b"`), escaped quotes inside them (`""` → `"`),
 * and fields that span multiple lines. Rows may have a variable number of
 * columns; a row's fields are exactly what the line(s) produced, so short rows
 * simply have fewer fields and no padding is applied.
 *
 * Emuera's own `ConstantData` splits each line on `,` with no quoting, so these
 * rules are a superset: plain `a,b,c` files parse identically, and quoted files
 * parse as a real CSV would.
 */
class CsvParser {

    /** Parses [text] into one `List<String>` per row. */
    fun parse(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val fields = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        val len = text.length

        while (i < len) {
            val c = text[i]
            when {
                inQuotes -> {
                    if (c == '"') {
                        if (i + 1 < len && text[i + 1] == '"') {
                            sb.append('"')
                            i += 2
                        } else {
                            inQuotes = false
                            i++
                        }
                    } else {
                        sb.append(c)
                        i++
                    }
                }
                c == '"' -> {
                    inQuotes = true
                    i++
                }
                c == ',' -> {
                    fields.add(sb.toString())
                    sb.setLength(0)
                    i++
                }
                c == '\n' || c == '\r' -> {
                    fields.add(sb.toString())
                    sb.setLength(0)
                    rows.add(fields.toMutableList())
                    fields.clear()
                    if (c == '\r' && i + 1 < len && text[i + 1] == '\n') i++
                    i++
                }
                else -> {
                    sb.append(c)
                    i++
                }
            }
        }

        // Trailing content without a terminator still forms a row.
        if (sb.isNotEmpty() || fields.isNotEmpty()) {
            fields.add(sb.toString())
            rows.add(fields.toMutableList())
        }

        return rows
    }

    /** Parses [file] (detected encoding) into one `List<String>` per row. */
    fun parseFile(path: java.nio.file.Path): List<List<String>> {
        val charset = EncodingHandler.detect(path)
        val text = String(Files.readAllBytes(path), charset)
        return parse(text)
    }
}
