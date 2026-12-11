package erajvm.parser.expression

import erajvm.parser.EofToken
import erajvm.parser.IdentToken
import erajvm.parser.IntToken
import erajvm.parser.LabelToken
import erajvm.parser.Operator
import erajvm.parser.OperatorToken
import erajvm.parser.SourcePosition
import erajvm.parser.StrToken
import erajvm.parser.SymbolToken
import erajvm.parser.Token

/**
 * Pratt-style expression parser producing an [ExprAst] from a token stream.
 *
 * Mirrors Emuera.EM's `ExpressionParser.cs` / `OperatorCode.cs` precedence:
 * multiply/divide/modulo > add/subtract > shift > comparison > equality >
 * bitwise > logical > ternary `? ... # ...`
 * `? ... # ...`. Left-associative binary operators; prefix unary `-`, `+`,
 * `NOT`, `~`.
 *
 * Emuera's `++`/`--`, `p`/`e` number suffixes, `#DEFINE` macros and
 * `@"..."` form strings are not yet handled — they can be added here as the
 * VM's expression evaluation (section 5+) needs them.
 */
class ExpressionParser private constructor(
    private val tokens: List<Token>,
    private var pos: Int = 0,
) {

    companion object {
        /** Parses [tokens] into a single [ExprAst], requiring the stream to end at `EofToken`. */
        fun parse(tokens: List<Token>): ExprAst {
            val parser = ExpressionParser(tokens)
            val expr = parser.parseExpression()
            parser.expectEnd()
            return expr
        }
    }

    private fun current(): Token = tokens[pos]
    private fun advance() { pos++ }

    /** A full expression: binary chain, then the lowest-precedence ternary. */
    private fun parseExpression(): ExprAst {
        val cond = parseBinary(0)
        val first = current()
        return if (first is OperatorToken && first.op == Operator.TERNARY_A) {
            advance() // '?'
            val left = parseExpression()
            expectOp(Operator.TERNARY_B) // '#'
            val right = parseExpression()
            Ternary(cond, left, right, cond.pos)
        } else cond
    }

    /** Left-associative binary chain; stops below [minPrec]. */
    private fun parseBinary(minPrec: Int): ExprAst {
        var lhs = parsePrefix()
        while (true) {
            val tok = current()
            val op = binaryOperator(tok) ?: break
            val prec = precedence(op)
            if (prec < minPrec) break
            advance()
            val rhs = parseBinary(prec + 1)
            lhs = BinaryOp(lhs, op, rhs, lhs.pos)
        }
        return lhs
    }

    /** Prefix: literals, variables/calls, parenthesized groups, unary operators. */
    private fun parsePrefix(): ExprAst {
        val tok = current()
        return when (tok) {
            is IntToken -> { advance(); IntLiteral(tok.value, tok.pos) }
            is StrToken -> { advance(); StrLiteral(tok.value, tok.pos) }
            is IdentToken -> parseIdent(tok)
            is OperatorToken -> parseUnary(tok)
            is SymbolToken -> {
                if (tok.ch == '(') {
                    advance()
                    val inner = parseExpression()
                    expectSymbol(')')
                    inner
                } else {
                    error("unexpected symbol '${tok.ch}' in expression")
                }
            }
            else -> error("unexpected token in expression: $tok")
        }
    }

    private fun parseIdent(tok: IdentToken): ExprAst {
        advance()
        val name = tok.name
        val scope = parseScopeOperand()
        return when (val next = current()) {
            is SymbolToken -> when (next.ch) {
                '(' -> parseCall(name, tok.pos)
                ':' -> parseArrayRef(name, tok.pos, scope)
                else -> VarRef(name, tok.pos, scope)
            }
            else -> VarRef(name, tok.pos, scope)
        }
    }

    /**
     * Reads Emuera's `VAR@FUNCNAME` name operand, the `subId` of
     * `ExpressionParser.ReduceVariableIdentifier`. The lexer folds `@NAME` into a
     * [LabelToken], so a label token directly after a variable identifier is the
     * scope operand — which is also the only place an expression can hold one.
     */
    private fun parseScopeOperand(): String? {
        val tok = current()
        if (tok !is LabelToken) return null
        advance()
        return tok.name
    }

    /** `name ( arg, ... )`. A trailing comma before `)` adds no argument. */
    private fun parseCall(name: String, pos: SourcePosition): ExprAst {
        advance() // '('
        val args = mutableListOf<ExprAst>()
        val first = current()
        if (!(first is SymbolToken && first.ch == ')')) {
            while (true) {
                args.add(parseExpression())
                when (val t = current()) {
                    is SymbolToken -> when (t.ch) {
                        ',' -> {
                            advance()
                            val nxt = current()
                            if (nxt is SymbolToken && nxt.ch == ')') {
                                advance()
                                return Call(name, args, pos)
                            }
                        }
                        ')' -> { advance(); return Call(name, args, pos) }
                        else -> error("expected ',' or ')' in call arguments")
                    }
                    else -> error("expected ',' or ')' in call arguments")
                }
            }
        }
        advance() // ')'
        return Call(name, args, pos)
    }

    /** `name : index : index ...` (`FLAG:0`, `DA:0:1`). */
    private fun parseArrayRef(name: String, pos: SourcePosition, scope: String? = null): ExprAst {
        val indices = mutableListOf<ExprAst>()
        while (true) {
            val t = current()
            if (!(t is SymbolToken && t.ch == ':')) break
            advance()
            indices.add(parseExpression())
        }
        return ArrayRef(name, indices, pos, scope)
    }

    /** Prefix unary: `-`, `+` (no-op), `NOT`, `~`. */
    private fun parseUnary(tok: OperatorToken): ExprAst {
        advance()
        val operand = parsePrefix()
        return when (tok.op) {
            Operator.PLUS -> operand
            Operator.MINUS, Operator.NOT, Operator.BNOT -> UnaryOp(tok.op, operand, tok.pos)
            else -> error("unexpected unary operator ${tok.op}")
        }
    }

    private fun binaryOperator(tok: Token): Operator? = when (tok) {
        is OperatorToken -> when (tok.op) {
            Operator.PLUS, Operator.MINUS, Operator.MULT, Operator.DIV, Operator.MOD,
            Operator.LT, Operator.GT, Operator.LE, Operator.GE,
            Operator.EQ, Operator.NE,
            Operator.AND, Operator.OR, Operator.XOR, Operator.NAND, Operator.NOR,
            Operator.BAND, Operator.BOR, Operator.BXOR,
            Operator.LSH, Operator.RSH -> tok.op
            else -> null
        }
        else -> null
    }

    /** Emuera's operator priorities, tightest first (`OperatorCode.cs`). */
    private fun precedence(op: Operator): Int = when (op) {
        Operator.MULT, Operator.DIV, Operator.MOD -> 6
        Operator.PLUS, Operator.MINUS -> 5
        Operator.LSH, Operator.RSH -> 4
        Operator.LT, Operator.GT, Operator.LE, Operator.GE -> 3
        Operator.EQ, Operator.NE -> 2
        Operator.BAND, Operator.BOR, Operator.BXOR -> 1
        Operator.AND, Operator.OR, Operator.XOR, Operator.NAND, Operator.NOR -> 0
        else -> -1
    }

    private fun expectOp(op: Operator) {
        val t = current()
        if (!(t is OperatorToken && t.op == op)) error("expected operator $op, found $t")
        advance()
    }

    private fun expectSymbol(ch: Char) {
        val t = current()
        if (!(t is SymbolToken && t.ch == ch)) error("expected symbol '$ch', found $t")
        advance()
    }

    private fun expectEnd() {
        val t = current()
        if (t !is EofToken) error("unexpected token after expression: $t")
    }

    private fun error(msg: String): Nothing =
        throw IllegalArgumentException("expression parse error at ${current().pos}: $msg")
}
