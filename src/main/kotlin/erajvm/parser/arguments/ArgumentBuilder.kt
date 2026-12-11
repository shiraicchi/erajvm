package erajvm.parser.arguments

import erajvm.parser.EofToken
import erajvm.parser.FormToken
import erajvm.parser.IdentToken
import erajvm.parser.IntToken
import erajvm.parser.LabelToken
import erajvm.parser.SourcePosition
import erajvm.parser.StrToken
import erajvm.parser.SymbolToken
import erajvm.parser.Token
import erajvm.parser.expression.ExprAst
import erajvm.parser.expression.ExpressionParser
import erajvm.parser.expression.IntLiteral

abstract class ArgumentBuilder {
    abstract fun build(tokens: List<Token>): Argument

    protected fun parseExpr(tokens: List<Token>): ExprAst {
        return ExpressionParser.parse(tokens + listOf(EofToken))
    }
}

class VoidBuilder : ArgumentBuilder() {
    override fun build(tokens: List<Token>): Argument = VoidArgument()
}

class IntBuilder(private val nullable: Boolean = false) : ArgumentBuilder() {
    override fun build(tokens: List<Token>): Argument {
        if (tokens.isEmpty()) {
            if (nullable) return IntArgument(0)
            throw IllegalArgumentException("missing int argument")
        }
        val ast = parseExpr(tokens)
        if (ast !is IntLiteral) throw IllegalArgumentException("expected integer literal, got $ast")
        return IntArgument(ast.value)
    }
}

class StrBuilder(private val nullable: Boolean = false) : ArgumentBuilder() {
    override fun build(tokens: List<Token>): Argument {
        if (tokens.isEmpty()) {
            if (nullable) return StrArgument("")
            throw IllegalArgumentException("missing string argument")
        }
        if (tokens.size != 1 || tokens[0] !is StrToken) {
            throw IllegalArgumentException("expected string literal, got $tokens")
        }
        return StrArgument((tokens[0] as StrToken).value)
    }
}

class VarBuilder : ArgumentBuilder() {
    override fun build(tokens: List<Token>): Argument {
        if (tokens.size != 1 || tokens[0] !is IdentToken) {
            throw IllegalArgumentException("expected variable name, got $tokens")
        }
        return VariableArgument((tokens[0] as IdentToken).name)
    }
}

class ArrayBuilder : ArgumentBuilder() {
    override fun build(tokens: List<Token>): Argument {
        if (tokens.isEmpty() || tokens[0] !is IdentToken) {
            throw IllegalArgumentException("expected array name, got $tokens")
        }
        val name = (tokens[0] as IdentToken).name
        val indices = mutableListOf<ExprAst>()
        var i = 1
        while (i < tokens.size) {
            val sym = tokens[i]
            if (sym !is SymbolToken || sym.ch != ':') {
                throw IllegalArgumentException("expected ':' in array reference, got $sym")
            }
            i++
            if (i >= tokens.size) throw IllegalArgumentException("missing array index")
            val indexTokens = mutableListOf<Token>()
            while (i < tokens.size) {
                val t = tokens[i]
                if (t is SymbolToken && t.ch == ':') break
                indexTokens.add(t)
                i++
            }
            indices.add(parseExpr(indexTokens))
        }
        return ArrayArgument(name, indices)
    }
}

class LabelBuilder : ArgumentBuilder() {
    override fun build(tokens: List<Token>): Argument {
        // Goto labels are referenced bare (`GOTO LOOPTOP`); `@NAME` labels lex as
        // a LabelToken. Both name a label.
        if (tokens.size == 1 && tokens[0] is LabelToken) {
            return LabelArgument((tokens[0] as LabelToken).name)
        }
        if (tokens.size == 1 && tokens[0] is IdentToken) {
            return LabelArgument((tokens[0] as IdentToken).name)
        }
        throw IllegalArgumentException("expected label reference, got $tokens")
    }
}

class FormBuilder(private val nullable: Boolean = false) : ArgumentBuilder() {
    override fun build(tokens: List<Token>): Argument {
        if (tokens.isEmpty()) {
            if (nullable) return FormArgument("")
            throw IllegalArgumentException("missing form string argument")
        }
        if (tokens.size != 1 || tokens[0] !is FormToken) {
            throw IllegalArgumentException("expected form string, got $tokens")
        }
        return FormArgument((tokens[0] as FormToken).value)
    }
}

class ExprBuilder(private val nullable: Boolean = false) : ArgumentBuilder() {
    override fun build(tokens: List<Token>): Argument {
        if (tokens.isEmpty()) {
            if (nullable) return ExpressionArgument(null)
            throw IllegalArgumentException("missing expression argument")
        }
        return ExpressionArgument(parseExpr(tokens))
    }
}

class FunctionBuilder : ArgumentBuilder() {
    override fun build(tokens: List<Token>): Argument {
        if (tokens.isEmpty() || tokens[0] !is IdentToken) {
            throw IllegalArgumentException("expected function name, got $tokens")
        }
        val name = (tokens[0] as IdentToken).name
        // `CALL FOO` — no arguments.
        if (tokens.size == 1) return FunctionArgument(name, emptyList())
        val second = tokens[1]
        if (second is SymbolToken && second.ch == '(') return parenForm(name, tokens)
        // Emuera's comma form: `CALL FOO, 1, 2` — every group is one argument.
        val rest = if (second is SymbolToken && second.ch == ',') tokens.drop(2) else tokens.drop(1)
        val args = splitTopLevelComma(rest).filter { it.isNotEmpty() }.map { parseExpr(it) }
        return FunctionArgument(name, args)
    }

    /** `NAME ( arg, ... )`. */
    private fun parenForm(name: String, tokens: List<Token>): Argument {
        val args = mutableListOf<ExprAst>()
        var i = 2
        while (i < tokens.size) {
            val tok = tokens[i]
            if (tok is SymbolToken && tok.ch == ')') break
            val argTokens = mutableListOf<Token>()
            var cur = tok
            while (i < tokens.size && !(cur is SymbolToken && (cur.ch == ',' || cur.ch == ')'))) {
                argTokens.add(cur)
                i++
                if (i < tokens.size) cur = tokens[i] else break
            }
            args.add(parseExpr(argTokens))
            if (i < tokens.size) {
                val sep = tokens[i]
                if (sep is SymbolToken && sep.ch == ')') { i++; break }
                if (sep is SymbolToken && sep.ch == ',') i++
            }
        }
        return FunctionArgument(name, args)
    }
}

class CharaBuilder : ArgumentBuilder() {
    override fun build(tokens: List<Token>): Argument {
        if (tokens.size != 3) {
            throw IllegalArgumentException("expected chara:variable, got $tokens")
        }
        if (tokens[0] !is IdentToken) {
            throw IllegalArgumentException("expected chara:variable, got $tokens")
        }
        val second = tokens[1]
        if (second !is SymbolToken || second.ch != ':') {
            throw IllegalArgumentException("expected chara:variable, got $tokens")
        }
        if (tokens[2] !is IdentToken) {
            throw IllegalArgumentException("expected chara:variable, got $tokens")
        }
        return CharaArgument((tokens[0] as IdentToken).name, (tokens[2] as IdentToken).name)
    }
}

fun builderFor(type: ArgType): ArgumentBuilder = when (type) {
    ArgType.VOID -> VoidBuilder()
    ArgType.INT -> IntBuilder(false)
    ArgType.INT_NULLABLE -> IntBuilder(true)
    ArgType.STR -> StrBuilder(false)
    ArgType.STR_NULLABLE -> StrBuilder(true)
    ArgType.VAR, ArgType.VAR_INT, ArgType.VAR_STR -> VarBuilder()
    ArgType.ARRAY -> ArrayBuilder()
    ArgType.LABEL -> LabelBuilder()
    ArgType.FORM -> FormBuilder(false)
    ArgType.FORM_NULLABLE -> FormBuilder(true)
    ArgType.EXPR -> ExprBuilder(false)
    ArgType.EXPR_NULLABLE -> ExprBuilder(true)
    ArgType.FUNCTION -> FunctionBuilder()
    ArgType.CHARA -> CharaBuilder()
    ArgType.EXPR_ANY -> ExprBuilder(false)
    ArgType.EVENT, ArgType.INT_ANY, ArgType.FORM_STR_ANY ->
        throw IllegalArgumentException("no simple builder for $type")
}
