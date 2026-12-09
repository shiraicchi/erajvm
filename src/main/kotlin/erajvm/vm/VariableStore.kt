package erajvm.vm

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
     * The characters, keyed by name (what `BASE:<name>:<variable>` names) and
     * kept in insertion order, so character number follows creation order —
     * task 3.4 fills these in.
     */
    val characters: LinkedHashMap<String, CharacterVariables> = LinkedHashMap()

    /** Emuera's user `#DIM` variables, by creation order — also the save order. */
    val arrays: LinkedHashMap<Int, ArrayVariable> = LinkedHashMap()

    /** Emuera's `GLOBAL`: the built-in integer globals scripts address by name. */
    val globals: LongArray get() = dataIntegerArray[VariableCode.GLOBAL.index]

    /** Emuera's `GLOBALS`: the built-in string globals. */
    val globalStrings: Array<String?> get() = dataStringArray[VariableCode.GLOBALS.index]

    /**
     * Adds a character's variables, replacing any character already holding
     * that name (a renamed character), as Emuera's character list does.
     */
    fun addCharacter(name: String, variables: CharacterVariables): CharacterVariables {
        characters[name] = variables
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
}