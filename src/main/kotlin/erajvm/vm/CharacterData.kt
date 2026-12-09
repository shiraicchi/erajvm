package erajvm.vm

/**
 * One character's variables (task 3.2), mirroring
 * `references/emuera-em/.../Statements/Variable/CharacterData.cs`.
 *
 * Emuera keeps a character's variables in six parallel arrays: two scalars
 * (`ISASSI`, `NO`), the 1D integer and string arrays (`BASE`…`TCVAR`, `CSTR`),
 * and the 2D ones (`CDFLAG`, and an empty string slot). Which array holds which
 * variable is [VariableCode]'s low 16 bits — `dataIntegerArray[VariableCode.BASE.index]`
 * is `BASE:0`, `BASE:1`, … — so a game's indices are Emuera's, not ours.
 *
 * The array lengths come from [CharacterArraySizes]: 100 for most character
 * arrays, 1000 for TALENT and CFLAG, 200 for JUEL and GOTJUEL, and 1×1 for the
 * 2D ones. GAMEBASE.CSV and VariableSize.CSV change them at startup (task 3.8),
 * which is why they are a parameter and not constants here.
 */
class CharacterData(sizes: CharacterArraySizes = CharacterArraySizes.defaults()) {
    /** `ISASSI`, `NO` — Emuera's `dataInteger`. */
    val dataInteger: LongArray = LongArray(COUNT_CHARACTER_INTEGER)

    /** `NAME`, `CALLNAME`, `NICKNAME`, `MASTERNAME` — Emuera's `dataString`. */
    val dataString: Array<String?> = arrayOfNulls(COUNT_CHARACTER_STRING)

    /** Each 1D integer array a character can have, indexed by [VariableCode.index]. */
    val dataIntegerArray: Array<LongArray>

    /** Each 1D string array a character can have (`CSTR`). */
    val dataStringArray: Array<Array<String?>>

    /** `CDFLAG` and any future character 2D integer array. */
    val dataIntegerArray2D: Array<Array<LongArray>>

    /** Character 2D string arrays — Emuera declares none, so this stays empty. */
    val dataStringArray2D: Array<Array<Array<String?>>> = emptyArray()

    /**
     * User-defined character variables (`CVAR`, `CVAR2D`, …), one entry per
     * declaration in order — task 3.5's `ArrayVariable`/flat storage.
     */
    val userDefCVarDataList: MutableList<Any> = ArrayList()

    init {
        require(sizes.intArrayLengths.size == COUNT_CHARACTER_INTEGER_ARRAY) {
            "character 1D integer sizes must have $COUNT_CHARACTER_INTEGER_ARRAY entries"
        }
        require(sizes.strArrayLengths.size == COUNT_CHARACTER_STRING_ARRAY) {
            "character 1D string sizes must have $COUNT_CHARACTER_STRING_ARRAY entries"
        }
        require(sizes.intArray2DLengths.size == COUNT_CHARACTER_INTEGER_ARRAY_2D) {
            "character 2D integer sizes must have $COUNT_CHARACTER_INTEGER_ARRAY_2D entries"
        }
        dataIntegerArray = Array(COUNT_CHARACTER_INTEGER_ARRAY) { LongArray(sizes.intArrayLengths[it]) }
        dataStringArray = Array(COUNT_CHARACTER_STRING_ARRAY) {
            arrayOfNulls<String?>(sizes.strArrayLengths[it])
        }
        dataIntegerArray2D = Array(COUNT_CHARACTER_INTEGER_ARRAY_2D) {
            val packed = sizes.intArray2DLengths[it]
            val rows = (packed ushr 32).toInt()
            val columns = (packed and TWO_DIMENSION_LENGTH_MASK).toInt()
            Array(rows) { LongArray(columns) }
        }
    }

    private companion object {
        /**
         * How Emuera packs a 2D array's lengths into one long: the first
         * dimension in the high 32 bits, the second in the low 31
         * (`ConstantData.CharacterIntArray2DLength`).
         */
        const val TWO_DIMENSION_LENGTH_MASK = 0x7FFFFFFFL
    }
}

/**
 * The per-group array lengths [CharacterData] is built from — what
 * `ConstantData.CharacterIntArrayLength` and its siblings hold (task 3.8).
 *
 * These are data, not rules: [defaults] fills in Emuera's no-CSV values, and a
 * VariableSize.CSV row replaces them wholesale (a game raising TALENT's size
 * must win over the default).
 *
 * 2D lengths arrive packed exactly as Emuera's `(1L << 32) + 1L` style is, so
 * the same value can round-trip a VariableSize.CSV row.
 */
class CharacterArraySizes(
    val intArrayLengths: IntArray,
    val strArrayLengths: IntArray,
    val intArray2DLengths: LongArray,
    val strArray2DLengths: LongArray,
) {
    companion object {
        /**
         * Emuera's `ConstantData` defaults for character arrays: 100 for most,
         * 1000 for TALENT and CFLAG, 200 for JUEL and GOTJUEL, 1×1 for 2D.
         */
        fun defaults(): CharacterArraySizes {
            val ints = IntArray(COUNT_CHARACTER_INTEGER_ARRAY) { DEFAULT_CHARACTER_INT_ARRAY_LENGTH }
            ints[VariableCode.TALENT.index] = 1000
            ints[VariableCode.CFLAG.index] = 1000
            ints[VariableCode.JUEL.index] = 200
            ints[VariableCode.GOTJUEL.index] = 200
            return CharacterArraySizes(
                intArrayLengths = ints,
                strArrayLengths =
                    IntArray(COUNT_CHARACTER_STRING_ARRAY) { DEFAULT_CHARACTER_STR_ARRAY_LENGTH },
                intArray2DLengths = LongArray(COUNT_CHARACTER_INTEGER_ARRAY_2D) { DEFAULT_2D_LENGTH },
                strArray2DLengths = LongArray(COUNT_CHARACTER_STRING_ARRAY_2D) { DEFAULT_2D_LENGTH },
            )
        }

        const val DEFAULT_CHARACTER_INT_ARRAY_LENGTH = 100
        const val DEFAULT_CHARACTER_STR_ARRAY_LENGTH = 100

        /** A 1×1 2D array, as Emuera's `(1L << 32) + 1L`. */
        const val DEFAULT_2D_LENGTH = (1L shl 32) + 1L
    }
}