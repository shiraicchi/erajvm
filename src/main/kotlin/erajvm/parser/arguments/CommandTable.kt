package erajvm.parser.arguments

/** Maps a command name to its expected [ArgType] sequence, built from `BuiltInFunctionCode.cs`. */
object CommandTable {
    private val map: Map<String, List<ArgType>> = mapOf(
        "PRINT" to listOf(ArgType.EXPR),
        "PRINTL" to listOf(ArgType.VOID),
        "PRINTW" to listOf(ArgType.EXPR),
        "PRINTV" to listOf(ArgType.VAR_INT),
        "PRINTS" to listOf(ArgType.VAR_STR),
        "INPUT" to listOf(ArgType.VAR_INT),
        "INPUTS" to listOf(ArgType.VAR_STR),
        "WAIT" to listOf(ArgType.INT_NULLABLE),
        "CLEARLINE" to listOf(ArgType.INT_NULLABLE),
        "GOTO" to listOf(ArgType.LABEL),
        "CALL" to listOf(ArgType.FUNCTION),
        "RETURN" to listOf(ArgType.INT_NULLABLE),
        "IF" to listOf(ArgType.EXPR),
        "FOR" to listOf(ArgType.VAR_INT, ArgType.INT, ArgType.INT, ArgType.INT_NULLABLE),
        "NEXT" to listOf(ArgType.VAR_INT),
        "SET" to listOf(ArgType.VAR, ArgType.EXPR),
        "BAR" to listOf(ArgType.EXPR, ArgType.EXPR, ArgType.EXPR),
        "COLOR" to listOf(ArgType.INT, ArgType.INT, ArgType.INT),
        "SWAPCHARA" to listOf(ArgType.CHARA, ArgType.CHARA),
        "VARSIZE" to listOf(ArgType.ARRAY),
    )

    fun get(command: String): List<ArgType>? = map[command.uppercase()]
    fun contains(command: String): Boolean = map.containsKey(command.uppercase())
}
