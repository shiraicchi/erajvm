package erajvm.vm

/**
 * One activation of a [CompiledFunction] on the VM's call stack (task 4.1).
 *
 * [returnTarget] is the word offset in the *caller* frame the callee resumes
 * at on RETURN — the return address the CALL record leaves behind; it is null
 * for the frame the run started from. [localVars] are this frame's execution
 * cells (emuera-tty's `slots` vector) — temporaries only: CALL arguments are
 * bound into the callee's scoped ARG/ARGS/privates storage in the shared
 * [VariableStore] by `Vm.bindArguments` (Emuera's IntoFunction), not into
 * cells.
 *
 * Not a data class: [localVars] is an array, and a generated data-class
 * `equals` would compare it by reference.
 */
class CallFrame(
    val function: CompiledFunction,
    /** Word offset of the next record to run in this frame. */
    var ip: Int,
    val localVars: Array<Any?>,
    val returnTarget: Int?,
    /**
     * The cell in the *caller* frame the callee's return value is stored into when
     * this frame returns (task 4.4). Set by the CALL record before the callee runs,
     * read by RETURN / end-of-function when control comes back.
     */
    var returnTargetCell: Int? = null,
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
