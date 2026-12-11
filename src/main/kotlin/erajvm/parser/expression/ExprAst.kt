package erajvm.parser.expression

import erajvm.parser.Operator
import erajvm.parser.SourcePosition

/**
 * The expression AST, mirroring Emuera.EM's
 * `references/.../Statements/Expression/ExpressionParser.cs` (`AExpression`
 * hierarchy) and `OperatorCode.cs`.
 *
 * Nodes carry their source position for error reporting. The inner expressions
 * of `Call`/`ArrayRef`/`CharaVarRef`/segment expressions are resolved to
 * variables and functions later (section 5+); this parser only builds the
 * source tree.
 *
 * Emuera's precedence (tightest first), from `OperatorCode.cs` priorities:
 * multiply/divide/modulo > add/subtract > shift > comparison >
 * equality > bitwise > logical > ternary `? ... # ...`.
 */
sealed interface ExprAst {
    val pos: SourcePosition
}

sealed interface Literal : ExprAst

/** An integer literal (`123`, `0xFF`, `0b1010`). */
data class IntLiteral(val value: Long, override val pos: SourcePosition) : Literal

/** A string literal (`"hello"`). */
data class StrLiteral(val value: String, override val pos: SourcePosition) : Literal

/**
 * A simple variable reference (`A`, `MONEY`, `TARGET`).
 *
 * [scope] is Emuera's `VAR@FUNCNAME` name operand (`LOCAL@EVENTFIRST`),
 * naming the function whose instance of a function-scoped variable is meant;
 * null when the source didn't write one.
 */
data class VarRef(
    val name: String,
    override val pos: SourcePosition,
    val scope: String? = null,
) : ExprAst

/** An array reference with `:index` chains (`FLAG:0`, `DA:0:1`). */
data class ArrayRef(
    val name: String,
    val indices: List<ExprAst>,
    override val pos: SourcePosition,
    val scope: String? = null,
) : ExprAst

/** A character-data variable (`ABL` of a given chara, expressed as an array ref). */
data class CharaVarRef(val chara: ExprAst, val variable: String, override val pos: SourcePosition) : ExprAst

/** A function call (`F(1, 2)`). */
data class Call(val name: String, val args: List<ExprAst>, override val pos: SourcePosition) : ExprAst

/** `left op right`. */
data class BinaryOp(val left: ExprAst, val op: Operator, val right: ExprAst, override val pos: SourcePosition) : ExprAst

/** `op operand` (prefix `-`, `NOT`, `~`, `+`). */
data class UnaryOp(val op: Operator, val operand: ExprAst, override val pos: SourcePosition) : ExprAst

/** `cond ? left # right` (Emuera's ternary, `#` stands in for `:`). */
data class Ternary(val cond: ExprAst, val left: ExprAst, val right: ExprAst, override val pos: SourcePosition) : ExprAst

/** Parentheses `( ... )`. Grouping is absorbed during parsing, so this node is
 * only produced when the source explicitly needs to preserve the grouping. */
data class Paren(val inner: ExprAst, override val pos: SourcePosition) : ExprAst
