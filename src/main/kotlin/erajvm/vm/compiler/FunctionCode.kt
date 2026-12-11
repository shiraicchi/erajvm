package erajvm.vm.compiler

/**
 * Emuera's built-in expression function codes, mirroring the name table in
 * `references/emuera-em/.../Statements/Function/Creator.cs`.
 *
 * Each entry's name is the function name as scripts write it (case-insensitive,
 * per Emuera's tokenizer). The ordinal is EraJVM-internal — nothing that crosses
 * into a save file.
 */
enum class FunctionCode {
    // Arithmetic (task 3.2)
    ABS, MAX, MIN, MOD, POW, ROUND, FLOOR, CEIL, INT,
    SQRT, SIN, COS, TAN, ASIN, ACOS, ATAN,
    LOG, LN, EXP, PI, E,

    // Bitwise (task 3.3)
    AND, OR, XOR, NOT, SHL, SHR,
    GETBIT, SETBIT, CLRBIT, BITCOUNT,

    // String (task 3.4)
    STRCOUNT, STRFIND, SUBSTRING, MID, LEFT, RIGHT, REPLACE,
    TOSTR, TOSTRHEX, TOSTRBIN, STRLENS, STRLENSU,
    UPPER, LOWER, PROPER, TRIM, LTRIM, RTRIM,
    ESCAPE, SPLIT, JOIN,

    // Random (task 3.5)
    RAND, RANDOMIZE,

    // Date/Time (task 3.6)
    GETTIME, GETTIME2, DATEFMT, TIMEFMT,

    // DataTable stubs (task 3.7)
    MAP_GET, MAP_SET, MAP_EXIST, MAP_KEYS,
    DT_GET, DT_SET, DT_ROWS, DT_COLS,

    // XML stubs (task 3.8)
    XML_GET, XML_SET, XML_EXIST,

    // Character/Party (task 3.9)
    CHARDATA, ITEMDATA, SKILLDATA, CHARANUM, CHARANUM2,

    // System/Info (task 3.10)
    VERSION, EMUERA_VERSION,
    GAMEBASE_TITLE, GAMEBASE_AUTHOR, GAMEBASE_INFO, GAMEBASE_YEAR,
    GAMEBASE_URL, GAMEBASE_VERSIONNAME, GAMEBASE_GAMECODE,
    GAMEBASE_VERSION, GAMEBASE_ALLOWVERSION,
    GAMEBASE_DEFAULTCHARA, GAMEBASE_NOITEM,
    LINECOUNT, __LINE__, __FUNCTION__, __FILE__,

    // Array ops (task 3.11)
    ARRAYSIZE, ARRAYCLEAR, ARRAYINSERT, ARRAYDELETE,
}

/** Case-insensitive name → code lookup, mirroring Emuera's `methodList`. */
private val nameToCode: Map<String, FunctionCode> = buildMap {
    for (code in FunctionCode.values()) put(code.name.lowercase(), code)
}

/** Looks up [functionName] (case-insensitively) to its [FunctionCode], or null. */
fun byName(functionName: String): FunctionCode? = nameToCode[functionName.lowercase()]
