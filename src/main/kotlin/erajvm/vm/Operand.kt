package erajvm.vm

/**
 * One operand-pool entry of a [CompiledFunction].
 *
 * The pool is where a function's constants, its execution cells and its label
 * references live; instructions index into it (design decision 2). The
 * expression parser (parser-loader change) will add its AST operands here —
 * the executor's [Vm] operand evaluation grows the matching branch then.
 */
sealed interface Operand {
    /** A literal. eraBasic ints are Long; strings are String. */
    data class Const(val value: Any) : Operand

    /**
     * A mutable execution slot of the running function — the VM's own
     * register file. Game variables (built-in, character, global, array) are
     * the variable system's storage and arrive with it (vm/variable-system).
     */
    data class Cell(val index: Int) : Operand

    /**
     * A control-flow label, resolved against [CompiledFunction.labels] when
     * control reaches the instruction that carries it.
     */
    data class LabelRef(val name: String) : Operand

    /**
     * A variable read: [code] plus an optional character-number cell
     * (character data only) and one cell per array index, all holding evaluated
     * `Long` values at runtime. Used by [Instruction.LoadVar] / [Instruction.StoreVar].
     */
    data class VarRef(
        val code: VariableCode,
        /** Cell holding the character number, or null when TARGET is implicit. */
        val charaCell: Int?,
        /** Cells holding the evaluated array indices, one per dimension. */
        val indexCells: List<Int> = emptyList(),
        /**
         * Cell holding the `VAR@FUNCNAME` scope operand (Emuera's `subId`), or
         * null when the reference carries none. Only function-scoped variables
         * (`LOCAL`, `LOCALS`, `ARG`, `ARGS`) take one.
         */
        val scopeCell: Int? = null,
    ) : Operand
}

/** The per-function operand pool backing a [CompiledFunction]. */
class OperandPool {
    private val operands = ArrayList<Operand>(8)

    /** How many execution cells the pool's [Operand.Cell]s address. */
    var cellCount: Int = 0
        private set

    fun add(operand: Operand): Int {
        if (operand is Operand.Cell && operand.index >= cellCount) cellCount = operand.index + 1
        operands.add(operand)
        return operands.size - 1
    }

    operator fun get(index: Int): Operand = operands[index]

    val size: Int get() = operands.size
}