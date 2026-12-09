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
    /** TRY regions open in this frame, innermost last (task 2.11). */
    val handlerStack: ArrayDeque<Handler> = ArrayDeque(),
)

/**
 * One protected region a TRY opened: where its handler begins and where it
 * ends. Emuera learns the same two offsets by rewriting the statements inside
 * a TRYC block (`ErbLoader`'s `JumpToEndCatch`); the region keeps them together
 * so a nested RETURN discards the region with its frame.
 */
class Handler(val body: Int, val end: Int)