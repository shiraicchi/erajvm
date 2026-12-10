package erajvm.parser.erhloader

/**
 * Maps user-defined names (variables and macros) to codes/IDs, mirroring
 * Emuera.EM's `Script/Data/IdentifierDictionary.cs`.
 *
 * Variable names map to array IDs assigned by creation order. Macro names map
 * to their replacement values. Both keep insertion order via LinkedHashMap.
 */
class IdentifierDictionary {
    private val variableIds = LinkedHashMap<String, Int>()
    private val macroValues = LinkedHashMap<String, String>()
    private var nextId = 0

    /** Registers a user-defined variable, assigning it the next array ID. */
    fun addVariable(name: String): Int {
        variableIds[name] = nextId
        nextId++
        return nextId - 1
    }

    /** Registers a macro defined with `#DEFINE NAME VALUE`. */
    fun addMacro(name: String, value: String) {
        macroValues[name] = value
    }

    fun getVariableId(name: String): Int? = variableIds[name]
    fun getMacro(name: String): String? = macroValues[name]
    fun hasVariable(name: String): Boolean = variableIds.containsKey(name)
    fun hasMacro(name: String): Boolean = macroValues.containsKey(name)

    val variableCount: Int get() = variableIds.size
    val macroCount: Int get() = macroValues.size

    fun clear() {
        variableIds.clear()
        macroValues.clear()
        nextId = 0
    }
}
