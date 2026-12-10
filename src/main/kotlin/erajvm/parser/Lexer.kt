package erajvm.parser

/**
 * Hand-written eraBasic lexer, mirroring Emuera.EM's
 * `references/.../Script/Parser/LexicalAnalyzer.cs`.
 *
 * Produces a stream of [Token]s, each carrying its source position
 * (file, 1-based line, 1-based column) for error reporting. Keywords are
 * matched case-insensitively; identifiers allow Japanese characters and
 * underscores, with digits not allowed first. FORM strings are
 * backtick-delimited with raw content.
 */
class Lexer private constructor(
    private val source: String,
    private val fileName: String,
    private val chars: CharArray,
    private var pos: Int,
    private var line: Int,
    private var column: Int,
) {

    companion object {
        /** Tokenizes [source] (from file [fileName]) into a token stream ending with `EofToken`. */
        fun tokenize(source: String, fileName: String): List<Token> {
            val chars = source.toCharArray()
            val lexer = Lexer(source, fileName, chars, 0, 1, 1)
            val tokens = mutableListOf<Token>()
            while (true) {
                val token = lexer.nextToken()
                tokens.add(token)
                if (token is EofToken) break
            }
            return tokens
        }

        val KEYWORDS: Map<String, Keyword> = Keyword.entries.associateBy { it.name }

        /** `AND`, `OR`, `XOR`, `NOT` are reserved operator words, not identifiers. */
        val OPERATOR_WORDS: Map<String, Operator> = mapOf(
            "AND" to Operator.AND,
            "OR" to Operator.OR,
            "XOR" to Operator.XOR,
            "NOT" to Operator.NOT,
        )

        private fun canStartIdent(c: Char) = c == '_' || Character.isLetter(c)
        private fun canContinueIdent(c: Char) = c == '_' || Character.isLetterOrDigit(c)
        private fun isHexDigit(c: Char) = Character.isDigit(c) || c in 'a'..'f' || c in 'A'..'F'
        private fun isBinaryDigit(c: Char) = c == '0' || c == '1'
        private fun isOperatorStart(c: Char) = c in "+-*/%=!<>|&^~?#"
        private fun isSymbol(c: Char) = c in "()[]:,.;\${}"
    }

    /** Next char without consuming, or U+FFFD at end of source. */
    private fun current(): Char = if (pos < chars.size) chars[pos] else '￿'

    /** Next char without consuming (lookahead), or U+FFFD at end of source. */
    private fun next(): Char = if (pos + 1 < chars.size) chars[pos + 1] else '￿'

    /** Consume one char, updating line/column bookkeeping. */
    private fun shift() {
        val c = current()
        pos++
        if (c == '\n') {
            line++
            column = 1
        } else {
            column++
        }
    }

    private fun atEnd() = pos >= chars.size

    private fun error(message: String): Nothing =
        throw LexerException("$message (${fileName}:$line:$column)")

    /** Skips whitespace and comments. */
    private fun skipWhitespaceAndComments() {
        while (true) {
            when (current()) {
                ' ', '\t', '\r', '　' -> shift() // full-width space treated as whitespace
                '\n' -> shift()
                '\'' -> {
                    shift()
                    while (!atEnd() && current() != '\n') shift()
                }
                '/' -> {
                    if (next() == '/') {
                        shift(); shift()
                        while (!atEnd() && current() != '\n') shift()
                    } else return
                }
                else -> return
            }
        }
    }

    private fun nextToken(): Token {
        skipWhitespaceAndComments()
        val tokenPos = SourcePosition(fileName, line, column)
        val c = current()
        if (atEnd()) return EofToken

        return when {
            Character.isDigit(c) -> readNumber(tokenPos)
            c == '"' -> readString(tokenPos)
            c == '`' -> readForm(tokenPos)
            c == '@' -> {
                shift()
                if (canStartIdent(next())) {
                    LabelToken(readIdentRest(), tokenPos)
                } else {
                    SymbolToken('@', tokenPos)
                }
            }
            canStartIdent(c) -> readIdentOrKeyword(tokenPos)
            isOperatorStart(c) -> readOperator(tokenPos)
            isSymbol(c) -> { shift(); SymbolToken(c, tokenPos) }
            else -> error("unexpected character '$c'")
        }
    }

    private fun readNumber(tokenPos: SourcePosition): Token {
        val start = pos
        shift() // consume first digit
        if (chars[start] == '0' && (current() == 'x' || current() == 'X')) {
            shift()
            while (isHexDigit(current())) shift()
            return IntToken(source.substring(start + 2, pos).toLong(16), tokenPos)
        }
        if (chars[start] == '0' && (current() == 'b' || current() == 'B')) {
            shift()
            while (isBinaryDigit(current())) shift()
            return IntToken(source.substring(start + 2, pos).toLong(2), tokenPos)
        }
        while (Character.isDigit(current())) shift()
        return IntToken(source.substring(start, pos).toLong(), tokenPos)
    }

    private fun readString(tokenPos: SourcePosition): Token {
        shift() // consume opening "
        val sb = StringBuilder()
        while (true) {
            val c = current()
            if (atEnd()) error("unterminated string literal")
            if (c == '"') { shift(); return StrToken(sb.toString(), tokenPos) }
            if (c == '\n') { sb.append(c); shift(); continue }
            if (c == '\\') {
                shift()
                if (atEnd()) error("missing character after escape")
                val e = current()
                when (e) {
                    '\n' -> shift() // escaped line break: nothing appended
                    'n' -> { sb.append('\n'); shift() }
                    't' -> { sb.append('\t'); shift() }
                    '"' -> { sb.append('"'); shift() }
                    '\\' -> { sb.append('\\'); shift() }
                    's' -> { sb.append(' '); shift() }
                    'S' -> { sb.append('　'); shift() }
                    else -> { sb.append(e); shift() }
                }
                continue
            }
            sb.append(c)
            shift()
        }
    }

    private fun readForm(tokenPos: SourcePosition): Token {
        shift() // consume opening backtick
        val sb = StringBuilder()
        while (true) {
            val c = current()
            if (atEnd()) error("unterminated FORM string literal")
            if (c == '`') { shift(); return FormToken(sb.toString(), tokenPos) }
            if (c == '\n') { sb.append(c); shift(); continue }
            sb.append(c)
            shift()
        }
    }

    private fun readIdentOrKeyword(tokenPos: SourcePosition): Token {
        val name = readIdent()
        val upper = name.uppercase()
        return when {
            KEYWORDS.containsKey(upper) -> KeywordToken(KEYWORDS[upper]!!, tokenPos)
            OPERATOR_WORDS.containsKey(upper) -> OperatorToken(OPERATOR_WORDS[upper]!!, tokenPos)
            else -> IdentToken(name, tokenPos)
        }
    }

    private fun readIdent(): String {
        val start = pos
        shift()
        while (canContinueIdent(current())) shift()
        return source.substring(start, pos)
    }

    /** Identifier after a leading `@`. */
    private fun readIdentRest(): String {
        val start = pos
        while (canContinueIdent(current())) shift()
        return source.substring(start, pos)
    }

    private fun readOperator(tokenPos: SourcePosition): Token {
        val c = current()
        val n = next()
        val op = when {
            c == '=' && n == '=' -> { shift(); shift(); Operator.EQ }
            c == '!' && n == '=' -> { shift(); shift(); Operator.NE }
            c == '<' && n == '=' -> { shift(); shift(); Operator.LE }
            c == '<' && n == '>' -> { shift(); shift(); Operator.NE }
            c == '<' && n == '<' -> { shift(); shift(); Operator.LSH }
            c == '>' && n == '=' -> { shift(); shift(); Operator.GE }
            c == '>' && n == '>' -> { shift(); shift(); Operator.RSH }
            c == '&' && n == '&' -> { shift(); shift(); Operator.AND }
            c == '|' && n == '|' -> { shift(); shift(); Operator.OR }
            c == '^' && n == '^' -> { shift(); shift(); Operator.XOR }
            c == '+' && n == '+' -> { shift(); shift(); Operator.INCR }
            c == '-' && n == '-' -> { shift(); shift(); Operator.DECR }
            c == '!' && n == '&' -> { shift(); shift(); Operator.NAND }
            c == '!' && n == '|' -> { shift(); shift(); Operator.NOR }
            c == '+' -> { shift(); Operator.PLUS }
            c == '-' -> { shift(); Operator.MINUS }
            c == '*' -> { shift(); Operator.MULT }
            c == '/' -> { shift(); Operator.DIV }
            c == '%' -> { shift(); Operator.MOD }
            c == '=' -> { shift(); Operator.ASSIGN }
            c == '<' -> { shift(); Operator.LT }
            c == '>' -> { shift(); Operator.GT }
            c == '&' -> { shift(); Operator.BAND }
            c == '|' -> { shift(); Operator.BOR }
            c == '^' -> { shift(); Operator.BXOR }
            c == '~' -> { shift(); Operator.BNOT }
            c == '!' -> { shift(); Operator.NOT }
            c == '?' -> { shift(); Operator.TERNARY_A }
            c == '#' -> { shift(); Operator.TERNARY_B }
            else -> error("unrecognized operator '$c'")
        }
        return OperatorToken(op, tokenPos)
    }
}

/** Thrown when source cannot be tokenized. */
class LexerException(message: String) : IllegalArgumentException(message)
