package erajvm.vm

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
)

/**
 * Builds a [CompiledFunction] record by record — the side the ERB loader
 * (parser-loader change) drives when it compiles a function body.
 */
class FunctionBuilder(private val name: String) {
    private val pool = OperandPool()
    private val words = ArrayList<Int>()
    private val labels = HashMap<String, Int>()

    fun const(value: Any): Int = pool.add(Operand.Const(value))

    fun cell(index: Int): Int = pool.add(Operand.Cell(index))

    fun labelRef(name: String): Int = pool.add(Operand.LabelRef(name))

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

    fun build(): CompiledFunction = CompiledFunction(name, words.toIntArray(), pool, labels)
}