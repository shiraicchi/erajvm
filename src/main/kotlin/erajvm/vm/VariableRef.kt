package erajvm.vm

/**
 * A resolved reference to a game variable (task 3.6).
 *
 * `resolve(name)` turns an eraBasic variable name — `MONEY`, `LOCAL:1`,
 * `BASE:1:体力`, `CSTR:0:5`, `DA:0:1` — into a [VariableRef] that names the
 * variable's [VariableCode], its character number when it's character data,
 * and the index expressions that [VariableEvaluator] (task 3.7) will evaluate
 * before reading or writing.
 *
 * The name part (before the first `:`) is looked up in Emuera's name table:
 * every non-`__` [VariableCode] enum entry maps to its code, as
 * `VariableIdentifier.nameDic` does in
 * `Script/Statements/Variable/VariableIdentifier.cs`. The colon-separated parts
 * after it are the character number (for character data) and array indices,
 * stored as strings until the expression parser (parser-loader change)
 * evaluates them.
 *
 * User-declared arrays (`#DIM` names) aren't in the code table; the parser
 * (change 2) resolves those through [VariableStore.arrays]. `resolve` throws
 * [VmException] for any name it doesn't recognize.
 */
data class VariableRef(
    /** Emuera's variable code — the group and slot the variable lives in. */
    val code: VariableCode,

    /** The character number for character data; null for non-character variables. */
    val chara: Int? = null,

    /**
     * The index expressions after the character number, as source strings.
     * Empty for scalars; one entry per array dimension.
     */
    val indexStrings: List<String> = emptyList(),

    /**
     * The `VAR@FUNCNAME` scope operand (Emuera's `subId`): the function whose
     * instance of a function-scoped variable (`LOCAL`, `LOCALS`, `ARG`, `ARGS`)
     * this reference means, or null for a global/built-in-scoped one.
     */
    val scope: String? = null,
) {
    /** True when this variable is computed on read rather than stored (CALC variables). */
    val isCalc: Boolean get() = code.isCalc

    /** True when this variable holds a string. */
    val isString: Boolean get() = code.isString

    /** How many array indices this variable expects (0 for a scalar). */
    val arity: Int
        get() = when {
            code.isArray3D -> 3
            code.isArray2D -> 2
            code.isArray1D -> 1
            else -> 0
        }
}

/** Every eraBasic variable name Emuera knows, mapped to its [VariableCode]. */
internal val nameToCode: Map<String, VariableCode> = buildMap {
    for (code in VariableCode.values()) {
        val key = code.name
        if (key.isNotEmpty() && !key.startsWith("__") && !containsKey(key)) {
            put(key, code)
        }
    }
}

/**
 * Resolves an eraBasic variable name string to a [VariableRef].
 *
 * Handles `BASE:`, `GLOBAL:`, `LOCAL:`, and bare names, plus character data
 * (`BASE:1:体力`) and array indices (`DA:0:1`, `TA:0:1:2`).
 *
 * For character data, the first colon part is the character number and the
 * rest are indices; for other variables every colon part is an index.
 * Throws [VmException] when the name isn't a known built-in variable.
 */
fun resolve(name: String): VariableRef {
    val parts = name.split(":")
    val key = parts[0]
    val code = nameToCode[key]
        ?: throw VmException("$name: unknown variable $key")

    val chara: Int?
    val indexStrings: List<String>
    if (code.isCharacterData) {
        if (parts.size >= 2) {
            chara = parts[1].toIntOrNull()
                ?: throw VmException("$name: character number must be an integer, not '${parts[1]}'")
            indexStrings = parts.drop(2)
        } else {
            chara = null
            indexStrings = emptyList()
        }
    } else {
        chara = null
        indexStrings = parts.drop(1)
    }

    return VariableRef(code, chara, indexStrings)
}
