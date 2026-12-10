package erajvm.parser.logicallines

/**
 * A parsed FORM (backtick-delimited) string: literal text with embedded format
 * segments. Mirrors Emuera's `StrForm` (`Script/Data/StrForm.cs`).
 *
 * The inner expressions (`expr`, `cond`) are stored as raw source text here and
 * are resolved to expression ASTs by the expression parser (section 4), keeping
 * FORM parsing independent of expression parsing.
 */
data class FormString(
    /** Literal text before the first segment. */
    val leading: String,
    val segments: List<FormSegment>,
)

sealed interface FormSegment {
    /** Literal text that follows this segment, up to the next segment or the end of the form. */
    val suffix: String
}

/** `%expr[,width[,LEFT|RIGHT]]%` — string formatting (percent). */
data class PercentSegment(
    override val suffix: String,
    val expr: String,
    val width: Int?,
    val align: Align,
) : FormSegment

/** `{expr[,width[,LEFT|RIGHT]]}` — numeric formatting (curly brace). */
data class BraceSegment(
    override val suffix: String,
    val expr: String,
    val width: Int?,
    val align: Align,
) : FormSegment

/** `***` / `+++` / `===` / `///` / `$$$` — target / call-name shortcuts. */
data class TripleSegment(
    override val suffix: String,
    val kind: TripleKind,
) : FormSegment

enum class TripleKind {
    NAME_TARGET,      // ***
    CALLNAME_MASTER,  // +++
    CALLNAME_PLAYER,  // ===
    NAME_ASSI,        // ///
    CALLNAME_TARGET,  // $$$
}

/** `\@cond?left#right\@` — conditional form; `left`/`right` are nested forms. */
data class YenAtSegment(
    override val suffix: String,
    val cond: String,
    val left: FormString,
    val right: FormString?,
) : FormSegment

enum class Align { LEFT, RIGHT }

/** Parses the raw content of a FORM string (without the backticks) into a [FormString]. */
class FormParser private constructor(
    private val source: String,
    private val chars: CharArray,
    private var pos: Int,
) {

    companion object {
        /** Parses [content] (the inside of a backtick FORM string) into a [FormString]. */
        fun parse(content: String): FormString {
            val parser = FormParser(content, content.toCharArray(), 0)
            return parser.parseForm(stop = null, endAtYenAt = false, trim = true)
        }
    }

    private fun cur(): Char = if (pos < chars.size) chars[pos] else '\u0000'
    private fun shift() { pos++ }

    private fun error(msg: String): Nothing =
        throw IllegalArgumentException("invalid FORM string ($source): $msg")

    /**
     * Parses a form until [stop] (null = end of string).
     * [endAtYenAt] mirrors Emuera's `FormStrEndWith`: when true, a `\@` terminates
     * this form instead of opening a nested YenAt segment (used for the left side
     * of a `\@…?…#…\@` and for the right side).
     */
    private fun parseForm(stop: Char?, endAtYenAt: Boolean, trim: Boolean): FormString {
        val strs = mutableListOf<String>()
        val segments = mutableListOf<FormSegment>()
        val buffer = StringBuilder()
        while (true) {
            val c = cur()
            if (c == '\u0000') break
            if (stop != null && c == stop) break
            when {
                c == '%' -> {
                    strs.add(buffer.toString())
                    buffer.clear()
                    shift()
                    val inner = readUntil('%') ?: error("unterminated %")
                    if (cur() != '%') error("expected closing %")
                    shift()
                    val (expr, width, align) = splitFormExpr(inner)
                    segments.add(PercentSegment(suffix = "", expr = expr, width = width, align = align))
                }
                c == '{' -> {
                    strs.add(buffer.toString())
                    buffer.clear()
                    shift()
                    val inner = readUntil('}') ?: error("unterminated {")
                    if (cur() != '}') error("expected closing }")
                    shift()
                    val (expr, width, align) = splitFormExpr(inner)
                    segments.add(BraceSegment(suffix = "", expr = expr, width = width, align = align))
                }
                isTripleStart(c) -> {
                    if (tripleSymbol(c)) {
                        strs.add(buffer.toString())
                        buffer.clear()
                        segments.add(TripleSegment(suffix = "", kind = tripleKind(c)))
                        shift(); shift(); shift()
                    } else {
                        buffer.append(c)
                        shift()
                    }
                }
                c == '\\' -> {
                    shift()
                    val e = cur()
                    if (endAtYenAt && e == '@') {
                        // \@ terminates this form; pos left at the '@'
                        break
                    }
                    if (e == '\u0000') {
                        error("missing character after escape")
                    } else if (e == '\n') {
                        shift() // escaped line break: nothing appended
                    } else if (e == 's') {
                        buffer.append(' '); shift()
                    } else if (e == 'S') {
                        buffer.append('　'); shift()
                    } else if (e == 't') {
                        buffer.append('\t'); shift()
                    } else if (e == 'n') {
                        buffer.append('\n'); shift()
                    } else if (e == '@') {
                        strs.add(buffer.toString())
                        buffer.clear()
                        shift() // consume '@'
                        segments.add(parseYenAt())
                    } else {
                        buffer.append(e); shift()
                    }
                }
                else -> { buffer.append(c); shift() }
            }
        }
        strs.add(buffer.toString())
        return buildFormString(strs, segments, trim)
    }

    /** `\@cond?left#right\@` (pos is at the char right after `\@`). */
    private fun parseYenAt(): YenAtSegment {
        val cond = readUntil('?') ?: error("unterminated \\@ condition")
        if (cur() != '?') error("expected '?' in \\@")
        shift() // past '?'
        val left = parseForm(stop = '#', endAtYenAt = true, trim = true)
        return when (cur()) {
            '#' -> {
                shift() // past '#'
                val right = parseForm(stop = '@', endAtYenAt = true, trim = true)
                if (cur() != '@') error("unterminated \\@: missing closing '@'")
                shift() // past '@'
                YenAtSegment(suffix = "", cond = cond, left = left, right = right)
            }
            '@' -> {
                shift() // past '@', no right side
                YenAtSegment(suffix = "", cond = cond, left = left, right = null)
            }
            else -> error("expected '#' or '@' after \\@ left side")
        }
    }

    /** Reads until [stop] (not included), leaving [pos] at [stop]; null on end of string. */
    private fun readUntil(stop: Char): String? {
        val sb = StringBuilder()
        while (true) {
            val c = cur()
            if (c == '\u0000') return null
            if (c == stop) return sb.toString()
            if (c == '"') {
                sb.append(c)
                shift()
                while (true) {
                    val d = cur()
                    if (d == '\u0000') return null
                    sb.append(d)
                    shift()
                    if (d == '"') break
                    if (d == '\\') {
                        val e = cur()
                        if (e == '\u0000') return null
                        sb.append(e)
                        shift()
                    }
                }
                continue
            }
            if (c == '\\') {
                sb.append(c)
                shift()
                val e = cur()
                if (e == '\u0000') return null
                sb.append(e)
                shift()
                continue
            }
            sb.append(c)
            shift()
        }
    }

    /** `***` / `+++` / `===` / `///` / `$$$` — three identical triple-symbol chars. */
    private fun isTripleStart(c: Char) = c in "*+=/$"

    private fun tripleSymbol(c: Char): Boolean =
        pos + 2 < chars.size && chars[pos + 1] == c && chars[pos + 2] == c

    private fun tripleKind(c: Char): TripleKind = when (c) {
        '*' -> TripleKind.NAME_TARGET
        '+' -> TripleKind.CALLNAME_MASTER
        '=' -> TripleKind.CALLNAME_PLAYER
        '/' -> TripleKind.NAME_ASSI
        '$' -> TripleKind.CALLNAME_TARGET
        else -> throw IllegalStateException("not a triple symbol: $c")
    }

    /** `expr[,width[,LEFT|RIGHT]]` split on top-level commas (strings respected). */
    private fun splitFormExpr(inner: String): Triple3<String, Int?, Align> {
        val parts = splitTopLevel(inner, ',')
        val expr = parts.first().trim()
        val width: Int? = if (parts.size > 1) parts[1].trim().toIntOrNull() else null
        val align: Align = if (parts.size > 2) alignOf(parts[2].trim()) else Align.RIGHT
        return Triple3(expr, width, align)
    }

    private fun alignOf(name: String): Align = when (name.uppercase()) {
        "LEFT" -> Align.LEFT
        else -> Align.RIGHT
    }

    /** Splits [s] on [delim], respecting `"..."` strings and backslash escapes. */
    private fun splitTopLevel(s: String, delim: Char): List<String> {
        val parts = mutableListOf<String>()
        val sb = StringBuilder()
        var inString = false
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (inString) {
                sb.append(c)
                if (c == '"') inString = false
                i++
                continue
            }
            if (c == '"') { inString = true; sb.append(c); i++; continue }
            if (c == '\\') {
                sb.append(c)
                if (i + 1 < s.length) { sb.append(s[i + 1]); i++ }
                i++
                continue
            }
            if (c == delim) { parts.add(sb.toString()); sb.clear(); i++; continue }
            sb.append(c)
            i++
        }
        parts.add(sb.toString())
        return parts
    }

    private fun buildFormString(
        strs: List<String>,
        segments: MutableList<FormSegment>,
        trim: Boolean,
    ): FormString {
        // strs.size == segments.size + 1: strs[i] is the literal before segment i,
        // strs.last() is the trailing literal.
        val leading = strs[0]
        val segs = mutableListOf<FormSegment>()
        for (i in segments.indices) {
            val suffix = strs[i + 1]
            segs.add(when (val s = segments[i]) {
                is PercentSegment -> s.copy(suffix = suffix)
                is BraceSegment -> s.copy(suffix = suffix)
                is TripleSegment -> s.copy(suffix = suffix)
                is YenAtSegment -> s.copy(suffix = suffix)
            })
        }
        var result = FormString(leading, segs)
        if (trim) {
            result = when {
                segs.isEmpty() -> result.copy(leading = result.leading.trimStart().trimEnd())
                else -> {
                    val last = segs.last()
                    val trimmedLast = when (last) {
                        is PercentSegment -> last.copy(suffix = last.suffix.trimEnd())
                        is BraceSegment -> last.copy(suffix = last.suffix.trimEnd())
                        is TripleSegment -> last.copy(suffix = last.suffix.trimEnd())
                        is YenAtSegment -> last.copy(suffix = last.suffix.trimEnd())
                    }
                    result.copy(
                        leading = result.leading.trimStart(),
                        segments = segs.take(segs.size - 1) + listOf(trimmedLast),
                    )
                }
            }
        }
        return result
    }
}

/** Tiny 3-tuple used internally by [FormParser.splitFormExpr]. */
private data class Triple3<A, B, C>(val first: A, val second: B, val third: C)
