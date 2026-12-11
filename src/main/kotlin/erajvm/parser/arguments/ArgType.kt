package erajvm.parser.arguments

/** Argument type for a command, mirroring Emuera's `FunctionArgType.cs`. */
enum class ArgType {
    VOID, // no arguments
    INT, INT_NULLABLE, // integer expression
    STR, STR_NULLABLE, // string expression
    VAR, VAR_INT, VAR_STR, // variable reference
    ARRAY, // array variable reference
    LABEL, // label reference
    FORM, FORM_NULLABLE, // form string
    EXPR, EXPR_NULLABLE, // any expression
    FUNCTION, // function reference
    CHARA, // character variable
    EVENT, // event reference
    INT_ANY, // 1+ integer expressions, any count
    EXPR_ANY, // 1+ expressions of any type, any count
    FORM_STR_ANY, // 1+ form strings, any count
}

fun ArgType.isNullable(): Boolean = name.endsWith("_NULLABLE")

fun ArgType.isVarArgs(): Boolean =
    this == ArgType.INT_ANY || this == ArgType.EXPR_ANY || this == ArgType.FORM_STR_ANY

fun ArgType.defaultArgument(): Argument = when (this) {
    ArgType.INT_NULLABLE -> IntArgument(0)
    ArgType.STR_NULLABLE -> StrArgument("")
    ArgType.FORM_NULLABLE -> FormArgument("")
    ArgType.EXPR_NULLABLE -> ExpressionArgument(null)
    else -> throw IllegalArgumentException("no default for $this")
}
