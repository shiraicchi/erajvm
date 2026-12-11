package erajvm.vm.compiler

import erajvm.parser.IdentToken
import erajvm.parser.Keyword
import erajvm.parser.KeywordToken
import erajvm.parser.LabelToken
import erajvm.parser.Lexer
import erajvm.parser.SymbolToken
import erajvm.parser.Token
import erajvm.parser.arguments.ArgumentParser
import erajvm.parser.arguments.LabelArgument
import erajvm.parser.logicallines.LogicalLine
import erajvm.parser.logicallines.LogicalLineParser
import erajvm.vm.ArrayVariable
import erajvm.vm.CompiledFunction
import erajvm.vm.FunctionCompiler
import erajvm.vm.FunctionSource
import erajvm.vm.ParamSpec
import erajvm.vm.VariableStore

/**
 * Compiles one ERB function body (task 6.1): phase 1 scans the logical lines
 * for `$label` definitions and GOTO/JUMP targets (task 6.2), phase 2 drives
 * [StatementCompiler] over every line (task 6.3), and [erajvm.vm.FunctionBuilder.build]
 * produces the [CompiledFunction] with its operand pool and label map (task
 * 6.5). Undefined GOTO/JUMP targets are a compile-time error (design decision
 * 8).
 *
 * Private variables come from the function's in-body `#DIM`/`#DIMS` lines and
 * its paren-header parameters: each is declared in the store under the
 * composite name `NAME@FUNCTION` (per-function instances, resolved ahead of
 * globals, mirroring Emuera's `GetPrivateVariable`).
 *
 * Arguments reach the callee through its scoped ARG/ARGS storage, which the
 * VM writes at CALL time from [FunctionSource.params] — no cells are reserved.
 */
class ErbFunctionCompiler(private val store: VariableStore = VariableStore()) : FunctionCompiler {

    override fun compile(source: FunctionSource): CompiledFunction {
        declarePrivates(source)

        val lines = LogicalLineParser()
            .parse(Lexer.tokenize(source.body.joinToString("\n"), source.name))
            // Legacy parser-loader scaffolding: `FUNC X(...)`, `FUNCTION`,
            // `ENDFUNC` declaration lines are not statements.
            .filterNot { line -> isLegacyFunctionDeclaration(line.tokens.firstOrNull()) }
        val builder = erajvm.vm.FunctionBuilder(source.name)
        for (spec in source.params) builder.param(spec)

        val referenced = scanGotoTargets(lines) // phase 1 (task 6.2)
        val resolver = VariableResolver()
        val exprCompiler = ExpressionCompiler(store, enclosingFunction = source.name)
        // phase 2 (task 6.3)
        StatementCompiler(source.name, store).compileAll(
            lines, builder, resolver, BuiltinFunctionDispatcher(), exprCompiler,
        )

        val built = builder.build()
        for (target in referenced) {
            if (target !in built.labels) {
                throw CompileException("function @${source.name}: undefined label '$target'")
            }
        }
        return built
    }

    /**
     * Declares this function's private variables in the store: one per
     * in-body `#DIM`/`#DIMS` line and one per paren-header private parameter,
     * each under the composite name `NAME@FUNCTION` so instances stay
     * function-scoped. Emuera creates a function's private tokens lazily per
     * function name (`VariableLocal.GetNewLocalVariableToken`); declaring here
     * at compile time is the equivalent for named user arrays.
     */
    private fun declarePrivates(source: FunctionSource) {
        val upperName = source.name.uppercase()
        for (line in source.dims) {
            val content = line.substringAfter("#").trim()
            val keyword = content.substringBefore(" ").substringBefore("\t").uppercase()
            val isString = keyword == "DIMS"
            var rest = content.substringAfter(" ", "").trim()
            // Strip optional keywords Emuera allows before the name.
            while (true) {
                val upper = rest.uppercase()
                val stripped = listOf("DYNAMIC ", "CONST ", "GLOBAL ", "SAVEDATA ", "CHARADATA ", "STATIC ")
                    .firstOrNull { upper.startsWith(it) }
                    ?: break
                rest = rest.substring(stripped.length).trimStart()
            }
            val name = rest.substringBefore(",").substringBefore("[").trim().uppercase()
            if (name.isEmpty()) {
                throw CompileException("function @${source.name}: ${keyword} needs a variable name")
            }
            val sizes = mutableListOf<Int>()
            val bracket = Regex("""\[(\d+)]""").findAll(rest)
            for (m in bracket) sizes.add(m.groupValues[1].toInt())
            if (sizes.isEmpty()) {
                for (part in rest.substringAfter(",", "").split(",").map { it.trim() }) {
                    if (part.isEmpty()) continue
                    val size = part.toIntOrNull() ?: break // initial values start here
                    if (size <= 0) break
                    sizes.add(size)
                }
            }
            declarePrivate(source.name, upperName, name, isString, sizes)
        }
        for (spec in source.params.filter { it.isPrivate }) {
            declarePrivate(source.name, upperName, spec.variable.uppercase(), isString = false, sizes = emptyList())
        }
    }

    private fun declarePrivate(function: String, upperFunction: String, name: String, isString: Boolean, sizes: List<Int>) {
        val composite = "$name@$upperFunction"
        if (store.arrays.values.any { it.name == composite }) return
        store.declareArray(
            ArrayVariable(
                name = composite,
                isString = isString,
                lengths = if (sizes.isEmpty()) intArrayOf(1) else sizes.toIntArray(),
                isStatic = true,
            ),
        )
    }

    private fun isLegacyFunctionDeclaration(head: Token?): Boolean = when (head) {
        is KeywordToken -> head.keyword == Keyword.FUNC || head.keyword == Keyword.ENDFUNC
        is IdentToken -> head.name.equals("FUNCTION", ignoreCase = true) ||
            head.name.equals("ENDFUNCTION", ignoreCase = true) ||
            head.name.equals("ENDFUNC", ignoreCase = true)
        else -> false
    }

    /**
     * Phase 1 (task 6.2): the goto labels this body's control flow references
     * (`GOTO`/`JUMP` label arguments) and defines (`$NAME` lines), so
     * undefined targets can fail the compile with a clear error instead of an
     * unresolved-label fault at run time.
     */
    private fun scanGotoTargets(lines: List<LogicalLine>): Set<String> {
        val referenced = mutableSetOf<String>()
        val parser = ArgumentParser()
        for (line in lines) {
            val head = line.tokens.firstOrNull() ?: continue
            when (head) {
                is SymbolToken -> if (head.ch == '$') {
                    (line.tokens.getOrNull(1) as? IdentToken)?.let { referenced.add(it.name) }
                }
                is KeywordToken -> if (head.keyword == Keyword.GOTO || head.keyword == Keyword.JUMP) {
                    runCatching { parser.parse("GOTO", line.tokens.drop(1)) }
                        .getOrNull()
                        ?.filterIsInstance<LabelArgument>()
                        ?.forEach { referenced.add(it.name) }
                }
                is IdentToken -> if (head.name.equals("GOTO", ignoreCase = true) ||
                    head.name.equals("JUMP", ignoreCase = true)
                ) {
                    runCatching { parser.parse("GOTO", line.tokens.drop(1)) }
                        .getOrNull()
                        ?.filterIsInstance<LabelArgument>()
                        ?.forEach { referenced.add(it.name) }
                }
                else -> {}
            }
        }
        return referenced
    }
}
