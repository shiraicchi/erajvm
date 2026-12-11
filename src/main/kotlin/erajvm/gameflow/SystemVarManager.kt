package erajvm.gameflow

import erajvm.vm.VariableCode
import erajvm.vm.VariableStore
import erajvm.vm.index
import erajvm.vm.isArray1D
import erajvm.vm.isCharacterData
import erajvm.vm.isString

/**
 * System-variable defaults per game state, mirroring Emuera's per-state
 * variable initialization (e.g. `UpdateInBeginTrain()` in
 * `Process.SystemProc.cs`).
 *
 * [defaults] maps each [GameState] to the variables it resets on entry and
 * their default values. [stateSpecific] marks which variables are reset on
 * state enter; everything else is [persistent] and carries across states.
 *
 * On state enter, [applyDefaults] writes each state-specific default into the
 * [VariableStore], leaving persistent variables untouched.
 */
class SystemVarManager private constructor(
    private val store: VariableStore,
    val defaults: Map<GameState, Map<VariableCode, Any>>,
    val stateSpecific: Set<VariableCode>,
) {

    /** Applies [state]'s state-specific defaults to [store]. Persistent vars
     *  are left as they are — they carry across state changes. */
    fun applyDefaults(state: GameState) {
        val stateDefaults = defaults[state] ?: return
        for ((code, value) in stateDefaults) {
            if (code !in stateSpecific) continue
            when {
                code.isCharacterData -> applyCharaDefault(code, value)
                code.isString -> applyStringDefault(code, value)
                else -> applyIntDefault(code, value)
            }
        }
    }

    private fun applyIntDefault(code: VariableCode, value: Any) {
        val ivalue = valueToLong(value)
        if (code.isArray1D) {
            store.dataIntegerArray[code.index].fill(ivalue)
        } else {
            store.dataIntegerArray[code.index][0] = ivalue
        }
    }

    private fun applyStringDefault(code: VariableCode, value: Any) {
        val svalue = value.toString()
        if (code.isArray1D) {
            store.dataStringArray[code.index].fill(svalue)
        } else {
            store.dataStringArray[code.index][0] = svalue
        }
    }

    private fun applyCharaDefault(code: VariableCode, value: Any) {
        for (charVars in store.characters.values) {
            when {
                code.isString -> {
                    if (code.isArray1D) {
                        charVars.strings(code).fill(value.toString())
                    } else {
                        when (code) {
                            VariableCode.NAME -> charVars.name = value.toString()
                            VariableCode.CALLNAME -> charVars.callName = value.toString()
                            VariableCode.NICKNAME -> charVars.nickname = value.toString()
                            VariableCode.MASTERNAME -> charVars.masterName = value.toString()
                            else -> {}
                        }
                    }
                }
                code.isArray1D -> {
                    charVars.integers(code).fill(valueToLong(value))
                }
                else -> {
                    when (code) {
                        VariableCode.ISASSI -> charVars.isAssi = valueToLong(value)
                        VariableCode.NO -> charVars.no = valueToLong(value)
                        else -> {}
                    }
                }
            }
        }
    }

    private fun valueToLong(value: Any): Long = when (value) {
        is Int -> value.toLong()
        is Long -> value
        else -> 0L
    }

    companion object {
        /** Builds a [SystemVarManager] over [store] with Emuera's per-state
         *  defaults and the state-specific / persistent split. */
        fun forStore(store: VariableStore): SystemVarManager {
            val defaults = buildDefaults()
            val stateSpecific = defaults.values.flatMap { it.keys }.toSet()
            return SystemVarManager(store, defaults, stateSpecific)
        }

        private fun buildDefaults(): Map<GameState, Map<VariableCode, Any>> {
            return buildMap {
                // TRAIN enter resets training temporaries (Emuera's
                // UpdateInBeginTrain): ASSIPLAY, PREVCOM, NEXTCOM, TFLAG,
                // TSTR, and per-character GOTJUEL, TEQUIP, EX, PALAM, SOURCE,
                // TCVAR. STAIN's default comes from _Replace.csv and is not a
                // uniform fill, so it is not included here.
                put(GameState.TRAIN, buildMap {
                    put(VariableCode.ASSIPLAY, 0)
                    put(VariableCode.PREVCOM, -1)
                    put(VariableCode.NEXTCOM, -1)
                    put(VariableCode.TFLAG, 0)
                    put(VariableCode.TSTR, "")
                    put(VariableCode.GOTJUEL, 0)
                    put(VariableCode.TEQUIP, 0)
                    put(VariableCode.EX, 0)
                    put(VariableCode.PALAM, 0)
                    put(VariableCode.SOURCE, 0)
                    put(VariableCode.TCVAR, 0)
                })
                // All other states: no state-specific resets (persistent vars
                // carry across states).
            }
        }
    }
}
