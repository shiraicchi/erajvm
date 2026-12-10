package erajvm.parser.erhloader

/** One macro defined with `#DEFINE NAME VALUE` in an `.ERH` file. */
data class ErhMacro(
    val name: String,
    val value: String,
)

/** One user-defined array declared with `#DIM` / `#DIMS` in an `.ERH` file. */
data class ErhVariable(
    val name: String,
    val isString: Boolean,
    val dimension: Int,
    val sizes: IntArray,
    val arrayId: Int,
)

/** Raw data from a `.ERD` include: array name -> (index, value) pairs. */
data class ErdEntry(val index: Int, val value: String)

/** Result of loading `.ERH` (and `.ERD`) header files. */
data class ErhData(
    /** Macros in definition order (LinkedHashMap preserves insertion order). */
    val macros: LinkedHashMap<String, ErhMacro>,
    /** User-defined variables in declaration order. */
    val variables: LinkedHashMap<String, ErhVariable>,
    /** Array IDs assigned by creation order: variable name -> ID. */
    val arrayIds: Map<String, Int>,
    /** `.ERD` data merged into the same maps: array name -> entries. */
    val erdData: LinkedHashMap<String, List<ErdEntry>>,
    val errors: List<String>,
)
