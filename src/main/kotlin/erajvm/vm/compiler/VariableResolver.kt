package erajvm.vm.compiler

import erajvm.vm.VariableCode
import erajvm.vm.VariableStore

/**
 * The result of resolving one variable name, mirroring Emuera's
 * `VariableParser.cs`: an Emuera [VariableCode] plus any index operands the
 * compiler must emit alongside it.
 *
 * Scalars carry no indices; arrays carry one index per dimension; character
 * data carries the character number (TARGET when implicit); #DIM user arrays
 * carry their creation-order id in [indices][0].
 */
data class ResolvedVariable(
    val code: VariableCode,
    val indices: List<Int> = emptyList(),
    val charaIndex: Int? = null,
    /**
     * The function whose instance this reference means — Emuera's `VAR@FUNCNAME`
     * name operand, or the enclosing function when the source wrote none. Only
     * function-scoped variables (`LOCAL`, `LOCALS`, `ARG`, `ARGS`) carry one;
     * null for a built-in variable addressed outside any function.
     */
    val scope: String? = null,
)

/** The context the resolver needs to look a name up. */
data class ResolveContext(
    val store: VariableStore,
    /** Explicit character number (NO), or null when TARGET is implicit. */
    val charaIndex: Int? = null,
    /**
     * The function being compiled, when the compiler knows it — Emuera's
     * `line.ParentLabelLine.LabelName`, which is what a bare `LOCAL`/`ARG`
     * reference scopes itself to. Null at top level and in the current
     * expression tests; the statement compiler fills it in.
     */
    val enclosingFunction: String? = null,
)

/**
 * Resolves eraBasic variable names to [VariableCode], case-insensitively per
 * Emuera's tokenizer (task 2.11). Built-in integer variables (task 2.2),
 * built-in string variables (task 2.3), character data variables (task 2.4),
 * character string variables (task 2.5), 2D and 3D arrays (task 2.6),
 * #DIM user arrays via [VariableStore.arrays] (task 2.8), and calculated
 * variables (task 2.9) all resolve by name.
 *
 * `LOCAL`, `LOCALS`, `ARG` and `ARGS` resolve to a *scope* rather than to one
 * shared slot (task 2.7): Emuera keys every function's instance under the
 * composite name `LOCAL@function name`, so a reference names the function whose
 * copy it means — either explicitly (`LOCAL@EVENTFIRST`) or by defaulting to the
 * function being compiled.
 */
class VariableResolver {

    private val integerVars: Map<String, VariableCode> = mapOf(
        "DAY" to VariableCode.DAY,
        "MONEY" to VariableCode.MONEY,
        "FLAG" to VariableCode.FLAG,
        "TFLAG" to VariableCode.TFLAG,
        "GLOBAL" to VariableCode.GLOBAL,
        "RANDDATA" to VariableCode.RANDDATA,
        // Section 5 targets: CALL/GETTIME/input results, and the REPEAT counter.
        "RESULT" to VariableCode.RESULT,
        "COUNT" to VariableCode.COUNT,
        // Character-number variables — FORM's `***`-style segments read these.
        "TARGET" to VariableCode.TARGET,
        "ASSI" to VariableCode.ASSI,
        "MASTER" to VariableCode.MASTER,
        "PLAYER" to VariableCode.PLAYER,
    ) + letterVars()

    private val stringVars: Map<String, VariableCode> = mapOf(
        "SAVESTR" to VariableCode.SAVESTR,
        "STR" to VariableCode.STR,
        "RESULTS" to VariableCode.RESULTS,
        "TSTR" to VariableCode.TSTR,
        "GLOBALS" to VariableCode.GLOBALS,
    )

    // Task 2.7: Emuera's function-scoped variables — every instance is keyed by
    // the function that owns it (`IdentifierDictionary` stores `LOCAL@function
    // name`), so they resolve to a scope, not to one shared slot.
    private val functionScopedIntegerVars: Map<String, VariableCode> = mapOf(
        "LOCAL" to VariableCode.LOCAL,
        "ARG" to VariableCode.ARG,
    )

    private val functionScopedStringVars: Map<String, VariableCode> = mapOf(
        "LOCALS" to VariableCode.LOCALS,
        "ARGS" to VariableCode.ARGS,
    )

    // Task 2.4: Character data integer variables — non-array scalars and 1D
    // arrays. All carry CHARACTER_DATA, so they take [ResolveContext.charaIndex].
    private val characterDataIntegerVars: Map<String, VariableCode> = mapOf(
        "ISASSI" to VariableCode.ISASSI,
        "NO" to VariableCode.NO,
        "BASE" to VariableCode.BASE,
        "MAXBASE" to VariableCode.MAXBASE,
        "ABL" to VariableCode.ABL,
        "TALENT" to VariableCode.TALENT,
        "EXP" to VariableCode.EXP,
        "MARK" to VariableCode.MARK,
        "PALAM" to VariableCode.PALAM,
        "SOURCE" to VariableCode.SOURCE,
        "EX" to VariableCode.EX,
        "CFLAG" to VariableCode.CFLAG,
        "JUEL" to VariableCode.JUEL,
        "RELATION" to VariableCode.RELATION,
        "EQUIP" to VariableCode.EQUIP,
        "TEQUIP" to VariableCode.TEQUIP,
        "STAIN" to VariableCode.STAIN,
        "GOTJUEL" to VariableCode.GOTJUEL,
        "NOWEX" to VariableCode.NOWEX,
        "DOWNBASE" to VariableCode.DOWNBASE,
        "CUP" to VariableCode.CUP,
        "CDOWN" to VariableCode.CDOWN,
        "TCVAR" to VariableCode.TCVAR,
        "CDFLAG" to VariableCode.CDFLAG,
    )

    // Task 2.5: Character data string variables — scalars and the CSTR array.
    private val characterDataStringVars: Map<String, VariableCode> = mapOf(
        "NAME" to VariableCode.NAME,
        "CALLNAME" to VariableCode.CALLNAME,
        "NICKNAME" to VariableCode.NICKNAME,
        "MASTERNAME" to VariableCode.MASTERNAME,
        "CSTR" to VariableCode.CSTR,
    )

    // Task 2.6: Non-character 2D and 3D arrays — no charaIndex needed.
    private val array2DVars: Map<String, VariableCode> = mapOf(
        "DITEMTYPE" to VariableCode.DITEMTYPE,
        "DA" to VariableCode.DA,
        "DB" to VariableCode.DB,
        "DC" to VariableCode.DC,
        "DD" to VariableCode.DD,
        "DE" to VariableCode.DE,
    )

    private val array3DVars: Map<String, VariableCode> = mapOf(
        "TA" to VariableCode.TA,
        "TB" to VariableCode.TB,
    )

    // Task 2.9: Calculated variables — computed on read, never stored.
    private val calcVars: Map<String, VariableCode> = mapOf(
        "RAND" to VariableCode.RAND,
        "CHARANUM" to VariableCode.CHARANUM,
    )

    /** All character data variables, integer and string, share charaIndex. */
    private val characterDataVars: Map<String, VariableCode> =
        characterDataIntegerVars + characterDataStringVars

    private fun letterVars(): Map<String, VariableCode> =
        ('A'..'Z').associateWith { letter ->
            VariableCode.entries.find { it.name == letter.toString() }!!
        }.mapKeys { (letter, _) -> letter.toString() }

    /**
     * Resolves [name] to a [ResolvedVariable] against [context].
     *
     * [scope] is Emuera's `VAR@FUNCNAME` name operand, the `subKey` of
     * `IdentifierDictionary.GetVariableToken`. Only function-scoped variables
     * take one; a scope on anything else is Emuera's `UsedAtForGlobalVar` error.
     */
    fun resolve(name: String, context: ResolveContext, scope: String? = null): ResolvedVariable {
        val upper = name.uppercase()
        functionScopedIntegerVars[upper]?.let { code ->
            return ResolvedVariable(code, scope = scope ?: context.enclosingFunction)
        }
        functionScopedStringVars[upper]?.let { code ->
            return ResolvedVariable(code, scope = scope ?: context.enclosingFunction)
        }
        // Function-private `#DIM` variables resolve before any global, as
        // Emuera's `GetPrivateVariable` does; their storage is declared under
        // the composite name `NAME@FUNCTION`. A private cannot take an explicit
        // `@scope` (Emuera's `UsedAtForPrivVar`), which the check below rejects.
        if (scope == null && context.enclosingFunction != null) {
            val privateId = context.store.arrays.entries.firstOrNull {
                it.value.name == "$upper@${context.enclosingFunction.uppercase()}"
            }?.key
            if (privateId != null) {
                val array = context.store.arrays[privateId]!!
                return ResolvedVariable(
                    if (array.isString) VariableCode.VARS else VariableCode.VAR,
                    indices = listOf(privateId),
                )
            }
        }
        if (scope != null) {
            throw CompileException(
                "$name@$scope: only LOCAL, LOCALS, ARG and ARGS take a function name",
            )
        }
        return when {
            integerVars.containsKey(upper) -> ResolvedVariable(integerVars[upper]!!)
            stringVars.containsKey(upper) -> ResolvedVariable(stringVars[upper]!!)
            characterDataVars.containsKey(upper) -> {
                val code = characterDataVars[upper]!!
                ResolvedVariable(code, charaIndex = context.charaIndex)
            }
            array2DVars.containsKey(upper) -> ResolvedVariable(array2DVars[upper]!!)
            array3DVars.containsKey(upper) -> ResolvedVariable(array3DVars[upper]!!)
            calcVars.containsKey(upper) -> ResolvedVariable(calcVars[upper]!!)
            upper == "CHARDATA" || upper == "ITEMDATA" || upper == "SKILLDATA" -> {
                throw CompileException("$name is a built-in function, not a variable")
            }
            else -> {
                // Task 2.8: #DIM user arrays — resolve name → creation-order id.
                val arrayId = context.store.arrays.entries.firstOrNull {
                    it.value.name.uppercase() == upper
                }?.key
                if (arrayId != null) {
                    val array = context.store.arrays[arrayId]!!
                    val code = if (array.isString) VariableCode.VARS else VariableCode.VAR
                    ResolvedVariable(code, indices = listOf(arrayId))
                } else {
                    throw CompileException("unknown variable: $name")
                }
            }
        }
    }
}
