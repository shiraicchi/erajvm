package erajvm.parser

/**
 * Source position of a token: file name, 1-based line, 1-based column
 * (UTF-16 code-unit offset, matching Emuera's CharStream).
 */
data class SourcePosition(val file: String, val line: Int, val column: Int)

/**
 * Emuera keywords recognized case-insensitively by the lexer, mirroring the
 * statement names in `references/.../Statements/BuiltInFunctionCode.cs`
 * (task 2.3 completes the list directly from that file).
 */
enum class Keyword {
    // Control flow
    IF, THEN, ELSE, ELSEIF, ENDIF,
    FOR, NEXT,
    WHILE, WEND,
    REPEAT, REND, CONTINUE, BREAK,
    GOTO,
    // Subroutines / events
    CALL, JUMP, RETURN,
    TRY, CATCH, ENDCATCH,
    TRYJUMP, TRYCALL, TRYGOTO,
    CALLEVENT,
    // Output
    PRINT, PRINTL, PRINTW,
    PRINTV, PRINTVL, PRINTVW,
    PRINTS, PRINTSL, PRINTSW,
    PRINTFORM, PRINTFORML, PRINTFORMW,
    PRINTFORMS, PRINTFORMSL, PRINTFORMSW,
    PRINTC,
    PRINTBUTTON, PRINTBUTTONC, PRINTBUTTONLC,
    PRINTPLAIN, PRINTPLAINFORM,
    PRINTSINGLE, PRINTSINGLEV, PRINTSINGLES, PRINTSINGLEFORM, PRINTSINGLEFORMS,
    // Save / load
    SAVEDATA, LOADDATA, DELDATA,
    SAVEGAME, LOADGAME,
    GETTIME,
    // Game flow
    QUIT, BEGIN, RESTART,
    // Variables / definition
    DIM, DEFINE,
    // Input
    INPUT, INPUTS,
    TINPUT, TINPUTS, TONEINPUT, TONEINPUTS,
    ONEINPUT, ONEINPUTS,
    WAIT, TWAIT, WAITANYKEY, FORCEWAIT, AWAIT,
    // Misc
    SWAP, SWAPCHARA, COPYCHARA, ADDCOPYCHARA,
    SORTCHARA, VARSIZE, SPLIT,
    SET, CLEARLINE, REUSELASTLINE,
    DRAWLINE, BAR, BARL, TIMES,
    ADDCHARA, ADDSPCHARA, ADDDEFCHARA, ADDVOIDCHARA, DELCHARA,
    PUTFORM, STRLEN, STRLENU,
    FUNC, ENDFUNC, CALLF, CALLSHARP,
    POWER, SAVEGLOBAL, LOADGLOBAL,
    PRINT_ABL, PRINT_TALENT, PRINT_MARK, PRINT_EXP, PRINT_PALAM, PRINT_ITEM, PRINT_SHOPITEM,
    // Screen / color
    SETCOLOR, SETCOLORBYNAME, RESETCOLOR,
    SETBGCOLOR, SETBGCOLORBYNAME, RESETBGCOLOR,
    SETBGIMAGE, CLEARBGIMAGE, REMOVEBGIMAGE,
    FONTBOLD, FONTITALIC, FONTREGULAR, FONTSTYLE,
    SETFONT, ALIGNMENT,
    CLEARTEXTBOX, CUSTOMDRAWLINE, DRAWLINEFORM,
}

sealed interface Token {
    val pos: SourcePosition
}

data class KeywordToken(val keyword: Keyword, override val pos: SourcePosition) : Token
data class IdentToken(val name: String, override val pos: SourcePosition) : Token
/** `@NAME` label identifier (the `@` is not a separate token). */
data class LabelToken(val name: String, override val pos: SourcePosition) : Token
data class IntToken(val value: Long, override val pos: SourcePosition) : Token
data class StrToken(val value: String, override val pos: SourcePosition) : Token
/** Backtick-delimited FORM string, raw content (`task 2.7`). */
data class FormToken(val value: String, override val pos: SourcePosition) : Token
data class OperatorToken(val op: Operator, override val pos: SourcePosition) : Token
data class SymbolToken(val ch: Char, override val pos: SourcePosition) : Token

object EofToken : Token {
    override val pos: SourcePosition = SourcePosition("", 0, 0)
}

/** Operators from `OperatorCode.cs`. */
enum class Operator {
    PLUS, MINUS, MULT, DIV, MOD,
    ASSIGN, EQ, NE, LT, GT, LE, GE,
    AND, OR, XOR, NOT,
    NAND, NOR,
    BAND, BOR, BXOR, BNOT,
    INCR, DECR,
    LSH, RSH,
    TERNARY_A, TERNARY_B,
}
