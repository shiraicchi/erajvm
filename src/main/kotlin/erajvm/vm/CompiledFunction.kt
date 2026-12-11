package erajvm.vm

import erajvm.vm.VariableCode

/**
 * One compiled function: its name, the flat instruction vector, the operand
 * pool the instructions index into, and its labels.
 *
 * [labels] maps a label name to the word offset its record starts at in
 * [instructions] (each record is `1 + operandCount` words — see [Codec]).
 *
 * Not a data class: [instructions] is an IntArray, and a generated data-class
 * `equals` would compare it by reference.
 */
class CompiledFunction(
    val name: String,
    val instructions: IntArray,
    val operands: OperandPool,
    val labels: Map<String, Int>,
    /** The declared header parameters (`@FOO, ARG, ARGS:1`); CALL binds its
     *  arguments from this (task 6.4). */
    val params: List<ParamSpec> = emptyList(),
)

/**
 * Builds a [CompiledFunction] record by record — the side the ERB loader
 * (parser-loader change) drives when it compiles a function body.
 */
class FunctionBuilder(private val name: String) {
    private val pool = OperandPool()
    private val words = ArrayList<Int>()
    private val labels = HashMap<String, Int>()
    private val params = mutableListOf<ParamSpec>()

    /** Records one declared header parameter (the VM binds CALL args from this). */
    fun param(spec: ParamSpec) {
        params.add(spec)
    }

    fun const(value: Any): Int = pool.add(Operand.Const(value))

    fun cell(index: Int): Int = pool.add(Operand.Cell(index))

    fun labelRef(name: String): Int = pool.add(Operand.LabelRef(name))

    /**
     * Adds a [Operand.VarRef] to the pool describing a variable read, and returns
     * its pool index. [charaCell] is the cell holding the character number (or
     * null); [indexCells] holds one cell per array index.
     */
    fun varRef(
        code: VariableCode,
        charaCell: Int? = null,
        scopeCell: Int? = null,
        vararg indexCells: Int,
    ): Int = pool.add(Operand.VarRef(code, charaCell, indexCells.toList(), scopeCell))

    /**
     * Adds an execution cell the builder owns — the loop caches (FOR's end and
     * step, task 2.9) and any other scratch a body needs — and returns its
     * index, so the pool's [OperandPool.cellCount] covers it.
     */
    fun newCell(): Int = pool.add(Operand.Cell(pool.cellCount))

    /** Labels the *next* record emitted; [CompiledFunction.labels] holds its word offset. */
    fun markLabel(name: String) {
        labels[name] = words.size
    }

    /** Appends [instr]'s record and returns the word offset it starts at. */
    fun emit(instr: Instruction): Int {
        val start = words.size
        words.addAll(Codec.encode(instr).asList())
        return start
    }

    fun build(): CompiledFunction =
        CompiledFunction(name, words.toIntArray(), pool, labels, params.toList())
}