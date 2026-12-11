package erajvm.parser.arguments

/**
 * Maps a command name to its expected [ArgType] sequence, built from Emuera's
 * `FunctionIdentifier.cs` argument types.
 *
 * Block-structure keywords (`IF`, `FOR`, `NEXT`, …) are listed for the loader's
 * benefit, but the statement compiler parses their lines itself — they never go
 * through [ArgumentParser].
 */
object CommandTable {
    private val map: Map<String, List<ArgType>> = mapOf(
        // PRINT family — any number of comma-separated expressions.
        "PRINT" to listOf(ArgType.EXPR_ANY),
        "PRINTL" to listOf(ArgType.EXPR_ANY),
        "PRINTW" to listOf(ArgType.EXPR_ANY),
        "PRINTV" to listOf(ArgType.EXPR_ANY),
        "PRINTS" to listOf(ArgType.EXPR_ANY),
        "PRINTFORM" to listOf(ArgType.FORM),
        "PRINTFORML" to listOf(ArgType.FORM),
        "PRINTBUTTON" to listOf(ArgType.STR, ArgType.EXPR),
        "HTML_PRINT" to listOf(ArgType.FORM),
        // Input — the target is Emuera's implicit RESULT:0; the args are
        // (defaultValue, canClick, allowSkip), of which only the default is
        // meaningful to the compiler today.
        "INPUT" to listOf(ArgType.EXPR_ANY),
        "INPUTS" to listOf(ArgType.EXPR_ANY),
        "TINPUT" to listOf(ArgType.EXPR, ArgType.EXPR_ANY),
        "ONEINPUT" to listOf(ArgType.VOID),
        "MENUINPUT" to listOf(ArgType.VOID),
        "NUMINPUT" to listOf(ArgType.EXPR_NULLABLE, ArgType.EXPR_NULLABLE),
        // Flow.
        "GOTO" to listOf(ArgType.LABEL),
        "JUMP" to listOf(ArgType.LABEL),
        "CALL" to listOf(ArgType.FUNCTION, ArgType.EXPR_ANY),
        "RETURN" to listOf(ArgType.EXPR_NULLABLE),
        "QUIT" to listOf(ArgType.VOID),
        // Storage / time.
        "SAVEDATA" to listOf(ArgType.STR, ArgType.EXPR_ANY),
        "LOADDATA" to listOf(ArgType.STR, ArgType.ARRAY),
        "GETTIME" to listOf(ArgType.VOID),
        // Characters (Emuera's command names; the opcodes are CHARA_ADD/CHARA_DEL).
        "ADDCHARA" to listOf(ArgType.EXPR_ANY),
        "DELCHARA" to listOf(ArgType.EXPR_ANY),
        // Block structure — parsed by the statement compiler, not here.
        "IF" to listOf(ArgType.EXPR),
        "FOR" to listOf(ArgType.VAR_INT, ArgType.INT, ArgType.INT, ArgType.INT_NULLABLE),
        "NEXT" to listOf(ArgType.VAR_INT),
        // Assignment keyword form (`SET A, 5`).
        "SET" to listOf(ArgType.VAR, ArgType.EXPR),
        // Known but without a statement-compiler opcode yet.
        "WAIT" to listOf(ArgType.INT_NULLABLE),
        "CLEARLINE" to listOf(ArgType.INT_NULLABLE),
        "BAR" to listOf(ArgType.EXPR, ArgType.EXPR, ArgType.EXPR),
        "COLOR" to listOf(ArgType.INT, ArgType.INT, ArgType.INT),
        "SWAPCHARA" to listOf(ArgType.CHARA, ArgType.CHARA),
        "VARSIZE" to listOf(ArgType.ARRAY),
    )

    fun get(command: String): List<ArgType>? = map[command.uppercase()]
    fun contains(command: String): Boolean = map.containsKey(command.uppercase())
}
