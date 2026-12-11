package erajvm.vm

import erajvm.parser.csvloader.CsvNameTables

/**
 * Every variable a running game holds, as Emuera's `VariableData`
 * (`Script/Statements/Variable/VariableData.cs`) holds it.
 *
 * Emuera gives each built-in variable its own length from its group's
 * `__COUNT_*` entry: the group is picked by the flags in the packed
 * [VariableCode], the slot inside it by the code's low 16 bits
 * ([VariableCode.index]). Every built-in — `MONEY` included — is an array
 * there (`MONEY = 0x01 | __INTEGER__ | __ARRAY_1D__`), so a scalar is read at
 * index 0 of its group; Emuera's own `dataInteger`/`dataString` stay empty and
 * are not mirrored here.
 *
 * Storage is allocated from [VariableSizes], which is `ConstantData`'s
 * `setDefaultArrayLength()`; a game's `VariableSize.csv` edits the same sizes
 * before the store is built (task 3.8).
 */
class VariableStore(
    sizes: VariableSizes = VariableSizes.defaults(),
    characterSizes: CharacterArraySizes = CharacterArraySizes.defaults(),
) {
    /** What every newly added character's arrays are sized with. */
    val characterSizes: CharacterArraySizes = characterSizes

    /** The current game state code, as exposed to scripts via SYSTEM.STATE.
     *  Defaults to NORMAL (0xFFFF); the GameFlowManager updates it on
     *  every state transition (task 2.4). */
    var currentGameState: Int = 0xFFFF

    /** Emuera's `dataIntegerArray`: the 1D integer groups, FLAG first by index. */
    val dataIntegerArray: Array<LongArray> =
        Array(COUNT_INTEGER_ARRAY) { LongArray(sizes.intArray[it]) }

    /** Emuera's `dataStringArray`: the 1D string groups, SAVESTR/TSTR/STR… */
    val dataStringArray: Array<Array<String?>> =
        Array(COUNT_STRING_ARRAY) { arrayOfNulls(sizes.strArray[it]) }

    /** Emuera's `dataIntegerArray2D`: DITEMTYPE, DA–DE, packed rows/columns. */
    val dataIntegerArray2D: Array<Array<LongArray>> =
        Array(COUNT_INTEGER_ARRAY_2D) { group ->
            val (rows, columns) = unpack2D(sizes.intArray2D[group])
            Array(rows) { LongArray(columns) }
        }

    /** Emuera's `dataStringArray2D`; no EM built-in declares one. */
    val dataStringArray2D: Array<Array<Array<String?>>> =
        Array(COUNT_STRING_ARRAY_2D) { group ->
            val (rows, columns) = unpack2D(sizes.strArray2D[group])
            Array(rows) { arrayOfNulls<String>(columns) }
        }

    /** Emuera's `dataIntegerArray3D`: TA and TB. */
    val dataIntegerArray3D: Array<Array<Array<LongArray>>> =
        Array(COUNT_INTEGER_ARRAY_3D) { group ->
            val (a, b, c) = unpack3D(sizes.intArray3D[group])
            Array(a) { Array(b) { LongArray(c) } }
        }

    /** Emuera's `dataStringArray3D`; no EM built-in declares one. */
    val dataStringArray3D: Array<Array<Array<Array<String?>>>> =
        Array(COUNT_STRING_ARRAY_3D) { group ->
            val (a, b, c) = unpack3D(sizes.strArray3D[group])
            Array(a) { Array(b) { arrayOfNulls<String>(c) } }
        }

    /**
     * The characters in creation order, so character number follows creation
     * order — task 3.4 fills these in. The key is each character's name, made
     * unique when two characters share one (see [addCharacter]).
     */
    val characters: LinkedHashMap<String, CharacterVariables> = LinkedHashMap()

    /** Emuera's user `#DIM` variables, by creation order — also the save order. */
    val arrays: LinkedHashMap<Int, ArrayVariable> = LinkedHashMap()

    /**
     * Emuera's function-scoped `LOCAL`/`LOCALS`/`ARG`/`ARGS` instances, keyed by
     * the composite name `IdentifierDictionary` builds for them — `LOCAL@function
     * name` — so each function owns its own copy, as in Emuera's `VariableLocal`
     * (`Script/Data/IdentifierDictionary.cs`).
     *
     * Allocated on first use, never cleared between calls: Emuera's locals are
     * "not initialized when a function is called", and recursion reuses the same
     * instance. Not written to a save file, as Emuera's locals aren't.
     */
    private val scopedIntegers: MutableMap<String, LongArray> = HashMap()

    /** As [scopedIntegers], for the string locals `LOCALS`/`ARGS`. */
    private val scopedStrings: MutableMap<String, Array<String?>> = HashMap()

    /** CSV name tables (CHARA/ITEM/SKILL …) loaded at startup, queried by
     * `CHARDATA`, `ITEMDATA` and keyword→integer resolution. Empty by default. */
    var csvNameTables: CsvNameTables = CsvNameTables()

    /** Emuera's `GLOBAL`: the built-in integer globals scripts address by name. */
    val globals: LongArray get() = dataIntegerArray[VariableCode.GLOBAL.index]

    /** Emuera's `GLOBALS`: the built-in string globals. */
    val globalStrings: Array<String?> get() = dataStringArray[VariableCode.GLOBALS.index]

    /**
     * Adds a character's variables.
     *
     * Emuera's `CharacterList` is a plain list, so two characters may hold the
     * same name and each keeps its own number. The map's key has to stay unique
     * for that to hold here, so a name already taken gets an internal key; the
     * character's name is its NAME variable, not this key, and a lookup by name
     * finds the first character holding it.
     */
    fun addCharacter(name: String, variables: CharacterVariables): CharacterVariables {
        var key = name
        var taken = 1
        while (characters.containsKey(key)) key = "$name#${++taken}"
        characters[key] = variables
        return variables
    }

    /** The character [name]'s variables, or null when no character has it. */
    fun character(name: String): CharacterVariables? = characters[name]

    /** Removes the character [name], as Emuera's DELETECHARA frees its slot. */
    fun removeCharacter(name: String): CharacterVariables? = characters.remove(name)

    /**
     * Registers a user-declared array (task 3.5) in the next creation-order id,
     * which is the id the save format writes it under; returns the id.
     */
    fun declareArray(variable: ArrayVariable): Int {
        val id = arrays.size
        variable.id = id
        arrays[id] = variable
        return id
    }

    /** The user-declared array with creation-order [id], or null. */
    fun array(id: Int): ArrayVariable? = arrays[id]

    /**
     * The integer local [scopeKey] names, allocated on first use at Emuera's
     * default 1D length (`LOCAL` and `ARG` are both 1000).
     */
    fun scopedIntegerArray(scopeKey: String): LongArray =
        scopedIntegers.getOrPut(scopeKey) { LongArray(VariableSizes.DEFAULT_INT_ARRAY_LENGTH) }

    /** As [scopedIntegerArray], for the string locals `LOCALS`/`ARGS` (100). */
    fun scopedStringArray(scopeKey: String): Array<String?> =
        scopedStrings.getOrPut(scopeKey) { arrayOfNulls(VariableSizes.DEFAULT_STRING_ARRAY_LENGTH) }
}