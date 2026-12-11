package erajvm.parser.arguments

import erajvm.parser.SymbolToken
import erajvm.parser.Token

/** Parses the argument tokens of a single command into a list of [Argument]s. */
class ArgumentParser {

    /** Parses [tokens] (the tokens following the command name) for [command]. */
    fun parse(command: String, tokens: List<Token>): List<Argument> {
        val spec = CommandTable.get(command) ?: throw IllegalArgumentException("unknown command: $command")
        val groups = splitByTopLevelComma(tokens)
        val args = mutableListOf<Argument>()
        var gi = 0
        for (i in spec.indices) {
            val type = spec[i]
            when {
                type == ArgType.VOID -> args.add(VoidArgument())
                // A varargs spec position consumes nothing in the fixed loop;
                // the trailing loop below takes every remaining group.
                type.isVarArgs() -> break
                gi >= groups.size -> {
                    if (type.isNullable()) {
                        args.add(type.defaultArgument())
                    } else {
                        throw IllegalArgumentException("missing argument $i for command '$command'")
                    }
                }
                else -> {
                    args.add(builderFor(type).build(groups[gi]))
                    gi++
                }
            }
        }
        // Varargs: INT_ANY / EXPR_ANY / FORM_STR_ANY consume all remaining groups.
        if (spec.isNotEmpty() && spec.last().isVarArgs()) {
            val elem = varArgElementType(spec.last())
            val builder = builderFor(elem)
            while (gi < groups.size) {
                val group = groups[gi]
                // `PRINTL` alone yields one empty group; a varargs spec takes no
                // argument from it.
                if (group.isNotEmpty()) args.add(builder.build(group))
                gi++
            }
        }
        return args
    }

    private fun varArgElementType(last: ArgType): ArgType = when (last) {
        ArgType.INT_ANY -> ArgType.INT
        ArgType.EXPR_ANY -> ArgType.EXPR
        ArgType.FORM_STR_ANY -> ArgType.STR
        else -> throw IllegalArgumentException("$last is not a varargs type")
    }

    /** Splits [tokens] into groups at top-level commas (commas inside parens are not split). */
    private fun splitByTopLevelComma(tokens: List<Token>): List<List<Token>> =
        splitTopLevelComma(tokens)
}

/**
 * Splits [tokens] into groups at top-level commas (commas inside parens are not
 * split). Shared by [ArgumentParser], the CALL argument builder and the
 * statement compiler's SET/FOR parsing.
 */
internal fun splitTopLevelComma(tokens: List<Token>): List<List<Token>> {
    val groups = mutableListOf<MutableList<Token>>()
    groups.add(mutableListOf())
    var depth = 0
    for (tok in tokens) {
        if (tok is SymbolToken) {
            when (tok.ch) {
                '(' -> depth++
                ')' -> depth--
                ',' -> {
                    if (depth == 0) {
                        groups.add(mutableListOf())
                        continue
                    }
                }
            }
        }
        groups.last().add(tok)
    }
    return groups.map { it.toList() }
}
