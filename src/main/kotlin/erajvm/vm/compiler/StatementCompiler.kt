package erajvm.vm.compiler

import erajvm.parser.EofToken
import erajvm.parser.IdentToken
import erajvm.parser.Keyword
import erajvm.parser.KeywordToken
import erajvm.parser.LabelToken
import erajvm.parser.Lexer
import erajvm.parser.Operator
import erajvm.parser.OperatorToken
import erajvm.parser.SourcePosition
import erajvm.parser.SymbolToken
import erajvm.parser.Token
import erajvm.parser.arguments.ArrayArgument
import erajvm.parser.arguments.Argument
import erajvm.parser.arguments.ArgumentParser
import erajvm.parser.arguments.CommandTable
import erajvm.parser.arguments.ExpressionArgument
import erajvm.parser.arguments.FormArgument
import erajvm.parser.arguments.FunctionArgument
import erajvm.parser.arguments.LabelArgument
import erajvm.parser.arguments.StrArgument
import erajvm.parser.arguments.splitTopLevelComma
import erajvm.parser.expression.CharaVarRef
import erajvm.parser.expression.ExprAst
import erajvm.parser.expression.ExpressionParser
import erajvm.parser.expression.IntLiteral
import erajvm.parser.expression.VarRef
import erajvm.parser.logicallines.BraceSegment
import erajvm.parser.logicallines.FormParser
import erajvm.parser.logicallines.FormSegment
import erajvm.parser.logicallines.FormString
import erajvm.parser.logicallines.LogicalLine
import erajvm.parser.logicallines.PercentSegment
import erajvm.parser.logicallines.TripleKind
import erajvm.parser.logicallines.TripleSegment
import erajvm.parser.logicallines.YenAtSegment
import erajvm.vm.FunctionBuilder
import erajvm.vm.Instruction
import erajvm.vm.VariableCode
import erajvm.vm.VariableStore
import erajvm.vm.isArray1D
import erajvm.vm.isArray2D
import erajvm.vm.isArray3D

/**
 * Compiles one logical statement line at a time into [Instruction]s on a
 * [FunctionBuilder], mirroring Emuera's `ArgumentBuilder` → `*_Instruction`
 * split: the [ArgumentParser] (with [CommandTable]) turns a line's argument
 * tokens into typed [Argument]s, and the per-command handler here emits the
 * opcode sequence.
 *
 * Control-flow blocks (IF/ELSE/ENDIF, FOR/NEXT, WHILE/WEND, REPEAT/REND,
 * TRY/CATCH/ENDCATCH) span several logical lines, so [compile] is driven by a
 * per-function block stack: each opener allocates its labels up front and
 * pushes a frame; each closer pops it. [compileAll] runs a whole body and
 * rejects unclosed blocks. The function compiler (section 6) drives [compile]
 * line by line; `compileAll` is the test driver.
 *
 * All scratch cells come from the shared [ExpressionCompiler] counter, so a
 * function's cell space has one owner; the ERB function compiler (section 6)
 * drives [compile] line by line per function, and CALL arguments bind through
 * the callee's scoped ARG/ARGS storage, not cells.
 *
 * `$label` lines (the lexer's `'$'` + identifier) mark goto-label targets; the
 * ERB loader never parses them, so the compiler owns them.
 */
class StatementCompiler(
    private val enclosingFunction: String?,
    private val store: VariableStore,
) {

    private val argParser = ArgumentParser()
    private val blockStack = ArrayDeque<BlockFrame>()
    private var labelCounter = 0

    /** Compiles [line] into [builder] (task 5.1). */
    fun compile(
        line: LogicalLine,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        try {
            compileLine(line, builder, resolver, dispatcher, exprCompiler)
        } catch (e: CompileException) {
            throw e
        } catch (e: IllegalArgumentException) {
            throw CompileException(
                "lines ${line.originalLineRange.first}-${line.originalLineRange.last}: ${e.message}", e,
            )
        }
    }

    /** Compiles every [lines] in order, then rejects unclosed blocks. */
    fun compileAll(
        lines: List<LogicalLine>,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        for (line in lines) compile(line, builder, resolver, dispatcher, exprCompiler)
        val open = blockStack.firstOrNull()
        if (open != null) {
            throw CompileException("unclosed ${open.kindName} block at end of function $enclosingFunction")
        }
    }

    // ---------------------------------------------------------------- dispatch

    private fun compileLine(
        line: LogicalLine,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        val tokens = line.tokens
        val head = tokens.firstOrNull()
            ?: throw CompileException("empty logical line ${line.originalLineRange}")
        when (head) {
            is SymbolToken -> {
                if (head.ch != '$') throw CompileException("unexpected '${head.ch}' at line start")
                // `$NAME` — a goto-label definition (task 5.25).
                val name = tokens.getOrNull(1) as? IdentToken
                    ?: throw CompileException("expected a label name after '$'")
                builder.markLabel(name.name)
            }
            is KeywordToken -> compileKeyword(head.keyword, line, builder, resolver, dispatcher, exprCompiler)
            is IdentToken -> compileHeadName(head.name, line, builder, resolver, dispatcher, exprCompiler)
            else -> throw CompileException(
                "unexpected token at line start: $head (lines ${line.originalLineRange})",
            )
        }
    }

    private fun compileKeyword(
        keyword: Keyword,
        line: LogicalLine,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        // Block structure is parsed per construct, never through ArgumentParser.
        when (keyword) {
            Keyword.IF -> compileIf(line, builder, resolver, dispatcher, exprCompiler)
            Keyword.ELSEIF -> compileElseIf(line, builder, resolver, dispatcher, exprCompiler)
            Keyword.ELSE -> compileElse(builder)
            Keyword.ENDIF -> compileEndIf(builder)
            Keyword.FOR -> compileFor(line, builder, resolver, dispatcher, exprCompiler)
            Keyword.NEXT, Keyword.REND -> compileNext(line, builder)
            Keyword.WHILE -> compileWhile(line, builder, resolver, dispatcher, exprCompiler)
            Keyword.WEND -> compileWend(builder)
            Keyword.REPEAT -> compileRepeat(line, builder, resolver, dispatcher, exprCompiler)
            Keyword.TRY -> compileTry(builder)
            Keyword.CATCH -> compileCatch(builder)
            Keyword.ENDCATCH -> compileEndCatch(builder)
            Keyword.SET -> compileSet(line, builder, resolver, dispatcher, exprCompiler)
            else -> compileCommand(keyword.name, line, builder, resolver, dispatcher, exprCompiler)
        }
    }

    /** A line starting with an identifier: assignment, increment, or command. */
    private fun compileHeadName(
        name: String,
        line: LogicalLine,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        val assign = topLevelAssign(line.tokens)
        if (assign != null) {
            compileAssignment(assign, builder, resolver, dispatcher, exprCompiler)
            return
        }
        if (CommandTable.contains(name)) {
            compileCommand(name.uppercase(), line, builder, resolver, dispatcher, exprCompiler)
            return
        }
        throw CompileException(
            "unknown command '$name' (lines ${line.originalLineRange.first}-${line.originalLineRange.last})",
        )
    }

    private fun compileCommand(
        command: String,
        line: LogicalLine,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        if (!CommandTable.contains(command)) {
            throw CompileException("unknown command $command")
        }
        val args = argParser.parse(command, line.tokens.drop(1))
        when (command) {
            "PRINT", "PRINTV", "PRINTS" ->
                compilePrint(args, newline = false, builder, resolver, dispatcher, exprCompiler)
            "PRINTL", "PRINTW" ->
                compilePrint(args, newline = true, builder, resolver, dispatcher, exprCompiler)
            "PRINTFORM" ->
                compilePrintForm(args, newline = false, builder, resolver, dispatcher, exprCompiler, line)
            "PRINTFORML" ->
                compilePrintForm(args, newline = true, builder, resolver, dispatcher, exprCompiler, line)
            "PRINTBUTTON" -> compilePrintButton(args, builder, resolver, dispatcher, exprCompiler)
            "HTML_PRINT" -> compileHtmlPrint(args, builder, resolver, dispatcher, exprCompiler, line)
            "GOTO", "JUMP" -> compileGoto(args, builder) // task 5.10
            "CALL" -> compileCall(args, builder, resolver, dispatcher, exprCompiler) // task 5.7
            "RETURN" -> compileReturn(args, builder, resolver, dispatcher, exprCompiler) // task 5.8
            "SAVEDATA" -> compileSaveData(args, builder, resolver, dispatcher, exprCompiler) // task 5.14
            "LOADDATA" -> compileLoadData(args, builder, resolver, dispatcher, exprCompiler) // task 5.15
            "GETTIME" -> compileGetTime(builder, resolver, dispatcher, exprCompiler) // task 5.16
            "INPUT", "INPUTS" ->
                compileInput(if (command == "INPUTS") VariableCode.RESULTS else VariableCode.RESULT, builder, resolver, exprCompiler) // task 5.17
            "TINPUT" -> compileTInput(args, builder, resolver, dispatcher, exprCompiler) // task 5.18
            "ONEINPUT" -> compileTargetedInput(VariableCode.RESULT, builder, resolver, exprCompiler) { t ->
                builder.emit(Instruction.OneInput(t))
            } // task 5.19
            "MENUINPUT" -> compileTargetedInput(VariableCode.RESULT, builder, resolver, exprCompiler) { t ->
                builder.emit(Instruction.MenuInput(t))
            } // task 5.20
            "NUMINPUT" -> compileNumInput(args, builder, resolver, dispatcher, exprCompiler) // task 5.21
            "ADDCHARA" -> compileAddChara(args, builder, resolver, dispatcher, exprCompiler) // task 5.22
            "DELCHARA" -> compileDelChara(args, builder, resolver, dispatcher, exprCompiler) // task 5.23
            "QUIT" -> builder.emit(Instruction.Quit()) // task 5.24
            else -> throw CompileException(
                "command $command is not supported by the statement compiler yet",
            )
        }
    }

    // ------------------------------------------------------- shared expression

    private fun parseExpr(tokens: List<Token>): ExprAst =
        ExpressionParser.parse(tokens + listOf(EofToken))

    /** Compiles [ast] into a fresh cell and returns the cell index. */
    private fun exprCell(
        ast: ExprAst,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ): Int {
        val cell = exprCompiler.allocateCell()
        exprCompiler.compile(ast, cell, builder, resolver, dispatcher)
        return cell
    }

    private fun exprCellOfTokens(
        tokens: List<Token>,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ): Int = exprCell(parseExpr(tokens), builder, resolver, dispatcher, exprCompiler)

    /** Allocates a cell holding the compile-time constant [value]. */
    private fun constCell(value: Any, exprCompiler: ExpressionCompiler, builder: FunctionBuilder): Int {
        val cell = exprCompiler.allocateCell()
        builder.emit(Instruction.Assign(builder.cell(cell), builder.const(value)))
        return cell
    }

    /** One parsed LHS/counter reference: `NAME`, `NAME:index…`, with optional `@scope`. */
    private data class RefParse(val name: String, val scope: String?, val indices: List<ExprAst>)

    /** Parses `NAME[@SCOPE][:index…]` reference tokens. */
    private fun parseRef(tokens: List<Token>): RefParse {
        val head = tokens.firstOrNull() as? IdentToken
            ?: throw IllegalArgumentException("expected a variable reference, got $tokens")
        var i = 1
        var scope: String? = null
        if (i < tokens.size && tokens[i] is LabelToken) {
            scope = (tokens[i] as LabelToken).name
            i++
        }
        val indices = mutableListOf<ExprAst>()
        while (i < tokens.size) {
            val sym = tokens[i] as? SymbolToken ?: break
            if (sym.ch != ':') break
            i++
            val indexTokens = mutableListOf<Token>()
            var depth = 0
            while (i < tokens.size) {
                val t = tokens[i]
                if (t is SymbolToken && t.ch == '(') depth++
                if (t is SymbolToken && t.ch == ')') depth--
                if (depth == 0 && t is SymbolToken && t.ch == ':') break
                indexTokens.add(t)
                i++
            }
            indices.add(parseExpr(indexTokens))
        }
        if (i != tokens.size) throw IllegalArgumentException("trailing tokens in variable reference: $tokens")
        return RefParse(head.name, scope, indices)
    }

    /** Builds the [erajvm.vm.Operand.VarRef] pool operand a parsed reference resolves to. */
    private fun varRefFor(
        ref: RefParse,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ): Int {
        val resolved =
            resolver.resolve(ref.name, ResolveContext(store, enclosingFunction = enclosingFunction), ref.scope)
        val indexCells = ref.indices.map { exprCell(it, builder, resolver, dispatcher, exprCompiler) }
        // A user #DIM array's first index is its creation-order id.
        val fullIndices = padToArity(
            resolved.code,
            resolved.indices.map { constCell(it, exprCompiler, builder) } + indexCells,
            exprCompiler,
            builder,
        )
        // charaCell/scopeCell are read as cells at run time, so constants go
        // through cells, not raw Const operands.
        return builder.varRef(
            resolved.code,
            resolved.charaIndex?.let { constCell(it, exprCompiler, builder) },
            resolved.scope?.let { constCell(it, exprCompiler, builder) },
            *fullIndices.toIntArray(),
        )
    }

    /** Pads [indexCells] with implicit index-0 cells up to [code]'s arity. */
    private fun padToArity(
        code: VariableCode,
        indexCells: List<Int>,
        exprCompiler: ExpressionCompiler,
        builder: FunctionBuilder,
    ): List<Int> {
        val needed = when {
            code == VariableCode.VAR || code == VariableCode.VARS -> return indexCells
            code.isArray3D -> 3
            code.isArray2D -> 2
            code.isArray1D -> 1
            else -> 0
        }
        if (indexCells.size >= needed) return indexCells
        val filled = indexCells.toMutableList()
        while (filled.size < needed) filled.add(constCell(0L, exprCompiler, builder))
        return filled
    }

    /** The `RESULT:0`/`RESULTS:0` reference every CALL/GETTIME/input writes to. */
    private fun resultRef(
        code: VariableCode,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        exprCompiler: ExpressionCompiler,
    ): Int {
        val resolved = resolver.resolve(code.name, ResolveContext(store, enclosingFunction = enclosingFunction))
        val zero = constCell(0L, exprCompiler, builder)
        return builder.varRef(resolved.code, null, resolved.scope?.let { builder.const(it) }, zero)
    }

    private fun newLabel(kind: String): String = ".$kind${++labelCounter}"

    // ------------------------------------------------------------- assignment

    private data class AssignScan(
        val lhsTokens: List<Token>,
        val rhsTokens: List<Token>,
        val compoundOp: Operator?,
    )

    /**
     * Finds the top-level `=` of an assignment line (plus `+=`-style compounds,
     * which lex as the arithmetic operator followed by `=`), or the postfix
     * `++`/`--`. Null when the line is not an assignment.
     */
    private fun topLevelAssign(tokens: List<Token>): AssignScan? {
        var depth = 0
        var assignIdx = -1
        for ((i, tok) in tokens.withIndex()) {
            if (tok is SymbolToken) {
                if (tok.ch == '(') depth++
                if (tok.ch == ')') depth--
                continue
            }
            if (depth == 0 && tok is OperatorToken && tok.op == Operator.ASSIGN) {
                assignIdx = i
                break
            }
        }
        if (assignIdx > 0) {
            val compound = (tokens[assignIdx - 1] as? OperatorToken)?.op
                ?.takeIf { it in COMPOUND_OPERATORS }
            return if (compound != null) {
                AssignScan(tokens.subList(0, assignIdx - 1), tokens.subList(assignIdx + 1, tokens.size), compound)
            } else {
                AssignScan(tokens.subList(0, assignIdx), tokens.subList(assignIdx + 1, tokens.size), null)
            }
        }
        // `A ++` / `A --` (postfix increment).
        val last = tokens.lastOrNull()
        if (last is OperatorToken && (last.op == Operator.INCR || last.op == Operator.DECR) && tokens.size >= 2) {
            return AssignScan(tokens.subList(0, tokens.size - 1), emptyList(), last.op)
        }
        return null
    }

    private fun compileAssignment(
        scan: AssignScan,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        val ref = parseRef(scan.lhsTokens)
        val varRef = varRefFor(ref, builder, resolver, dispatcher, exprCompiler)
        when {
            scan.compoundOp == Operator.INCR || scan.compoundOp == Operator.DECR -> {
                val current = loadCell(varRef, exprCompiler, builder)
                val one = constCell(1L, exprCompiler, builder)
                val updated = exprCompiler.allocateCell()
                if (scan.compoundOp == Operator.INCR) {
                    builder.emit(Instruction.Add(builder.cell(updated), builder.cell(current), builder.cell(one)))
                } else {
                    builder.emit(Instruction.Sub(builder.cell(updated), builder.cell(current), builder.cell(one)))
                }
                builder.emit(Instruction.StoreVar(varRef, builder.cell(updated)))
            }
            scan.compoundOp != null -> {
                val current = loadCell(varRef, exprCompiler, builder)
                val rhs = exprCellOfTokens(scan.rhsTokens, builder, resolver, dispatcher, exprCompiler)
                val updated = exprCompiler.allocateCell()
                builder.emit(
                    binaryInstr(scan.compoundOp, builder.cell(updated), builder.cell(current), builder.cell(rhs)),
                )
                builder.emit(Instruction.StoreVar(varRef, builder.cell(updated)))
            }
            else -> {
                val rhs = exprCellOfTokens(scan.rhsTokens, builder, resolver, dispatcher, exprCompiler)
                builder.emit(Instruction.StoreVar(varRef, builder.cell(rhs)))
            }
        }
    }

    /** Emits `LoadVar` of [varRef] into a fresh cell, returning the cell index. */
    private fun loadCell(varRef: Int, exprCompiler: ExpressionCompiler, builder: FunctionBuilder): Int {
        val cell = exprCompiler.allocateCell()
        builder.emit(Instruction.LoadVar(builder.cell(cell), varRef))
        return cell
    }

    private fun binaryInstr(op: Operator, target: Int, left: Int, right: Int): Instruction = when (op) {
        Operator.PLUS -> Instruction.Add(target, left, right)
        Operator.MINUS -> Instruction.Sub(target, left, right)
        Operator.MULT -> Instruction.Mul(target, left, right)
        Operator.DIV -> Instruction.Div(target, left, right)
        Operator.MOD -> Instruction.Mod(target, left, right)
        Operator.BAND -> Instruction.Band(target, left, right)
        Operator.BOR -> Instruction.Bor(target, left, right)
        Operator.BXOR -> Instruction.Bxor(target, left, right)
        Operator.LSH -> Instruction.Lsh(target, left, right)
        Operator.RSH -> Instruction.Rsh(target, left, right)
        else -> throw CompileException("unsupported compound assignment operator $op")
    }

    /** `SET A, 5` — the keyword form of an assignment (task 5.2). */
    private fun compileSet(
        line: LogicalLine,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        val groups = splitTopLevelComma(line.tokens.drop(1))
        if (groups.size != 2 || groups[0].isEmpty() || groups[1].isEmpty()) {
            throw IllegalArgumentException("SET expects `SET <var>, <expr>`")
        }
        val ref = parseRef(groups[0])
        val varRef = varRefFor(ref, builder, resolver, dispatcher, exprCompiler)
        val rhs = exprCellOfTokens(groups[1], builder, resolver, dispatcher, exprCompiler)
        builder.emit(Instruction.StoreVar(varRef, builder.cell(rhs)))
    }

    // ------------------------------------------------------------ control flow

    private fun compileIf(
        line: LogicalLine,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        val cond = exprCellOfTokens(line.tokens.drop(1), builder, resolver, dispatcher, exprCompiler)
        val elseLabel = newLabel("if_else")
        val endLabel = newLabel("if_end")
        // If jumps on falsy (Vm.executeWithCells), so the else branch is the target.
        builder.emit(Instruction.If(builder.cell(cond), builder.labelRef(elseLabel)))
        blockStack.addLast(IfFrame(endLabel, elseLabel))
    }

    private fun ifFrame(): IfFrame =
        blockStack.lastOrNull() as? IfFrame
            ?: throw CompileException("ELSEIF/ELSE without a matching IF")

    private fun compileElseIf(
        line: LogicalLine,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        val frame = ifFrame()
        val pending = frame.pendingElseLabel
            ?: throw CompileException("ELSEIF after ELSE")
        builder.emit(Instruction.Jump(builder.labelRef(frame.endLabel)))
        builder.markLabel(pending)
        val cond = exprCellOfTokens(line.tokens.drop(1), builder, resolver, dispatcher, exprCompiler)
        val nextElse = newLabel("if_else")
        builder.emit(Instruction.If(builder.cell(cond), builder.labelRef(nextElse)))
        frame.pendingElseLabel = nextElse
    }

    private fun compileElse(builder: FunctionBuilder) {
        val frame = ifFrame()
        val pending = frame.pendingElseLabel
            ?: throw CompileException("ELSE after ELSE")
        builder.emit(Instruction.Jump(builder.labelRef(frame.endLabel)))
        builder.markLabel(pending)
        frame.pendingElseLabel = null
    }

    private fun compileEndIf(builder: FunctionBuilder) {
        val frame = blockStack.removeLastOrNull() as? IfFrame
            ?: throw CompileException("ENDIF without a matching IF")
        frame.pendingElseLabel?.let { builder.markLabel(it) }
        builder.markLabel(frame.endLabel)
    }

    private fun loopFrame(): LoopFrame =
        blockStack.removeLastOrNull() as? LoopFrame
            ?: throw CompileException("NEXT/REND without a matching FOR/REPEAT")

    private fun compileFor(
        line: LogicalLine,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        val groups = splitTopLevelComma(line.tokens.drop(1))
        if (groups.size !in 3..4 || groups.any { it.isEmpty() }) {
            throw IllegalArgumentException("FOR expects `FOR <var>, <start>, <end>[, <step>]`")
        }
        val ref = parseRef(groups[0])
        val counterCell = exprCompiler.allocateCell()
        val start = exprCellOfTokens(groups[1], builder, resolver, dispatcher, exprCompiler)
        // The end/step cells double as Next's cache cells: For evaluates them
        // once into the same cells Next reads back.
        val end = exprCellOfTokens(groups[2], builder, resolver, dispatcher, exprCompiler)
        val step = if (groups.size == 4) {
            exprCellOfTokens(groups[3], builder, resolver, dispatcher, exprCompiler)
        } else {
            exprCell(IntLiteral(1L, line.tokens.first().pos), builder, resolver, dispatcher, exprCompiler)
        }
        val exitLabel = newLabel("for_exit")
        val bodyLabel = newLabel("for_body")
        builder.emit(
            Instruction.For(
                builder.cell(counterCell), builder.cell(start), builder.cell(end), builder.cell(step),
                builder.labelRef(exitLabel), builder.cell(end), builder.cell(step),
            ),
        )
        // Next's bodyLabel points at the first body record — this store, which
        // also refreshes the loop variable on every iteration.
        builder.markLabel(bodyLabel)
        val varRef = varRefFor(ref, builder, resolver, dispatcher, exprCompiler)
        builder.emit(Instruction.StoreVar(varRef, builder.cell(counterCell)))
        blockStack.addLast(LoopFrame(counterCell, end, step, bodyLabel, exitLabel, ref.name))
    }

    private fun compileNext(line: LogicalLine, builder: FunctionBuilder) {
        val frame = loopFrame()
        val name = (line.tokens.getOrNull(1) as? IdentToken)?.name
        if (name != null && !name.equals(frame.counterName, ignoreCase = true)) {
            throw CompileException("NEXT $name closes FOR ${frame.counterName}")
        }
        builder.emit(
            Instruction.Next(
                builder.cell(frame.counterCell), builder.cell(frame.endCell), builder.cell(frame.stepCell),
                builder.labelRef(frame.bodyLabel),
            ),
        )
        // When Next's range test fails it falls through — this is the loop exit.
        builder.markLabel(frame.exitLabel)
    }

    /** `REPEAT n` — a FOR over `COUNT` with start 0 and step 1 (task 5.6). */
    private fun compileRepeat(
        line: LogicalLine,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        val end = exprCellOfTokens(line.tokens.drop(1), builder, resolver, dispatcher, exprCompiler)
        val counterCell = exprCompiler.allocateCell()
        val pos = line.tokens.first().pos
        val zero = exprCell(IntLiteral(0L, pos), builder, resolver, dispatcher, exprCompiler)
        val one = exprCell(IntLiteral(1L, pos), builder, resolver, dispatcher, exprCompiler)
        val exitLabel = newLabel("for_exit")
        val bodyLabel = newLabel("for_body")
        builder.emit(
            Instruction.For(
                builder.cell(counterCell), builder.cell(zero), builder.cell(end), builder.cell(one),
                builder.labelRef(exitLabel), builder.cell(end), builder.cell(one),
            ),
        )
        builder.markLabel(bodyLabel)
        val countRef = varRefFor(RefParse("COUNT", null, emptyList()), builder, resolver, dispatcher, exprCompiler)
        builder.emit(Instruction.StoreVar(countRef, builder.cell(counterCell)))
        blockStack.addLast(LoopFrame(counterCell, end, one, bodyLabel, exitLabel, "COUNT"))
    }

    private fun compileWhile(
        line: LogicalLine,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        val condLabel = newLabel("while_cond")
        val exitLabel = newLabel("while_exit")
        builder.markLabel(condLabel)
        val cond = exprCellOfTokens(line.tokens.drop(1), builder, resolver, dispatcher, exprCompiler)
        builder.emit(Instruction.While(builder.cell(cond), builder.labelRef(exitLabel)))
        blockStack.addLast(WhileFrame(condLabel, exitLabel))
    }

    private fun compileWend(builder: FunctionBuilder) {
        val frame = blockStack.removeLastOrNull() as? WhileFrame
            ?: throw CompileException("WEND without a matching WHILE")
        builder.emit(Instruction.Jump(builder.labelRef(frame.condLabel)))
        // While jumps here when the condition fails — after the back-jump, or
        // the exit path would fall into it and loop forever.
        builder.markLabel(frame.exitLabel)
    }

    private fun compileTry(builder: FunctionBuilder) {
        val catchLabel = newLabel("try_catch")
        val endLabel = newLabel("try_end")
        builder.emit(Instruction.Try(builder.labelRef(catchLabel), builder.labelRef(endLabel)))
        blockStack.addLast(TryFrame(catchLabel, endLabel))
    }

    private fun compileCatch(builder: FunctionBuilder) {
        val frame = blockStack.lastOrNull() as? TryFrame
            ?: throw CompileException("CATCH without a matching TRY")
        // Sequential (success) flow hits the Catch record, which pops the
        // handler and jumps to the end label; the error path lands at the
        // marked offset below it with the handler already popped.
        builder.emit(Instruction.Catch())
        builder.markLabel(frame.catchLabel)
    }

    private fun compileEndCatch(builder: FunctionBuilder) {
        val frame = blockStack.removeLastOrNull() as? TryFrame
            ?: throw CompileException("ENDCATCH without a matching TRY")
        builder.markLabel(frame.endLabel)
    }

    // ------------------------------------------------------------ goto / call

    private fun compileGoto(args: List<Argument>, builder: FunctionBuilder) {
        val label = args.filterIsInstance<LabelArgument>().firstOrNull()
            ?: throw IllegalArgumentException("GOTO/JUMP expects a label")
        builder.emit(Instruction.Jump(builder.labelRef(label.name)))
    }

    private fun compileCall(
        args: List<Argument>,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        val function = args.filterIsInstance<FunctionArgument>().firstOrNull()
            ?: throw IllegalArgumentException("CALL expects a function name")
        val exprs = function.args + args.filterIsInstance<ExpressionArgument>().mapNotNull { it.term }
        val argOps = exprs.map { ast ->
            builder.cell(exprCell(ast, builder, resolver, dispatcher, exprCompiler))
        }
        val retCell = exprCompiler.allocateCell()
        builder.emit(Instruction.Call(builder.const(function.name), builder.cell(retCell), argOps.toIntArray()))
        // Emuera deposits the return value in RESULT:0.
        builder.emit(
            Instruction.StoreVar(resultRef(VariableCode.RESULT, builder, resolver, exprCompiler), builder.cell(retCell)),
        )
    }

    private fun compileReturn(
        args: List<Argument>,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        val term = args.filterIsInstance<ExpressionArgument>().firstOrNull()?.term
        builder.emit(
            Instruction.Return(
                term?.let { builder.cell(exprCell(it, builder, resolver, dispatcher, exprCompiler)) },
            ),
        )
    }

    // ----------------------------------------------------------------- output

    private fun compilePrint(
        args: List<Argument>,
        newline: Boolean,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        val ops = args.map { arg ->
            val term = (arg as? ExpressionArgument)?.term
                ?: throw IllegalArgumentException("PRINT expects expressions, got $arg")
            builder.cell(exprCell(term, builder, resolver, dispatcher, exprCompiler))
        }.toMutableList()
        if (newline) ops.add(builder.const("\n"))
        builder.emit(Instruction.Print(ops.toIntArray()))
    }

    private fun compilePrintForm(
        args: List<Argument>,
        newline: Boolean,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
        line: LogicalLine,
    ) {
        val cell = formCell(formArgument(args), builder, resolver, dispatcher, exprCompiler, line)
        val ops = mutableListOf(builder.cell(cell))
        if (newline) ops.add(builder.const("\n"))
        builder.emit(Instruction.Print(ops.toIntArray()))
    }

    private fun compilePrintButton(
        args: List<Argument>,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        val text = args.filterIsInstance<StrArgument>().firstOrNull()?.value
            ?: throw IllegalArgumentException("PRINTBUTTON expects a string then an expression")
        val value = args.filterIsInstance<ExpressionArgument>().firstOrNull()?.term
            ?: throw IllegalArgumentException("PRINTBUTTON expects a string then an expression")
        builder.emit(
            Instruction.PrintButton(
                builder.const(text),
                builder.cell(exprCell(value, builder, resolver, dispatcher, exprCompiler)),
            ),
        )
    }

    private fun compileHtmlPrint(
        args: List<Argument>,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
        line: LogicalLine,
    ) {
        val cell = formCell(formArgument(args), builder, resolver, dispatcher, exprCompiler, line)
        builder.emit(Instruction.HtmlPrint(builder.cell(cell)))
    }

    private fun formArgument(args: List<Argument>): FormString {
        val raw = args.filterIsInstance<FormArgument>().firstOrNull()?.value
            ?: throw IllegalArgumentException("expected a form string argument")
        return FormParser.parse(raw)
    }

    /**
     * Compiles a [FormString] into one cell holding its evaluated text:
     * literal runs and `%expr%`/`{expr}` interpolations folded left-to-right
     * with `Add` (string concat), `***`-style segments as NAME/CALLNAME reads,
     * and `\@cond?left#right\@` as a ternary over compiled sub-forms.
     */
    private fun formCell(
        form: FormString,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
        line: LogicalLine,
    ): Int {
        val parts = mutableListOf<Int>() // value operands (pool indices)
        if (form.leading.isNotEmpty() || form.segments.isEmpty()) parts.add(builder.const(form.leading))
        for (seg in form.segments) {
            parts.add(formSegmentOperand(seg, builder, resolver, dispatcher, exprCompiler, line))
            if (seg.suffix.isNotEmpty() || seg === form.segments.last()) parts.add(builder.const(seg.suffix))
        }
        var accCell: Int? = null
        for (op in parts) {
            val t = exprCompiler.allocateCell()
            if (accCell == null) {
                builder.emit(Instruction.Assign(builder.cell(t), op))
            } else {
                builder.emit(Instruction.Add(builder.cell(t), builder.cell(accCell), op))
            }
            accCell = t
        }
        return accCell ?: constCell("", exprCompiler, builder)
    }

    private fun formSegmentOperand(
        seg: FormSegment,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
        line: LogicalLine,
    ): Int = when (seg) {
        is PercentSegment ->
            interpolationCell(seg.expr, seg.width, builder, resolver, dispatcher, exprCompiler, line)
        is BraceSegment ->
            interpolationCell(seg.expr, seg.width, builder, resolver, dispatcher, exprCompiler, line)
        is TripleSegment -> {
            val variable = when (seg.kind) {
                TripleKind.NAME_TARGET, TripleKind.NAME_ASSI -> "NAME"
                TripleKind.CALLNAME_MASTER, TripleKind.CALLNAME_PLAYER, TripleKind.CALLNAME_TARGET -> "CALLNAME"
            }
            val chara = when (seg.kind) {
                TripleKind.NAME_TARGET, TripleKind.CALLNAME_TARGET -> "TARGET"
                TripleKind.CALLNAME_MASTER -> "MASTER"
                TripleKind.CALLNAME_PLAYER -> "PLAYER"
                TripleKind.NAME_ASSI -> "ASSI"
            }
            val pos = line.tokens.first().pos
            val ast = CharaVarRef(VarRef(chara, pos), variable, pos)
            builder.cell(exprCell(ast, builder, resolver, dispatcher, exprCompiler))
        }
        is YenAtSegment -> {
            val cond = exprCellOfTokens(
                Lexer.tokenize(seg.cond, "<form>"), builder, resolver, dispatcher, exprCompiler,
            )
            val t = exprCompiler.allocateCell()
            val rightLabel = newLabel("form_else")
            val doneLabel = newLabel("form_end")
            builder.emit(Instruction.If(builder.cell(cond), builder.labelRef(rightLabel)))
            val leftCell = formCell(seg.left, builder, resolver, dispatcher, exprCompiler, line)
            builder.emit(Instruction.Assign(builder.cell(t), builder.cell(leftCell)))
            builder.emit(Instruction.Jump(builder.labelRef(doneLabel)))
            builder.markLabel(rightLabel)
            val rightCell = seg.right?.let { formCell(it, builder, resolver, dispatcher, exprCompiler, line) }
                ?: constCell("", exprCompiler, builder)
            builder.emit(Instruction.Assign(builder.cell(t), builder.cell(rightCell)))
            builder.markLabel(doneLabel)
            builder.cell(t)
        }
    }

    private fun interpolationCell(
        exprSource: String,
        width: Int?,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
        line: LogicalLine,
    ): Int {
        if (width != null) {
            throw CompileException(
                "FORM width/align padding {$exprSource,$width} is not supported yet " +
                    "(lines ${line.originalLineRange.first}-${line.originalLineRange.last})",
            )
        }
        val ast = parseExpr(Lexer.tokenize(exprSource, "<form>"))
        return builder.cell(exprCell(ast, builder, resolver, dispatcher, exprCompiler))
    }

    // ------------------------------------------------------------ save / time

    private fun compileSaveData(
        args: List<Argument>,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        val fileName = args.filterIsInstance<StrArgument>().firstOrNull()?.value
            ?: throw IllegalArgumentException("SAVEDATA expects a file name then values")
        val values = args.filterIsInstance<ExpressionArgument>().mapNotNull { it.term }
        builder.emit(
            Instruction.SaveData(
                builder.const(fileName),
                values.map { builder.cell(exprCell(it, builder, resolver, dispatcher, exprCompiler)) }.toIntArray(),
            ),
        )
    }

    private fun compileLoadData(
        args: List<Argument>,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        val fileName = args.filterIsInstance<StrArgument>().firstOrNull()?.value
            ?: throw IllegalArgumentException("LOADDATA expects a file name then a target variable")
        val target = args.filterIsInstance<ArrayArgument>().firstOrNull()
            ?: throw IllegalArgumentException("LOADDATA expects a file name then a target variable")
        val varRef = varRefFor(
            RefParse(target.name, null, target.indices), builder, resolver, dispatcher, exprCompiler,
        )
        val tmp = exprCompiler.allocateCell()
        builder.emit(Instruction.LoadData(builder.const(fileName), builder.cell(tmp)))
        builder.emit(Instruction.StoreVar(varRef, builder.cell(tmp)))
    }

    private fun compileGetTime(
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        val tmp = exprCompiler.allocateCell()
        builder.emit(Instruction.GetTime(builder.cell(tmp)))
        builder.emit(
            Instruction.StoreVar(resultRef(VariableCode.RESULT, builder, resolver, exprCompiler), builder.cell(tmp)),
        )
    }

    // ------------------------------------------------------------------ input

    /**
     * INPUT/INPUTS (task 5.17): Emuera's arguments are
     * `(defaultValue, canClick, allowSkip)` and the result lands in
     * `RESULT:0`/`RESULTS:0`; the default value is not representable in the
     * VM's input seam yet, so it is accepted and dropped.
     */
    private fun compileInput(
        target: VariableCode,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        exprCompiler: ExpressionCompiler,
    ) {
        compileTargetedInput(target, builder, resolver, exprCompiler) { t ->
            builder.emit(Instruction.Input(t, builder.const("")))
        }
    }

    private inline fun compileTargetedInput(
        target: VariableCode,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        exprCompiler: ExpressionCompiler,
        emit: (Int) -> Unit,
    ) {
        val tmp = exprCompiler.allocateCell()
        emit(builder.cell(tmp))
        val resolved = resolver.resolve(target.name, ResolveContext(store, enclosingFunction = enclosingFunction))
        val zero = constCell(0L, exprCompiler, builder)
        builder.emit(
            Instruction.StoreVar(
                builder.varRef(resolved.code, null, resolved.scope?.let { builder.const(it) }, zero),
                builder.cell(tmp),
            ),
        )
    }

    /** `TINPUT timeout[, defaultValue, …]` → RESULT:0 (task 5.18). */
    private fun compileTInput(
        args: List<Argument>,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        val timeout = args.filterIsInstance<ExpressionArgument>().firstOrNull()?.term
            ?: throw IllegalArgumentException("TINPUT expects a timeout expression")
        val timeoutCell = exprCell(timeout, builder, resolver, dispatcher, exprCompiler)
        val tmp = exprCompiler.allocateCell()
        builder.emit(Instruction.TInput(builder.cell(tmp), builder.const(""), builder.cell(timeoutCell)))
        builder.emit(
            Instruction.StoreVar(resultRef(VariableCode.RESULT, builder, resolver, exprCompiler), builder.cell(tmp)),
        )
    }

    /** `NUMINPUT [min][, max]` → RESULT:0 (task 5.21); bounds default to unbounded. */
    private fun compileNumInput(
        args: List<Argument>,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        val bounds = args.filterIsInstance<ExpressionArgument>().mapNotNull { it.term }
        val minOp = bounds.getOrNull(0)
            ?.let { builder.cell(exprCell(it, builder, resolver, dispatcher, exprCompiler)) }
            ?: builder.const(Long.MIN_VALUE)
        val maxOp = bounds.getOrNull(1)
            ?.let { builder.cell(exprCell(it, builder, resolver, dispatcher, exprCompiler)) }
            ?: builder.const(Long.MAX_VALUE)
        val tmp = exprCompiler.allocateCell()
        builder.emit(Instruction.NumInput(builder.cell(tmp), minOp, maxOp))
        builder.emit(
            Instruction.StoreVar(resultRef(VariableCode.RESULT, builder, resolver, exprCompiler), builder.cell(tmp)),
        )
    }

    // ------------------------------------------------------------------ chara

    private fun compileAddChara(
        args: List<Argument>,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        for (arg in args) {
            val term = (arg as? ExpressionArgument)?.term
                ?: throw IllegalArgumentException("ADDCHARA expects character template numbers")
            val no = exprCell(term, builder, resolver, dispatcher, exprCompiler)
            val target = exprCompiler.allocateCell()
            builder.emit(Instruction.CharaAdd(intArrayOf(builder.cell(target), builder.cell(no))))
        }
    }

    private fun compileDelChara(
        args: List<Argument>,
        builder: FunctionBuilder,
        resolver: VariableResolver,
        dispatcher: BuiltinFunctionDispatcher,
        exprCompiler: ExpressionCompiler,
    ) {
        for (arg in args) {
            val term = (arg as? ExpressionArgument)?.term
                ?: throw IllegalArgumentException("DELCHARA expects character numbers")
            val no = exprCell(term, builder, resolver, dispatcher, exprCompiler)
            builder.emit(Instruction.CharaDel(intArrayOf(builder.cell(no))))
        }
    }

    // ------------------------------------------------------------ block frames

    private sealed interface BlockFrame {
        val kindName: String
    }

    private class IfFrame(val endLabel: String, var pendingElseLabel: String?) : BlockFrame {
        override val kindName get() = "IF"
    }

    private class LoopFrame(
        val counterCell: Int,
        val endCell: Int,
        val stepCell: Int,
        val bodyLabel: String,
        val exitLabel: String,
        val counterName: String,
    ) : BlockFrame {
        override val kindName get() = "FOR/REPEAT"
    }

    private class WhileFrame(val condLabel: String, val exitLabel: String) : BlockFrame {
        override val kindName get() = "WHILE"
    }

    private class TryFrame(val catchLabel: String, val endLabel: String) : BlockFrame {
        override val kindName get() = "TRY"
    }

    private companion object {
        /** Operators that combine with `=` into a compound assignment. */
        val COMPOUND_OPERATORS = setOf(
            Operator.PLUS, Operator.MINUS, Operator.MULT, Operator.DIV, Operator.MOD,
            Operator.BAND, Operator.BOR, Operator.BXOR, Operator.LSH, Operator.RSH,
        )
    }
}
