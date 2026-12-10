package erajvm.parser.logicallines

import erajvm.parser.EofToken
import erajvm.parser.IdentToken
import erajvm.parser.Operator
import erajvm.parser.OperatorToken
import erajvm.parser.SourcePosition
import erajvm.parser.SymbolToken
import erajvm.parser.Token

/** One physical source line's tokens, in source order. */
data class PhysicalLine(val number: Int, val tokens: List<Token>)

/**
 * One logical line: the token stream of one or more joined physical lines,
 * plus the range of source lines it originated from (`originalLineRange`).
 */
data class LogicalLine(
    val tokens: List<Token>,
    val originalLineRange: IntRange,
)

/** Operators that expect a right-hand operand, so a line ending in one continues on the next line. */
private val CONTINUATION_OPERATORS = setOf(
    Operator.PLUS, Operator.MINUS, Operator.MULT, Operator.DIV, Operator.MOD,
    Operator.AND, Operator.OR, Operator.XOR,
    Operator.BAND, Operator.BOR, Operator.BXOR,
    Operator.LSH, Operator.RSH,
    Operator.TERNARY_A, Operator.TERNARY_B,
    Operator.LT, Operator.GT, Operator.LE, Operator.GE, Operator.EQ, Operator.NE,
)

private enum class Continuation { Underscore, Comma, Operator }

/**
 * Splits a flat token stream into physical lines and joins them into logical lines.
 *
 * Joining rules (a physical line continues onto the next when its last token is):
 *  - a bare `_`  identifier  (line continuation, the `_` is dropped)
 *  - a `,` symbol
 *  - a binary operator expecting a right-hand operand
 *
 * Comment-only physical lines never appear (the lexer already drops comments
 * and whitespace), and `EofToken` is skipped. Line continuation runs before
 * comment interpretation, matching Emuera.
 */
class LogicalLineParser {

    /** Splits [tokens] into physical lines and joins them into logical lines. */
    fun parse(tokens: List<Token>): List<LogicalLine> {
        val physical = toPhysicalLines(tokens)
        val logical = mutableListOf<LogicalLine>()
        var i = 0
        while (i < physical.size) {
            var buf = physical[i].tokens.toMutableList()
            var first = physical[i].number
            var last = physical[i].number
            while (true) {
                val cont = continuationOf(buf.lastOrNull())
                if (cont == null) break
                if (cont == Continuation.Underscore) buf.removeAt(buf.size - 1) // drop only the `_`
                i++
                if (i >= physical.size) break
                val next = physical[i]
                buf.addAll(next.tokens)
                last = next.number
            }
            if (buf.isNotEmpty()) {
                logical.add(LogicalLine(buf, IntRange(first, last)))
            }
            i++
        }
        return logical
    }

    private fun continuationOf(last: Token?): Continuation? = when (last) {
        is IdentToken -> if (last.name == "_") Continuation.Underscore else null
        is SymbolToken -> if (last.ch == ',') Continuation.Comma else null
        is OperatorToken -> if (last.op in CONTINUATION_OPERATORS) Continuation.Operator else null
        else -> null
    }

    /** Groups the flat token stream into physical lines by token position line. */
    private fun toPhysicalLines(tokens: List<Token>): List<PhysicalLine> {
        val lines = mutableListOf<PhysicalLine>()
        var current = mutableListOf<Token>()
        var currentLine = 0
        for (t in tokens) {
            if (t is EofToken) continue
            val line = t.pos.line
            if (currentLine == 0) {
                currentLine = line
            }
            if (line != currentLine) {
                if (current.isNotEmpty()) lines.add(PhysicalLine(currentLine, current))
                current = mutableListOf()
                currentLine = line
            }
            current.add(t)
        }
        if (current.isNotEmpty()) lines.add(PhysicalLine(currentLine, current))
        return lines
    }
}

/** Builds a [SourcePosition] for test tokens. */
fun at(file: String = "TEST.ERB", line: Int, column: Int) = SourcePosition(file, line, column)
