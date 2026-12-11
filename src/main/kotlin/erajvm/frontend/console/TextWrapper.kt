package erajvm.frontend.console

/**
 * Wraps plain text to [consoleWidth] half-width columns, applying Emuera's
 * half-width (1) / full-width (2) character mapping.
 *
 * This is a column-based wrapper (no font/pixel measurement), so it is testable
 * without native glyph layout. Pixel conversion happens at render time.
 *
 * Mirrors Emuera's `StringMeasure` two-column rules:
 *   - ASCII / half-width (`0x20`-`0x7E`)  → width 1
 *   - everything else (Japanese, symbols)  → width 2
 *
 * `continuationIndent` (default 0) prepends spaces to wrapped continuation lines,
 * per Emuera's wrap rules.
 */
class TextWrapper(
    private val consoleWidth: Int = 80,
    private val continuationIndent: Int = 0,
) {

    /** Wraps `text` into lines no wider than `consoleWidth` half-width columns. */
    fun wrap(text: String): List<String> {
        if (text.isEmpty()) return listOf("")

        val out = mutableListOf<StringBuilder>()
        out.add(StringBuilder())
        var col = 0
        var firstLine = true

        for (c in text) {
            if (c == '\n') {
                out.add(StringBuilder())
                col = 0
                firstLine = false
                continue
            }
            val w = charWidth(c)
            // Apply continuation indent at the start of a non-first line.
            if (out.last().isEmpty() && !firstLine && continuationIndent > 0 && col == 0) {
                repeat(continuationIndent) { out.last().append(' ') }
                col = continuationIndent
            }
            if (col + w > consoleWidth && out.last().isNotEmpty()) {
                out.add(StringBuilder())
                col = 0
                firstLine = false
                if (continuationIndent > 0) {
                    repeat(continuationIndent) { out.last().append(' ') }
                    col = continuationIndent
                }
            }
            out.last().append(c)
            col += w
        }

        return out.map { it.toString() }
    }

    /** Width in half-width columns of a single character. */
    fun charWidth(c: Char): Int = if (c.code in 0x20..0x7E) 1 else 2

    /** Current wrap width in half-width columns. */
    val width: Int get() = consoleWidth
}
