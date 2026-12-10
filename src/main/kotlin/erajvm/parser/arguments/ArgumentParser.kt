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
        // Varargs: INT_ANY / FORM_STR_ANY consume all remaining groups.
        if (spec.isNotEmpty() && spec.last().isVarArgs()) {
            val elem = varArgElementType(spec.last())
            val builder = builderFor(elem)
            while (gi < groups.size) {
                args.add(builder.build(groups[gi]))
                gi++
            }
        }
        return args
    }

    private fun varArgElementType(last: ArgType): ArgType = when (last) {
        ArgType.INT_ANY -> ArgType.INT
        ArgType.FORM_STR_ANY -> ArgType.STR
        else -> throw IllegalArgumentException("$last is not a varargs type")
    }

    /** Splits [tokens] into groups at top-level commas (commas inside parens are not split). */
    private fun splitByTopLevelComma(tokens: List<Token>): List<List<Token>> {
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
}
