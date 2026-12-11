package erajvm.vm.compiler

import erajvm.parser.Operator
import erajvm.parser.expression.ArrayRef
import erajvm.parser.expression.BinaryOp
import erajvm.parser.expression.Call
import erajvm.parser.expression.CharaVarRef
import erajvm.parser.expression.ExprAst
import erajvm.parser.expression.IntLiteral
import erajvm.parser.expression.Paren
import erajvm.parser.expression.StrLiteral
import erajvm.parser.expression.Ternary
import erajvm.parser.expression.UnaryOp
import erajvm.parser.expression.VarRef
import erajvm.vm.FunctionBuilder
import erajvm.vm.Instruction
import erajvm.vm.VariableCode
import erajvm.vm.isArray1D
import erajvm.vm.isArray2D
import erajvm.vm.isArray3D
import erajvm.vm.VariableStore

/**
 * Compiles an [ExprAst] into a flat instruction vector on [FunctionBuilder], mirroring
 * Emuera's expression compiler (`Script/Statements/Expression/ExpressionParser.cs`).
 *
 * Every sub-expression is evaluated into an execution cell (allocated via the builder's
 * cell space), and [compile] leaves the whole expression's value in [targetCell] by
 * emitting a final [Instruction.Assign]. Temporaries use the builder's cells so the
 * operand pool's [OperandPool.cellCount] covers them.
 *
 * Variables are resolved through [VariableResolver] and read at runtime by
 * [Instruction.LoadVar] (the [VariableEvaluator] is the one place that touches
 * [VariableStore]). Built-in calls dispatch through [BuiltinFunctionDispatcher] at
 * runtime via [Instruction.CallBuiltin]; anything else is a user [Instruction.Call].
 *
 * Bare array names pick up an implicit index `0` (`A` means `A:0`), as Emuera does,
 * since every built-in integer/string variable is a 1D array.
 */
class ExpressionCompiler(
    private val store: VariableStore = VariableStore(),
    /**
     * The first execution cell this compiler may allocate, for callers that
     * want to reserve leading cells; the ERB function compiler starts at 0 —
     * CALL arguments bind into the callee's scoped ARG/ARGS storage, not
     * cells. Standalone use defaults to 0.
     */
    firstCell: Int = 0,
    /**
     * The function being compiled, which bare `LOCAL`/`ARG` references scope
     * themselves to (task 2.7). Null at top level.
     */
    private val enclosingFunction: String? = null,
) {

    private var nextCell = firstCell
    private var labelCounter = 0

    private fun context() = ResolveContext(store, charaIndex = null, enclosingFunction = enclosingFunction)

    /**
     * Compiles [ast] so its value ends up in [targetCell], returning [targetCell].
     */
    fun compile(
        ast: ExprAst,
        targetCell: Int,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
    ): Int {
        val resultCell = compileExpr(ast, builder, resolver, context(), dispatcher)
        if (resultCell != targetCell) {
            builder.emit(Instruction.Assign(builder.cell(targetCell), builder.cell(resultCell)))
        }
        return targetCell
    }

    private fun allocCell(): Int = nextCell++

    /**
     * Allocates one execution cell from this compiler's counter. The statement
     * compiler borrows this for its own scratch cells so the two compilers
     * share one cell space; section 6's function compiler passes
     * [firstCell] past the reserved argument cells.
     */
    fun allocateCell(): Int = allocCell()

    private fun newLabel(): String = ".L${++labelCounter}"

    private fun compileExpr(
        ast: ExprAst,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        context: ResolveContext,
        dispatcher: BuiltinFunctionDispatcher,
    ): Int = when (ast) {
        is IntLiteral -> litCell(ast.value, builder)
        is StrLiteral -> litCell(ast.value, builder)
        is VarRef -> readVariableCell(ast.name, ast.scope, builder, resolver, context)
        is ArrayRef -> readArrayCell(ast, builder, resolver, context, dispatcher)
        is CharaVarRef -> readCharaCell(ast, builder, resolver, context, dispatcher)
        is Call -> compileCall(ast, builder, resolver, context, dispatcher)
        is BinaryOp -> compileBinary(ast, builder, resolver, context, dispatcher)
        is UnaryOp -> compileUnary(ast, builder, resolver, context, dispatcher)
        is Ternary -> compileTernary(ast, builder, resolver, context, dispatcher)
        is Paren -> compileExpr(ast.inner, builder, resolver, context, dispatcher)
    }

    private fun litCell(value: Any, builder: FunctionBuilder): Int {
        val cellIdx = allocCell()
        builder.emit(Instruction.Assign(builder.cell(cellIdx), builder.const(value)))
        return cellIdx
    }

    /** Resolves a scalar variable name and emits a LoadVar into a fresh cell. */
    private fun readVariableCell(
        name: String,
        scope: String?,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        context: ResolveContext,
    ): Int {
        val resolved = resolver.resolve(name, context, scope)
        val cellIdx = allocCell()
        val charaCell = resolved.charaIndex?.let { constCell(it, builder) }
        val scopeCell = resolved.scope?.let { constCell(it, builder) }
        val indexCells = indexCellsFor(resolved.code, resolved.indices.map { constCell(it, builder) }, builder)
        val varRef = builder.varRef(resolved.code, charaCell, scopeCell, *indexCells.toIntArray())
        builder.emit(Instruction.LoadVar(builder.cell(cellIdx), varRef))
        return cellIdx
    }

    /** Resolves an array reference (index expressions evaluated at runtime) and emits LoadVar. */
    private fun readArrayCell(
        ast: ArrayRef,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        context: ResolveContext,
        dispatcher: BuiltinFunctionDispatcher,
    ): Int {
        val resolved = resolver.resolve(ast.name, context, ast.scope)
        val indexCells = ast.indices.map { compileExpr(it, builder, resolver, context, dispatcher) }
        val charaCell = resolved.charaIndex?.let { constCell(it, builder) }
        val scopeCell = resolved.scope?.let { constCell(it, builder) }
        // A user #DIM array's first index is its creation-order id; the rest
        // are the element indices.
        val fullIndices = indexCellsFor(
            resolved.code,
            resolved.indices.map { constCell(it, builder) } + indexCells,
            builder,
        )
        val cellIdx = allocCell()
        val varRef = builder.varRef(resolved.code, charaCell, scopeCell, *fullIndices.toIntArray())
        builder.emit(Instruction.LoadVar(builder.cell(cellIdx), varRef))
        return cellIdx
    }

    /** Resolves a character-data variable whose chara number is an expression. */
    private fun readCharaCell(
        ast: CharaVarRef,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        context: ResolveContext,
        dispatcher: BuiltinFunctionDispatcher,
    ): Int {
        val charaCell = compileExpr(ast.chara, builder, resolver, context, dispatcher)
        val resolved = resolver.resolve(ast.variable, context)
        val cellIdx = allocCell()
        val indexCells = indexCellsFor(resolved.code, emptyList(), builder)
        val varRef = builder.varRef(resolved.code, charaCell, null, *indexCells.toIntArray())
        builder.emit(Instruction.LoadVar(builder.cell(cellIdx), varRef))
        return cellIdx
    }

    /**
     * Returns [provided] padded with implicit index-0 cells up to [code]'s arity,
     * so a bare array name (`A`) reads as `A:0` as Emuera does. Array refs that
     * already supply enough indices pass through unchanged.
     */
    private fun indexCellsFor(
        code: VariableCode,
        provided: List<Int>,
        builder: FunctionBuilder,
    ): List<Int> {
        val needed = when {
            code == VariableCode.VAR || code == VariableCode.VARS -> return provided
            code.isArray3D -> 3
            code.isArray2D -> 2
            code.isArray1D -> 1
            else -> 0
        }
        if (provided.size >= needed) return provided
        val filled = provided.toMutableList()
        while (filled.size < needed) {
            filled.add(constCell(0L, builder))
        }
        return filled
    }

    /** Allocates a cell holding the compile-time constant [value]. */
    private fun constCell(value: Any, builder: FunctionBuilder): Int {
        val cellIdx = allocCell()
        builder.emit(Instruction.Assign(builder.cell(cellIdx), builder.const(value)))
        return cellIdx
    }

    private fun compileCall(
        ast: Call,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        context: ResolveContext,
        dispatcher: BuiltinFunctionDispatcher,
    ): Int {
        val argCells = ast.args.map { compileExpr(it, builder, resolver, context, dispatcher) }
        val argPool = argCells.map { builder.cell(it) }.toIntArray()
        val cellIdx = allocCell()
        val code = byName(ast.name)
        if (code != null && dispatcher.hasHandler(code)) {
            builder.emit(Instruction.CallBuiltin(builder.cell(cellIdx), builder.const(code), argPool))
        } else {
            builder.emit(Instruction.Call(builder.const(ast.name), builder.cell(cellIdx), argPool))
        }
        return cellIdx
    }

    private fun compileBinary(
        ast: BinaryOp,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        context: ResolveContext,
        dispatcher: BuiltinFunctionDispatcher,
    ): Int {
        val left = compileExpr(ast.left, builder, resolver, context, dispatcher)
        val right = compileExpr(ast.right, builder, resolver, context, dispatcher)
        val cellIdx = allocCell()
        when (ast.op) {
            Operator.AND -> compileAnd(left, right, builder.cell(cellIdx), builder)
            Operator.OR -> compileOr(left, right, builder.cell(cellIdx), builder)
            // NAND / NOR have no dedicated opcode; compose them from AND/OR + BNOT.
            Operator.NAND -> {
                val tmp = allocCell()
                builder.emit(binaryInstr(Operator.BAND, builder.cell(tmp), builder.cell(left), builder.cell(right)))
                builder.emit(Instruction.Bnot(builder.cell(cellIdx), builder.cell(tmp)))
            }
            Operator.NOR -> {
                val tmp = allocCell()
                builder.emit(binaryInstr(Operator.BOR, builder.cell(tmp), builder.cell(left), builder.cell(right)))
                builder.emit(Instruction.Bnot(builder.cell(cellIdx), builder.cell(tmp)))
            }
            else -> builder.emit(binaryInstr(ast.op, builder.cell(cellIdx), builder.cell(left), builder.cell(right)))
        }
        return cellIdx
    }

    private fun binaryInstr(op: Operator, target: Int, left: Int, right: Int): Instruction =
        when (op) {
            Operator.PLUS -> Instruction.Add(target, left, right)
            Operator.MINUS -> Instruction.Sub(target, left, right)
            Operator.MULT -> Instruction.Mul(target, left, right)
            Operator.DIV -> Instruction.Div(target, left, right)
            Operator.MOD -> Instruction.Mod(target, left, right)
            Operator.EQ -> Instruction.Eq(target, left, right)
            Operator.NE -> Instruction.Ne(target, left, right)
            Operator.LT -> Instruction.Lt(target, left, right)
            Operator.GT -> Instruction.Gt(target, left, right)
            Operator.LE -> Instruction.Le(target, left, right)
            Operator.GE -> Instruction.Ge(target, left, right)
            Operator.BAND -> Instruction.Band(target, left, right)
            Operator.BOR -> Instruction.Bor(target, left, right)
            Operator.XOR -> Instruction.Bxor(target, left, right)
            Operator.BXOR -> Instruction.Bxor(target, left, right)
            Operator.LSH -> Instruction.Lsh(target, left, right)
            Operator.RSH -> Instruction.Rsh(target, left, right)
            else -> throw CompileException("unsupported binary operator $op")
        }

    // `a && b` short-circuits: b is not evaluated when a is falsy. Result is 1/0.
    private fun compileAnd(left: Int, right: Int, cell: Int, builder: FunctionBuilder) {
        val done = newLabel()
        builder.emit(Instruction.Assign(cell, builder.const(0L)))
        builder.emit(Instruction.If(builder.cell(left), builder.labelRef(done)))
        builder.emit(Instruction.If(builder.cell(right), builder.labelRef(done)))
        builder.emit(Instruction.Assign(cell, builder.const(1L)))
        builder.markLabel(done)
    }

    // `a || b` short-circuits: b is not evaluated when a is truthy. Result is 1/0.
    private fun compileOr(left: Int, right: Int, cell: Int, builder: FunctionBuilder) {
        val leftFalsy = newLabel()
        val done = newLabel()
        builder.emit(Instruction.If(builder.cell(left), builder.labelRef(leftFalsy)))
        builder.emit(Instruction.Assign(cell, builder.const(1L)))
        builder.emit(Instruction.Jump(builder.labelRef(done)))
        builder.markLabel(leftFalsy)
        builder.emit(Instruction.Assign(cell, builder.const(0L)))
        builder.emit(Instruction.If(builder.cell(right), builder.labelRef(done)))
        builder.emit(Instruction.Assign(cell, builder.const(1L)))
        builder.markLabel(done)
    }

    private fun compileUnary(
        ast: UnaryOp,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        context: ResolveContext,
        dispatcher: BuiltinFunctionDispatcher,
    ): Int {
        val operand = compileExpr(ast.operand, builder, resolver, context, dispatcher)
        return when (ast.op) {
            Operator.MINUS -> {
                val cellIdx = allocCell()
                builder.emit(Instruction.Neg(builder.cell(cellIdx), builder.cell(operand)))
                cellIdx
            }
            Operator.NOT -> {
                val cellIdx = allocCell()
                builder.emit(Instruction.Not(builder.cell(cellIdx), builder.cell(operand)))
                cellIdx
            }
            Operator.BNOT -> {
                val cellIdx = allocCell()
                builder.emit(Instruction.Bnot(builder.cell(cellIdx), builder.cell(operand)))
                cellIdx
            }
            Operator.PLUS -> operand // unary + is a noop
            else -> throw CompileException("unsupported unary operator ${ast.op}")
        }
    }

    private fun compileTernary(
        ast: Ternary,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        context: ResolveContext,
        dispatcher: BuiltinFunctionDispatcher,
    ): Int {
        val cond = compileExpr(ast.cond, builder, resolver, context, dispatcher)
        val cellIdx = allocCell()
        val rightLabel = newLabel()
        val done = newLabel()
        // Emuera's `cond ? left # right`: jump to right when cond is falsy.
        builder.emit(Instruction.If(builder.cell(cond), builder.labelRef(rightLabel)))
        val leftCell = compileExpr(ast.left, builder, resolver, context, dispatcher)
        builder.emit(Instruction.Assign(builder.cell(cellIdx), builder.cell(leftCell)))
        builder.emit(Instruction.Jump(builder.labelRef(done)))
        builder.markLabel(rightLabel)
        val rightCell = compileExpr(ast.right, builder, resolver, context, dispatcher)
        builder.emit(Instruction.Assign(builder.cell(cellIdx), builder.cell(rightCell)))
        builder.markLabel(done)
        return cellIdx
    }
}
