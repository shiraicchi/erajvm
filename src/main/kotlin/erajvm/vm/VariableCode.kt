package erajvm.vm

/**
 * Emuera's built-in variable codes (task 3.1), mirroring
 * `references/emuera-em/.../Statements/Variable/VariableCode.cs`.
 *
 * Every code is a packed `Int`: the low 16 bits are the variable's index within
 * its group, and the flag bits above them say how the variable may be used.
 * The values are Emuera's own, not EraJVM's — a save names variables by these
 * codes, so they must never drift (the `__COUNT_*` entries are group sizes, not
 * variables, and 3.3 sizes its storage from them).
 *
 * The C# groups these codes by kind (non-array integers, string arrays,
 * character data…); the order below keeps that grouping so the two files can be
 * diffed line by line. Emuera's per-variable comments are Japanese; the glosses
 * here are terse English summaries.
 */

// Flag bits — VariableCode.cs' first block. Kept under their C# names so a
// reader can match the reference file without translation.
internal const val CAN_FORBID = 0x00010000
internal const val INTEGER = 0x00020000
internal const val STRING = 0x00040000
internal const val ARRAY_1D = 0x00080000
internal const val CHARACTER_DATA = 0x00100000
internal const val UNCHANGEABLE = 0x00400000
internal const val CALC = 0x00800000
internal const val EXTENDED = 0x01000000
// These two carry a suffix because enum entries named LOCAL and GLOBAL exist
// below (Emuera's flags and its local/global variables share a name).
internal const val LOCAL_FLAG = 0x02000000
internal const val GLOBAL_FLAG = 0x04000000
internal const val ARRAY_2D = 0x08000000
internal const val SAVE_EXTENDED = 0x10000000
internal const val ARRAY_3D = 0x20000000
internal const val CONSTANT = 0x40000000
internal const val UPPERCASE = 0x7FFF0000
internal const val LOWERCASE = 0x0000FFFF

/** The variable's index within its group. */
val VariableCode.index: Int get() = code and LOWERCASE

/** True for a numeric variable (an `Int` slot in Emuera's storage). */
val VariableCode.isInteger: Boolean get() = code and INTEGER != 0

/** True for a string variable. */
val VariableCode.isString: Boolean get() = code and STRING != 0

/** True when the variable indexes a character (`TARGET`, or an explicit `NO`). */
val VariableCode.isCharacterData: Boolean get() = code and CHARACTER_DATA != 0

/** True for a 1D array variable (`FLAG:0`, `ABL:2`, …). */
val VariableCode.isArray1D: Boolean get() = code and ARRAY_1D != 0

/** True for a 2D array variable (`DA:0:1`, `CDFLAG:0:1:1`, …). */
val VariableCode.isArray2D: Boolean get() = code and ARRAY_2D != 0

/** True for a 3D array variable (`TA:0:1:2`, `VAR3D:0:1:2`, …). */
val VariableCode.isArray3D: Boolean get() = code and ARRAY_3D != 0

/** True when the variable is computed on read rather than stored (`RAND`, `__LINE__`). */
val VariableCode.isCalc: Boolean get() = code and CALC != 0

enum class VariableCode(val code: Int) {
    __NULL__(0x00000000),
    __CAN_FORBID__(0x00010000),
    __INTEGER__(0x00020000),
    __STRING__(0x00040000),
    __ARRAY_1D__(0x00080000),
    __CHARACTER_DATA__(0x00100000),
    __UNCHANGEABLE__(0x00400000),
    __CALC__(0x00800000),
    __EXTENDED__(0x01000000),
    __LOCAL__(0x02000000),
    __GLOBAL__(0x04000000),
    __ARRAY_2D__(0x08000000),
    __SAVE_EXTENDED__(0x10000000),
    __ARRAY_3D__(0x20000000),
    __CONSTANT__(0x40000000),
    // Case masks the tokenizer uses, not variable codes.
    __UPPERCASE__(0x7FFF0000),
    __LOWERCASE__(0x0000FFFF),

    // Non-array integers, then 1D integer arrays. The `NOTUSE_*` slots are
    // eramaker leftovers EraJVM must still size and skip.
    __COUNT_SAVE_INTEGER__(0x00),
    __COUNT_INTEGER__(0x00),
    DAY(0x00 or INTEGER or ARRAY_1D or CAN_FORBID),
    MONEY(0x01 or INTEGER or ARRAY_1D or CAN_FORBID),
    ITEM(0x02 or INTEGER or ARRAY_1D or CAN_FORBID),
    FLAG(0x03 or INTEGER or ARRAY_1D or CAN_FORBID),
    TFLAG(0x04 or INTEGER or ARRAY_1D or CAN_FORBID),
    UP(0x05 or INTEGER or ARRAY_1D or CAN_FORBID),
    PALAMLV(0x06 or INTEGER or ARRAY_1D),
    EXPLV(0x07 or INTEGER or ARRAY_1D),
    EJAC(0x08 or INTEGER or ARRAY_1D or CAN_FORBID),
    DOWN(0x09 or INTEGER or ARRAY_1D or CAN_FORBID),
    RESULT(0x0A or INTEGER or ARRAY_1D),
    COUNT(0x0B or INTEGER or ARRAY_1D or CAN_FORBID),
    TARGET(0x0C or INTEGER or ARRAY_1D),
    ASSI(0x0D or INTEGER or ARRAY_1D or CAN_FORBID),
    MASTER(0x0E or INTEGER or ARRAY_1D or CAN_FORBID),
    NOITEM(0x0F or INTEGER or ARRAY_1D or CAN_FORBID),
    LOSEBASE(0x10 or INTEGER or ARRAY_1D or CAN_FORBID),
    SELECTCOM(0x11 or INTEGER or ARRAY_1D),
    ASSIPLAY(0x12 or INTEGER or ARRAY_1D or CAN_FORBID),
    PREVCOM(0x13 or INTEGER or ARRAY_1D or CAN_FORBID),
    NOTUSE_14(0x14 or INTEGER or ARRAY_1D or CAN_FORBID),
    NOTUSE_15(0x15 or INTEGER or ARRAY_1D or CAN_FORBID),
    TIME(0x16 or INTEGER or ARRAY_1D or CAN_FORBID),
    ITEMSALES(0x17 or INTEGER or ARRAY_1D or CAN_FORBID),
    PLAYER(0x18 or INTEGER or ARRAY_1D or CAN_FORBID),
    NEXTCOM(0x19 or INTEGER or ARRAY_1D or CAN_FORBID),
    PBAND(0x1A or INTEGER or ARRAY_1D or CAN_FORBID),
    BOUGHT(0x1B or INTEGER or ARRAY_1D or CAN_FORBID),
    NOTUSE_1C(0x1C or INTEGER or ARRAY_1D),
    NOTUSE_1D(0x1D or INTEGER or ARRAY_1D),
    A(0x1E or INTEGER or ARRAY_1D or CAN_FORBID),
    B(0x1F or INTEGER or ARRAY_1D or CAN_FORBID),
    C(0x20 or INTEGER or ARRAY_1D or CAN_FORBID),
    D(0x21 or INTEGER or ARRAY_1D or CAN_FORBID),
    E(0x22 or INTEGER or ARRAY_1D or CAN_FORBID),
    F(0x23 or INTEGER or ARRAY_1D or CAN_FORBID),
    G(0x24 or INTEGER or ARRAY_1D or CAN_FORBID),
    H(0x25 or INTEGER or ARRAY_1D or CAN_FORBID),
    I(0x26 or INTEGER or ARRAY_1D or CAN_FORBID),
    J(0x27 or INTEGER or ARRAY_1D or CAN_FORBID),
    K(0x28 or INTEGER or ARRAY_1D or CAN_FORBID),
    L(0x29 or INTEGER or ARRAY_1D or CAN_FORBID),
    M(0x2A or INTEGER or ARRAY_1D or CAN_FORBID),
    N(0x2B or INTEGER or ARRAY_1D or CAN_FORBID),
    O(0x2C or INTEGER or ARRAY_1D or CAN_FORBID),
    P(0x2D or INTEGER or ARRAY_1D or CAN_FORBID),
    Q(0x2E or INTEGER or ARRAY_1D or CAN_FORBID),
    R(0x2F or INTEGER or ARRAY_1D or CAN_FORBID),
    S(0x30 or INTEGER or ARRAY_1D or CAN_FORBID),
    T(0x31 or INTEGER or ARRAY_1D or CAN_FORBID),
    U(0x32 or INTEGER or ARRAY_1D or CAN_FORBID),
    V(0x33 or INTEGER or ARRAY_1D or CAN_FORBID),
    W(0x34 or INTEGER or ARRAY_1D or CAN_FORBID),
    X(0x35 or INTEGER or ARRAY_1D or CAN_FORBID),
    Y(0x36 or INTEGER or ARRAY_1D or CAN_FORBID),
    Z(0x37 or INTEGER or ARRAY_1D or CAN_FORBID),
    NOTUSE_38(0x38 or INTEGER or ARRAY_1D),
    NOTUSE_39(0x39 or INTEGER or ARRAY_1D),
    NOTUSE_3A(0x3A or INTEGER or ARRAY_1D),
    NOTUSE_3B(0x3B or INTEGER or ARRAY_1D),
    __COUNT_SAVE_INTEGER_ARRAY__(0x3C),

    // Emuera's later additions: local/argument/global integers and the saved
    // extended variables.
    ITEMPRICE(0x3C or INTEGER or ARRAY_1D or UNCHANGEABLE or EXTENDED or CAN_FORBID),
    LOCAL(0x3D or INTEGER or ARRAY_1D or LOCAL_FLAG or EXTENDED or CAN_FORBID),
    ARG(0x3E or INTEGER or ARRAY_1D or LOCAL_FLAG or EXTENDED or CAN_FORBID),
    GLOBAL(0x3F or INTEGER or ARRAY_1D or GLOBAL_FLAG or EXTENDED or CAN_FORBID),
    RANDDATA(0x40 or INTEGER or ARRAY_1D or SAVE_EXTENDED or EXTENDED),
    __COUNT_INTEGER_ARRAY__(0x41),

    // String groups: SAVESTR is written by the save, STR.CSV replaces its names.
    SAVESTR(0x00 or STRING or ARRAY_1D or CAN_FORBID),
    __COUNT_SAVE_STRING_ARRAY__(0x01),
    STR(0x01 or STRING or ARRAY_1D or CAN_FORBID),
    RESULTS(0x02 or STRING or ARRAY_1D),
    LOCALS(0x03 or STRING or ARRAY_1D or LOCAL_FLAG or EXTENDED or CAN_FORBID),
    ARGS(0x04 or STRING or ARRAY_1D or LOCAL_FLAG or EXTENDED or CAN_FORBID),
    GLOBALS(0x05 or STRING or ARRAY_1D or GLOBAL_FLAG or EXTENDED or CAN_FORBID),
    TSTR(0x06 or STRING or ARRAY_1D or SAVE_EXTENDED or EXTENDED or CAN_FORBID),
    __COUNT_STRING_ARRAY__(0x07),

    // Non-array strings; SAVEDATA_TEXT is what PUTFORM appends to a save.
    SAVEDATA_TEXT(0x00 or STRING or EXTENDED),
    __COUNT_SAVE_STRING__(0x00),
    __COUNT_STRING__(0x01),

    // Character data, non-array first, then its 1D arrays. These take a
    // character number: TARGET when omitted, an explicit NO otherwise.
    ISASSI(0x00 or INTEGER or CHARACTER_DATA),
    NO(0x01 or INTEGER or CHARACTER_DATA),
    __COUNT_SAVE_CHARACTER_INTEGER__(0x02),
    __COUNT_CHARACTER_INTEGER__(0x02),
    BASE(0x00 or INTEGER or CHARACTER_DATA or ARRAY_1D or CAN_FORBID),
    MAXBASE(0x01 or INTEGER or CHARACTER_DATA or ARRAY_1D or CAN_FORBID),
    ABL(0x02 or INTEGER or CHARACTER_DATA or ARRAY_1D or CAN_FORBID),
    TALENT(0x03 or INTEGER or CHARACTER_DATA or ARRAY_1D or CAN_FORBID),
    EXP(0x04 or INTEGER or CHARACTER_DATA or ARRAY_1D or CAN_FORBID),
    MARK(0x05 or INTEGER or CHARACTER_DATA or ARRAY_1D or CAN_FORBID),
    PALAM(0x06 or INTEGER or CHARACTER_DATA or ARRAY_1D or CAN_FORBID),
    SOURCE(0x07 or INTEGER or CHARACTER_DATA or ARRAY_1D or CAN_FORBID),
    EX(0x08 or INTEGER or CHARACTER_DATA or ARRAY_1D or CAN_FORBID),
    CFLAG(0x09 or INTEGER or CHARACTER_DATA or ARRAY_1D or CAN_FORBID),
    JUEL(0x0A or INTEGER or CHARACTER_DATA or ARRAY_1D or CAN_FORBID),
    RELATION(0x0B or INTEGER or CHARACTER_DATA or ARRAY_1D or CAN_FORBID),
    EQUIP(0x0C or INTEGER or CHARACTER_DATA or ARRAY_1D or CAN_FORBID),
    TEQUIP(0x0D or INTEGER or CHARACTER_DATA or ARRAY_1D or CAN_FORBID),
    STAIN(0x0E or INTEGER or CHARACTER_DATA or ARRAY_1D),
    GOTJUEL(0x0F or INTEGER or CHARACTER_DATA or ARRAY_1D or CAN_FORBID),
    NOWEX(0x10 or INTEGER or CHARACTER_DATA or ARRAY_1D or CAN_FORBID),
    DOWNBASE(0x11 or INTEGER or CHARACTER_DATA or ARRAY_1D or SAVE_EXTENDED or EXTENDED or CAN_FORBID),
    CUP(0x12 or INTEGER or CHARACTER_DATA or ARRAY_1D or SAVE_EXTENDED or EXTENDED or CAN_FORBID),
    CDOWN(0x13 or INTEGER or CHARACTER_DATA or ARRAY_1D or SAVE_EXTENDED or EXTENDED or CAN_FORBID),
    TCVAR(0x14 or INTEGER or CHARACTER_DATA or ARRAY_1D or SAVE_EXTENDED or EXTENDED or CAN_FORBID),
    __COUNT_SAVE_CHARACTER_INTEGER_ARRAY__(0x11),
    __COUNT_CHARACTER_INTEGER_ARRAY__(0x54),

    // Character strings: NAME is called by registration number, the rest by
    // character number, then CSTR's string array.
    NAME(0x00 or STRING or CHARACTER_DATA),
    CALLNAME(0x01 or STRING or CHARACTER_DATA),
    NICKNAME(0x02 or STRING or CHARACTER_DATA or SAVE_EXTENDED or EXTENDED),
    MASTERNAME(0x03 or STRING or CHARACTER_DATA or SAVE_EXTENDED or EXTENDED),
    __COUNT_SAVE_CHARACTER_STRING__(0x02),
    __COUNT_CHARACTER_STRING__(0x04),
    CSTR(0x00 or STRING or CHARACTER_DATA or ARRAY_1D or SAVE_EXTENDED or EXTENDED or CAN_FORBID),
    __COUNT_SAVE_CHARACTER_STRING_ARRAY__(0x00),
    __COUNT_CHARACTER_STRING_ARRAY__(0x01),

    CDFLAG(0x00 or INTEGER or CHARACTER_DATA or ARRAY_2D or SAVE_EXTENDED or EXTENDED or CAN_FORBID),
    __COUNT_CHARACTER_INTEGER_ARRAY_2D__(0x01),
    __COUNT_CHARACTER_STRING_ARRAY_2D__(0x00),

    // Non-character 2D and 3D arrays.
    DITEMTYPE(0x00 or INTEGER or ARRAY_2D or SAVE_EXTENDED or EXTENDED or CAN_FORBID),
    DA(0x01 or INTEGER or ARRAY_2D or SAVE_EXTENDED or EXTENDED or CAN_FORBID),
    DB(0x02 or INTEGER or ARRAY_2D or SAVE_EXTENDED or EXTENDED or CAN_FORBID),
    DC(0x03 or INTEGER or ARRAY_2D or SAVE_EXTENDED or EXTENDED or CAN_FORBID),
    DD(0x04 or INTEGER or ARRAY_2D or SAVE_EXTENDED or EXTENDED or CAN_FORBID),
    DE(0x05 or INTEGER or ARRAY_2D or SAVE_EXTENDED or EXTENDED or CAN_FORBID),
    __COUNT_INTEGER_ARRAY_2D__(0x06),
    __COUNT_STRING_ARRAY_2D__(0x00),

    TA(0x00 or INTEGER or ARRAY_3D or SAVE_EXTENDED or EXTENDED or CAN_FORBID),
    TB(0x01 or INTEGER or ARRAY_3D or SAVE_EXTENDED or EXTENDED or CAN_FORBID),
    __COUNT_INTEGER_ARRAY_3D__(0x02),
    __COUNT_STRING_ARRAY_3D__(0x00),

    // Calculated on read. Only CALC variables may be computed; RAND takes an
    // argument, CHARANUM none. The `NAME` group's index order is what
    // ConstantData walks, so those indices matter.
    RAND(0x00 or INTEGER or ARRAY_1D or CALC or UNCHANGEABLE),
    CHARANUM(0x01 or INTEGER or CALC or UNCHANGEABLE),

    ABLNAME(0x00 or STRING or ARRAY_1D or UNCHANGEABLE or CONSTANT or CAN_FORBID),
    EXPNAME(0x01 or STRING or ARRAY_1D or UNCHANGEABLE or CONSTANT or CAN_FORBID),
    TALENTNAME(0x02 or STRING or ARRAY_1D or UNCHANGEABLE or CONSTANT or CAN_FORBID),
    PALAMNAME(0x03 or STRING or ARRAY_1D or UNCHANGEABLE or CONSTANT or CAN_FORBID),
    TRAINNAME(0x04 or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT or CAN_FORBID),
    MARKNAME(0x05 or STRING or ARRAY_1D or UNCHANGEABLE or CONSTANT or CAN_FORBID),
    ITEMNAME(0x06 or STRING or ARRAY_1D or UNCHANGEABLE or CONSTANT or CAN_FORBID),
    BASENAME(0x07 or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT or CAN_FORBID),
    SOURCENAME(0x08 or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT or CAN_FORBID),
    EXNAME(0x09 or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT or CAN_FORBID),
    __DUMMY_STR__(0x0A or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT),
    EQUIPNAME(0x0B or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT or CAN_FORBID),
    TEQUIPNAME(0x0C or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT or CAN_FORBID),
    FLAGNAME(0x0D or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT or CAN_FORBID),
    TFLAGNAME(0x0E or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT or CAN_FORBID),
    CFLAGNAME(0x0F or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT or CAN_FORBID),
    TCVARNAME(0x10 or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT or CAN_FORBID),
    CSTRNAME(0x11 or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT or CAN_FORBID),
    STAINNAME(0x12 or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT or CAN_FORBID),
    CDFLAGNAME1(0x13 or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT or CAN_FORBID),
    CDFLAGNAME2(0x14 or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT or CAN_FORBID),
    STRNAME(0x15 or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT or CAN_FORBID),
    TSTRNAME(0x16 or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT or CAN_FORBID),
    SAVESTRNAME(0x17 or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT or CAN_FORBID),
    GLOBALNAME(0x18 or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT or CAN_FORBID),
    GLOBALSNAME(0x19 or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT or CAN_FORBID),
    DAYNAME(0x1A or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT or CAN_FORBID),
    TIMENAME(0x1B or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT or CAN_FORBID),
    MONEYNAME(0x1C or STRING or ARRAY_1D or UNCHANGEABLE or EXTENDED or CONSTANT or CAN_FORBID),
    __COUNT_CSV_STRING_ARRAY_1D__(0x1D),

    // GAMEBASE and other whole-game strings. AUTHER keeps Emuera's original
    // misspelling: games read it by name, so renaming it would break them.
    GAMEBASE_AUTHER(0x04 or STRING or CALC or UNCHANGEABLE or EXTENDED),
    GAMEBASE_AUTHOR(0x00 or STRING or CALC or UNCHANGEABLE or EXTENDED),
    GAMEBASE_INFO(0x01 or STRING or CALC or UNCHANGEABLE or EXTENDED),
    GAMEBASE_YEAR(0x02 or STRING or CALC or UNCHANGEABLE or EXTENDED),
    GAMEBASE_TITLE(0x03 or STRING or CALC or UNCHANGEABLE or EXTENDED),
    GAMEBASE_URL(0x0B or STRING or CALC or UNCHANGEABLE or EXTENDED),
    GAMEBASE_VERSIONNAME(0x0C or STRING or CALC or UNCHANGEABLE or EXTENDED),
    WINDOW_TITLE(0x05 or STRING or CALC or EXTENDED),
    __FILE__(0x06 or STRING or CALC or UNCHANGEABLE or EXTENDED),
    __FUNCTION__(0x07 or STRING or CALC or UNCHANGEABLE or EXTENDED),
    MONEYLABEL(0x08 or STRING or CALC or UNCHANGEABLE or EXTENDED),
    DRAWLINESTR(0x09 or STRING or CALC or UNCHANGEABLE or EXTENDED),
    EMUERA_VERSION(0x0A or STRING or CALC or UNCHANGEABLE or EXTENDED),

    LASTLOAD_TEXT(0x05 or STRING or CALC or UNCHANGEABLE or EXTENDED),

    GAMEBASE_GAMECODE(0x00 or INTEGER or CALC or UNCHANGEABLE or EXTENDED),
    GAMEBASE_VERSION(0x01 or INTEGER or CALC or UNCHANGEABLE or EXTENDED),
    GAMEBASE_ALLOWVERSION(0x02 or INTEGER or CALC or UNCHANGEABLE or EXTENDED),
    GAMEBASE_DEFAULTCHARA(0x03 or INTEGER or CALC or UNCHANGEABLE or EXTENDED),
    GAMEBASE_NOITEM(0x04 or INTEGER or CALC or UNCHANGEABLE or EXTENDED),
    LASTLOAD_VERSION(0x05 or INTEGER or CALC or UNCHANGEABLE or EXTENDED),
    LASTLOAD_NO(0x06 or INTEGER or CALC or UNCHANGEABLE or EXTENDED),
    __LINE__(0x07 or INTEGER or CALC or UNCHANGEABLE or EXTENDED),
    LINECOUNT(0x08 or INTEGER or CALC or UNCHANGEABLE or EXTENDED),
    ISTIMEOUT(0x0B or INTEGER or CALC or UNCHANGEABLE or EXTENDED),
    STATE(0x0C or INTEGER or CALC or UNCHANGEABLE or EXTENDED),
    __INT_MAX__(0x09 or INTEGER or CALC or UNCHANGEABLE or EXTENDED),
    __INT_MIN__(0x0A or INTEGER or CALC or UNCHANGEABLE or EXTENDED),

    // User-defined variables: 0xFC character-scoped, 0xFD reference, 0xFE
    // script-scoped (VARS*/VAR*), plus the commented-out 3D CVAR/REF variants
    // Emuera leaves out.
    CVAR(0xFC or INTEGER or CHARACTER_DATA or ARRAY_1D or EXTENDED),
    CVARS(0xFC or STRING or CHARACTER_DATA or ARRAY_1D or EXTENDED),
    CVAR2D(0xFC or INTEGER or CHARACTER_DATA or ARRAY_2D or EXTENDED),
    CVARS2D(0xFC or STRING or CHARACTER_DATA or ARRAY_2D or EXTENDED),
    REF(0xFD or INTEGER or ARRAY_1D or EXTENDED),
    REFS(0xFD or STRING or ARRAY_1D or EXTENDED),
    REF2D(0xFD or INTEGER or ARRAY_2D or EXTENDED),
    REFS2D(0xFD or STRING or ARRAY_2D or EXTENDED),
    REF3D(0xFD or INTEGER or ARRAY_3D or EXTENDED),
    REFS3D(0xFD or STRING or ARRAY_3D or EXTENDED),
    VAR(0xFE or INTEGER or ARRAY_1D or EXTENDED),
    VARS(0xFE or STRING or ARRAY_1D or EXTENDED),
    VAR2D(0xFE or INTEGER or ARRAY_2D or EXTENDED),
    VARS2D(0xFE or STRING or ARRAY_2D or EXTENDED),
    VAR3D(0xFE or INTEGER or ARRAY_3D or EXTENDED),
    VARS3D(0xFE or STRING or ARRAY_3D or EXTENDED),
}

// The `__COUNT_*` entries as plain Ints, for sizing storage. Derived rather than
// written out, so a count in the reference file shows up here unchanged.
val COUNT_CHARACTER_INTEGER: Int get() = VariableCode.__COUNT_CHARACTER_INTEGER__.index
val COUNT_CHARACTER_STRING: Int get() = VariableCode.__COUNT_CHARACTER_STRING__.index
val COUNT_CHARACTER_INTEGER_ARRAY: Int get() = VariableCode.__COUNT_CHARACTER_INTEGER_ARRAY__.index
val COUNT_CHARACTER_STRING_ARRAY: Int get() = VariableCode.__COUNT_CHARACTER_STRING_ARRAY__.index
val COUNT_CHARACTER_INTEGER_ARRAY_2D: Int get() = VariableCode.__COUNT_CHARACTER_INTEGER_ARRAY_2D__.index
val COUNT_CHARACTER_STRING_ARRAY_2D: Int get() = VariableCode.__COUNT_CHARACTER_STRING_ARRAY_2D__.index

val COUNT_INTEGER: Int get() = VariableCode.__COUNT_INTEGER__.index
val COUNT_STRING: Int get() = VariableCode.__COUNT_STRING__.index
val COUNT_INTEGER_ARRAY: Int get() = VariableCode.__COUNT_INTEGER_ARRAY__.index
val COUNT_STRING_ARRAY: Int get() = VariableCode.__COUNT_STRING_ARRAY__.index
val COUNT_INTEGER_ARRAY_2D: Int get() = VariableCode.__COUNT_INTEGER_ARRAY_2D__.index
val COUNT_STRING_ARRAY_2D: Int get() = VariableCode.__COUNT_STRING_ARRAY_2D__.index
val COUNT_INTEGER_ARRAY_3D: Int get() = VariableCode.__COUNT_INTEGER_ARRAY_3D__.index
val COUNT_STRING_ARRAY_3D: Int get() = VariableCode.__COUNT_STRING_ARRAY_3D__.index

/** Emuera's `__COUNT_CSV_STRING_ARRAY_1D__`: the number of CSV NAME arrays. */
val COUNT_CSV_STRING_ARRAY_1D: Int get() = VariableCode.__COUNT_CSV_STRING_ARRAY_1D__.index