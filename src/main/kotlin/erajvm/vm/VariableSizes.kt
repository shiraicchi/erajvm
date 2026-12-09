package erajvm.vm

/**
 * How long every built-in variable group is, as Emuera's `ConstantData` holds it.
 *
 * Emuera sizes its storage in `ConstantData.setDefaultArrayLength()`
 * (`Script/Data/ConstantData.cs`) and then lets a game's `VariableSize.csv`
 * override any single entry — which is task 3.8. The store only allocates, so
 * the defaults live here and the CSV arrives as an edit to the same fields.
 *
 * The character groups (BASE, TALENT, CFLAG…) are [CharacterArraySizes], which
 * `CharacterData` takes per character.
 */
class VariableSizes(
    /** Emuera's `VariableIntArrayLength`: one entry per 1D integer group. */
    val intArray: IntArray,
    /** Emuera's `VariableStrArrayLength`: one entry per 1D string group. */
    val strArray: IntArray,
    /** Emuera's `MaxDataList`: one entry per CSV string NAME array (ABLNAME…MONEYNAME). */
    val csvStrArray: IntArray,
    /** Emuera's `VariableIntArray2DLength`, `(rows shl 32) + columns` each. */
    val intArray2D: LongArray,
    /** Emuera's `VariableIntArray3DLength`, `(a shl 40) + (b shl 20) + c` each. */
    val intArray3D: LongArray,
    /** Emuera's `VariableStrArray2DLength`; EM declares no string 2D built-in. */
    val strArray2D: LongArray = LongArray(COUNT_STRING_ARRAY_2D),
    /** Emuera's `VariableStrArray3DLength`; EM declares no string 3D built-in. */
    val strArray3D: LongArray = LongArray(COUNT_STRING_ARRAY_3D),
) {
    /** Emuera's constant defaults, before any `VariableSize.csv` row. */
    companion object {
        /** A packed 2D length, as Emuera packs rows in the high 32 bits. */
        fun packed2D(rows: Int, columns: Int): Long =
            (rows.toLong() shl 32) + columns.toLong()

        /** A packed 3D length: 20 bits per dimension, the first in the high. */
        fun packed3D(a: Int, b: Int, c: Int): Long =
            (a.toLong() shl 40) + (b.toLong() shl 20) + c.toLong()

        fun defaults(): VariableSizes {
            val intArray = IntArray(COUNT_INTEGER_ARRAY) { DEFAULT_INT_ARRAY_LENGTH }
            // FLAG is the one built-in 1D integer array Emuera makes roomier,
            // and RANDDATA the only other with its own length.
            intArray[VariableCode.FLAG.index] = 10000
            intArray[VariableCode.RANDDATA.index] = 625

            val strArray = IntArray(COUNT_STRING_ARRAY) { DEFAULT_STRING_ARRAY_LENGTH }
            // STR is `__DUMMY_STR__` in Emuera, sized from STR.csv's row count.
            strArray[VariableCode.STR.index] = DEFAULT_STR_LENGTH

            // Emuera's `MaxDataList` sizes the CSV string NAME arrays. Indexed by
            // each NAME code's low 16 bits (VariableCode.__LOWERCASE__).
            val csvStrArray = IntArray(COUNT_CSV_STRING_ARRAY_1D) { DEFAULT_STRING_ARRAY_LENGTH }
            csvStrArray[VariableCode.ABLNAME.index] = 100
            csvStrArray[VariableCode.TALENTNAME.index] = 1000
            csvStrArray[VariableCode.EXPNAME.index] = 100
            csvStrArray[VariableCode.PALAMNAME.index] = 200
            csvStrArray[VariableCode.TRAINNAME.index] = 1000
            csvStrArray[VariableCode.MARKNAME.index] = 100
            csvStrArray[VariableCode.ITEMNAME.index] = 1000
            csvStrArray[VariableCode.BASENAME.index] = 100
            csvStrArray[VariableCode.SOURCENAME.index] = 1000
            csvStrArray[VariableCode.EXNAME.index] = 100
            csvStrArray[VariableCode.EQUIPNAME.index] = 100
            csvStrArray[VariableCode.TEQUIPNAME.index] = 100
            csvStrArray[VariableCode.FLAGNAME.index] = 10000
            csvStrArray[VariableCode.TFLAGNAME.index] = 1000
            csvStrArray[VariableCode.CFLAGNAME.index] = 1000
            csvStrArray[VariableCode.TCVARNAME.index] = 100
            csvStrArray[VariableCode.CSTRNAME.index] = 100
            csvStrArray[VariableCode.STAINNAME.index] = 1000
            csvStrArray[VariableCode.__DUMMY_STR__.index] = DEFAULT_STR_LENGTH
            csvStrArray[VariableCode.CDFLAGNAME1.index] = 1
            csvStrArray[VariableCode.CDFLAGNAME2.index] = 1
            csvStrArray[VariableCode.STRNAME.index] = DEFAULT_STR_LENGTH
            csvStrArray[VariableCode.TSTRNAME.index] = 100
            csvStrArray[VariableCode.SAVESTRNAME.index] = 100
            csvStrArray[VariableCode.GLOBALNAME.index] = 1000
            csvStrArray[VariableCode.GLOBALSNAME.index] = 100
            csvStrArray[VariableCode.DAYNAME.index] = 100
            csvStrArray[VariableCode.TIMENAME.index] = 100
            csvStrArray[VariableCode.MONEYNAME.index] = 100

            val intArray2D =
                LongArray(COUNT_INTEGER_ARRAY_2D) { packed2D(DEFAULT_2D_ROWS, DEFAULT_2D_COLUMNS) }
            val intArray3D = LongArray(COUNT_INTEGER_ARRAY_3D) {
                packed3D(DEFAULT_3D_A, DEFAULT_3D_B, DEFAULT_3D_C)
            }
            return VariableSizes(intArray, strArray, csvStrArray, intArray2D, intArray3D)
        }

        /** Emuera's fallback 1D integer length, and the length of ITEMPRICE. */
        const val DEFAULT_INT_ARRAY_LENGTH = 1000

        /** Emuera's fallback 1D string length. */
        const val DEFAULT_STRING_ARRAY_LENGTH = 100

        /** Emuera's fallback 1D string length for STR (`__DUMMY_STR__`). */
        const val DEFAULT_STR_LENGTH = 20000

        /** Emuera's fallback 2D dimensions, and its 3D ones. */
        const val DEFAULT_2D_ROWS = 100
        const val DEFAULT_2D_COLUMNS = 100
        const val DEFAULT_3D_A = 100
        const val DEFAULT_3D_B = 100
        const val DEFAULT_3D_C = 100
    }
}

/**
 * Unpacks one of [VariableSizes.intArray2D]'s packed lengths, the way Emuera's
 * `VariableData` constructor does: rows in the high 32 bits, columns in the low.
 */
fun unpack2D(packed: Long): Pair<Int, Int> =
    Pair((packed ushr 32).toInt(), (packed and 0x7FFFFFFF).toInt())

/** Unpacks one of [VariableSizes.intArray3D]'s packed lengths. */
fun unpack3D(packed: Long): Triple<Int, Int, Int> =
    Triple((packed ushr 40).toInt(), ((packed ushr 20) and 0xFFFFF).toInt(), (packed and 0xFFFFF).toInt())