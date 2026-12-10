package erajvm.vm

import java.util.regex.Pattern
import java.util.regex.PatternSyntaxException

/**
 * Compiled-pattern cache mirroring Emuera.EM's `RegexFactory` (
 * `Runtime/Utils/RegexFactory.cs`): a pattern string is compiled once and
 * reused. EraJVM's cache is an LRU bounded at 1000 entries so unbounded
 * growth can't happen in long-running games.
 *
 * `RegexOptions` maps .NET's flags to Java's [Pattern] flags:
 *   IgnoreCase → CASE_INSENSITIVE, Multiline → MULTILINE, Singleline → DOTALL.
 *   `Compiled` is implicit: Java Patterns are always compiled.
 */
class RegexOptions internal constructor(val flags: Int) {

    companion object {
        val None: RegexOptions = RegexOptions(0)
        val IgnoreCase: RegexOptions = RegexOptions(Pattern.CASE_INSENSITIVE)
        val Multiline: RegexOptions = RegexOptions(Pattern.MULTILINE)
        val Singleline: RegexOptions = RegexOptions(Pattern.DOTALL)

        fun combine(vararg options: RegexOptions): RegexOptions {
            var flags = 0
            for (o in options) flags = flags or o.flags
            return RegexOptions(flags)
        }
    }
}

/**
 * Escapes [input] so it can be used as a literal regex pattern, matching
 * .NET's `Regex.Escape`: escapes `\ * + ? | { } [ ] ( ) ^ $ . #` and
 * whitespace characters.
 */
fun RegexEscape(input: String): String {
    val sb = StringBuilder(input.length * 2)
    for (ch in input) {
        when (ch) {
            '\\', '*', '+', '?', '|', '{', '[', '(', ')', '^', '$', '.', '#' -> sb.append('\\').append(ch)
            ch if ch.isWhitespace() -> sb.append('\\').append(ch)
            else -> sb.append(ch)
        }
    }
    return sb.toString()
}

/**
 * Reverses [RegexEscape]: removes a leading backslash before any escapable
 * character.
 */
fun RegexUnescape(input: String): String {
    val sb = StringBuilder(input.length)
    var i = 0
    while (i < input.length) {
        val ch = input[i]
        if (ch == '\\' && i + 1 < input.length && isEscapable(input[i + 1])) {
            sb.append(input[i + 1])
            i += 2
        } else {
            sb.append(ch)
            i++
        }
    }
    return sb.toString()
}

private fun isEscapable(ch: Char): Boolean {
    return when (ch) {
        '\\', '*', '+', '?', '|', '{', '[', '(', ')', '^', '$', '.', '#' -> true
        ch if ch.isWhitespace() -> true
        else -> false
    }
}

/**
 * LRU cache of compiled [Pattern]s, keyed by pattern string. Bound at
 * [maxSize] entries; the least recently accessed entry is evicted.
 */
class RegexCache private constructor(
    private val maxSize: Int,
    private val cache: LinkedHashMap<String, Pattern>
) {

    companion object {
        const val DEFAULT_MAX_SIZE = 1000

        fun create(maxSize: Int = DEFAULT_MAX_SIZE): RegexCache {
            return RegexCache(
                maxSize,
                object : LinkedHashMap<String, Pattern>(maxSize, 0.75f, true) {
                    override fun removeEldestEntry(eldest: Map.Entry<String, Pattern>): Boolean {
                        return size > maxSize
                    }
                }
            )
        }
    }

    /** Returns the compiled pattern for [pattern], compiling and caching it if needed. */
    fun getPattern(pattern: String, options: RegexOptions): Pattern {
        synchronized(cache) {
            val key = pattern + "\u0000" + options.flags
            val ret = cache[key]
            if (ret != null) return ret
            val compiled = try {
                Pattern.compile(pattern, options.flags)
            } catch (e: PatternSyntaxException) {
                throw IllegalArgumentException("bad regular expression: $pattern", e)
            }
            cache[key] = compiled
            return compiled
        }
    }
}
