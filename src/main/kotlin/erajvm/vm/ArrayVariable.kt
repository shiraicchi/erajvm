package erajvm.vm

/**
 * A variable a game declared with `#DIM`/`#DIMS` (task 3.5), Emuera's
 * `UserDefinedVariableData` plus the storage its `*VariableToken` classes
 * allocate (`Script/Data/UserDefinedVariable.cs`,
 * `Script/Statements/Variable/VariableToken.cs`).
 *
 * Storage is one flat row-major array: `ARR[1][2]` is element `1 * lengths[1] + 2`,
 * which is how Emuera's own multidim arrays map onto their element order. Scalars
 * are just dimension-1 arrays of length 1, as they are in Emuera.
 *
 * Bounds are checked on every access and an out-of-range one fails — Emuera's
 * `UserDefinedVariableToken.CheckElement` throws `OoRVarArg` rather than
 * returning a default, and EraJVM keeps that (errors are not lenient).
 */
class ArrayVariable(
    /** The name scripts use, as `#DIM` spells it. */
    val name: String,
    /** `#DIMS` declares a string array; `#DIM` an integer one. */
    val isString: Boolean,
    /** One length per dimension, 1 to 3 of them. */
    lengths: IntArray,
    /** `GLOBAL`: outlives a function, saved with the game. */
    val isGlobal: Boolean = false,
    /** `SAVEDATA`: written into a save file. */
    val isSave: Boolean = false,
    /** `STATIC`/`DYNAMIC`: a static array is re-declared once, not per call. */
    val isStatic: Boolean = true,
    /** `REF`: an alias for another array's storage (task 3.7). */
    val isReference: Boolean = false,
    /** `CHARADATA`: this array belongs to a character, not to the game. */
    val isCharaData: Boolean = false,
    /** `CONST`: set once at declaration, restructurable. */
    val isConst: Boolean = false,
    /** Emuera's `DefaultInt`: what [setDefault] restores. */
    defaultInts: LongArray? = null,
    /** Emuera's `DefaultStr`: what [setDefault] restores. */
    defaultStrings: Array<String?>? = null,
) {
    init {
        require(lengths.size in 1..MAX_DIMENSION) {
            "$name: a variable has 1 to $MAX_DIMENSION dimensions, not ${lengths.size}"
        }
        lengths.forEachIndexed { dimension, length ->
            require(length in 1..MAX_DIMENSION_LENGTH) {
                "$name: dimension ${dimension + 1} is $length, outside 1..$MAX_DIMENSION_LENGTH"
            }
        }
        val total = lengths.reduce(Int::times)
        require(total in 1..MAX_DIMENSION_LENGTH) {
            "$name: $total elements in total is outside 1..$MAX_DIMENSION_LENGTH"
        }
        require(!(isConst && lengths.size > 1)) { "$name: a const cannot be an array" }
        require(!(isCharaData && lengths.size > 2)) { "$name: a character variable is at most 3D" }
        require(defaultInts == null || defaultInts.size <= total) {
            "$name: ${defaultInts?.size} initial values for $total elements"
        }
        require(defaultStrings == null || defaultStrings.size <= total) {
            "$name: ${defaultStrings?.size} initial values for $total elements"
        }
        // Emuera reads initial values only from a plain 1D declaration: a
        // multidim, REF or CHARADATA declaration with `= values` is rejected at
        // parse time, and a CONST has to name every element.
        require(lengths.size == 1 && !isReference && !isCharaData || (defaultInts == null && defaultStrings == null)) {
            "$name: only a 1D variable can be given initial values"
        }
        if (isConst) {
            val given = defaultInts?.size ?: defaultStrings?.size ?: 0
            require(given == total) { "$name: a const must give all $total elements a value, not $given" }
        }
    }

    /** One length per dimension, copied so a later edit cannot change the array. */
    val lengths: IntArray = lengths.copyOf()

    /** How many dimensions the declaration used. */
    val dimension: Int get() = this.lengths.size

    /** Every element, flat — the storage's length. */
    val totalSize: Int = this.lengths.reduce(Int::times)

    private val declaredInts: LongArray? = defaultInts?.takeIf { it.isNotEmpty() }
    private val declaredStrings: Array<String?>? = defaultStrings?.takeIf { it.isNotEmpty() }

    /** The integer elements, empty when [isString]. */
    val data: LongArray = if (isString) LongArray(0) else LongArray(totalSize)

    /** The string elements, empty unless [isString]. */
    val strings: Array<String?> = if (isString) arrayOfNulls(totalSize) else emptyArray()

    /** The creation-order id the store gave this variable, also its save id. */
    var id: Int = -1

    /** The element [indices] address, row-major. */
    fun flatIndex(vararg indices: Long): Int {
        require(indices.size == lengths.size) {
            "$name: $dimension indices expected, ${indices.size} given"
        }
        var flat = 0
        for (dimension in lengths.indices) {
            val index = indices[dimension]
            if (index < 0 || index >= lengths[dimension]) {
                throw VmException("$name: index $index is outside dimension ${dimension + 1} (0..${lengths[dimension] - 1})")
            }
            flat = flat * lengths[dimension] + index.toInt()
        }
        return flat
    }

    /** How long one dimension is; Emuera's `GetLength(dimension)`. */
    fun length(dimension: Int): Int {
        require(dimension in lengths.indices) { "$name: no dimension ${dimension + 1}" }
        return lengths[dimension]
    }

    /** The length of a 1D variable; Emuera rejects anything else. */
    fun length(): Int {
        require(lengths.size == 1) { "$name: a ${lengths.size}D variable has no single length" }
        return lengths[0]
    }

    /** `ARR[i]` — an integer read. */
    fun get(vararg indices: Long): Long {
        require(!isString) { "$name: read as an integer, but it is a string variable" }
        return data[flatIndex(*indices)]
    }

    /** `ARRS[i]` — a string read; an unset element reads as empty. */
    fun getString(vararg indices: Long): String {
        require(isString) { "$name: read as a string, but it is an integer variable" }
        return strings[flatIndex(*indices)] ?: ""
    }

    /** `ARR[i] = n` — an integer write. */
    fun set(value: Long, vararg indices: Long) {
        require(!isString) { "$name: written as an integer, but it is a string variable" }
        data[flatIndex(*indices)] = value
    }

    /** `ARRS[i] = "x"` — a string write. */
    fun setString(value: String, vararg indices: Long) {
        require(isString) { "$name: written as a string, but it is an integer variable" }
        strings[flatIndex(*indices)] = value
    }

    /** Emuera's `SetDefault`: zero everything, then restore the declared values. */
    fun setDefault() {
        if (isString) {
            strings.fill(null)
            declaredStrings?.copyInto(strings)
        } else {
            data.fill(0L)
            declaredInts?.copyInto(data)
        }
    }

    companion object {
        /** Emuera's limit: a dimension is 1..1000000 elements. */
        const val MAX_DIMENSION_LENGTH = 1000000

        /** How many dimensions a `#DIM` may declare. */
        const val MAX_DIMENSION = 3
    }
}