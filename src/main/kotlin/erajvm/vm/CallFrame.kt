package erajvm.vm

/**
 * One activation of a [CompiledFunction] on the VM's call stack (task 4.1).
 *
 * [returnTarget] is the word offset in the *caller* frame the callee resumes
 * at on RETURN — the return address the CALL record leaves behind; it is null
 * for the frame the run started from. [localVars] are this frame's execution
 * cells (emuera-tty's `slots` vector), and [args] holds the argument values
 * bound into its first cells (task 4.3).
 *
 * Not a data class: [localVars] and [args] are arrays, and a generated
 * data-class `equals` would compare them by reference.
 */
class CallFrame(
    val function: CompiledFunction,
    /** Word offset of the next record to run in this frame. */
    var ip: Int,
    val localVars: Array<Any?>,
    val returnTarget: Int?,
    val args: Array<Any>,
    /**
     * The cell in the *caller* frame the callee's return value is stored into when
     * this frame returns (task 4.4). Set by the CALL record before the callee runs,
     * read by RETURN / end-of-function when control comes back.
     */
    var returnTargetCell: Int? = null,
    /** TRY regions open in this frame, innermost last (task 2.11). */
    val handlerStack: ArrayDeque<Handler> = ArrayDeque(),
) {
    /**
     * Resolves a frame-local variable ([ARG]/[LOCAL] family) to the cell index it
     * occupies in this frame's [localVars], or `null` when [ref] isn't one of
     * those variables or its index is out of range.
     *
     * Convention: `ARG_1..ARG_n` occupy cells `0..n` (the arguments bound in
     * [newFrame]) and `LOCAL_1..` occupy the cells right after them. Every frame
     * owns its own [localVars], so `LOCAL_` is isolated per call — including
     * across recursion (task 4.3).
     */
    fun cellIndexForVariable(ref: VariableRef): Int? {
        val index = ref.indexStrings.firstOrNull()?.toIntOrNull() ?: return null
        return when (ref.code) {
            VariableCode.ARG -> if (index in 1..args.size) index - 1 else null
            VariableCode.LOCAL -> {
                val cell = args.size + index - 1
                if (index >= 1 && cell < localVars.size) cell else null
            }
            else -> null
        }
    }
}

/**
 * One protected region a TRY opened: where its handler begins and where it
 * ends. Emuera learns the same two offsets by rewriting the statements inside
 * a TRYC block (`ErbLoader`'s `JumpToEndCatch`); the region keeps them together
 * so a nested RETURN discards the region with its frame.
 */
class Handler(val body: Int, val end: Int)