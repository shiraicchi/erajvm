package erajvm.vm

import erajvm.vm.compiler.builtinDispatcher
import erajvm.vm.compiler.FunctionCode
import java.time.LocalDateTime
import kotlin.math.pow

/**
 * EraJVM's core VM: executes compiled eraBasic functions with Emuera.EM
 * semantics — instruction execution, the variable system, function calls,
 * SFMT RNG, regex caching, and the Emuera byte-compatible save format.
 *
 * Mirrors Emuera.EM's `Script/` namespace and emuera-tty's `vm/` module.
 */

/** A VM-level error — what TRY/CATCH will catch (task 2.11). */
open class VmException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

/**
 * The one error TRY/CATCH catches: the function a CALL named is missing, as
 * Emuera's `CALL_Instruction`/`GOTO_Instruction` treat it inside a TRYC block
 * (task 2.11). Everything else — a type mismatch, a truncated record — throws
 * out of a TRY region, exactly as Emuera's `ConvertArg` error does.
 */
class FunctionNotFoundException(message: String) : VmException(message)

/** Looks up the function a CALL names (task 2.6). */
fun interface FunctionTable {
    fun find(name: String): CompiledFunction?
}

/** Builds a [FunctionTable] over a fixed set of functions. */
fun functionTableOf(vararg functions: CompiledFunction): FunctionTable {
    val byName = HashMap<String, CompiledFunction>(functions.size * 2)
    for (function in functions) byName[function.name] = function
    return FunctionTable { byName[it] }
}

/** What kind of write a console call carries (task 2.12). */
enum class ConsoleWrite { PLAIN, BUTTON, HTML }

/**
 * The console frontend seam for PRINT, PRINTBUTTON and HTML_PRINT (task 2.12).
 *
 * Emuera writes every one of these onto the current console line
 * (`EmueraConsole.Print.cs`); the libGDX frontend that draws styled segments,
 * buttons and HTML tags is its own change, so this stays a seam here and the
 * arguments arrive already evaluated.
 */
fun interface ConsoleOutput {
    fun write(kind: ConsoleWrite, values: Array<Any>)
}

/** What kind of input the VM is waiting for (task 7.2). */
enum class VmInputType {
    LINE,      // INPUT — a line of text
    TIMED,     // TINPUT — a line of text with a timeout
    ONEKEY,    // ONEINPUT — a single key code
    MENU,      // MENUINPUT — a button id
    NUMBER,    // NUMINPUT — a number in a range
}

/** A VM-level input request — the frontend translates this into the concrete
 *  [erajvm.frontend.input_handler.InputRequest] subtype and hands it to
 *  [erajvm.frontend.InputManager]. */
data class VmInputRequest(
    val type: VmInputType,
    /** Prompt text shown to the user (LINE / TIMED). */
    val prompt: String = "",
    /** Time limit in seconds (TIMED). Negative = no timeout. */
    val timeoutSeconds: Float = -1f,
    /** Inclusive minimum (NUMBER). */
    val min: Long = Long.MIN_VALUE,
    /** Inclusive maximum (NUMBER). */
    val max: Long = Long.MAX_VALUE,
)

/**
 * The VM's input seam (task 7.2). The VM calls this when it reaches an input
 * instruction; the implementation blocks until the user provides input, then
 * returns the result. The frontend implementation delegates to [InputManager].
 */
fun interface InputProvider {
    /** Requests input and blocks until the result is available. */
    fun requestInput(request: VmInputRequest): Any?
}

/**
 * The save-format seam for SAVEDATA (task 2.13): Emuera writes its packet
 * through `VariableEvaluator.SaveTo`; the byte format itself is group 7's, so
 * this only names the one operation.
 */
fun interface SaveWrite {
    fun save(fileName: String, values: Array<Any>)
}

/**
 * The save-format seam for LOADDATA (task 2.13), Emuera's `LoadFrom`: returns
 * the packet the store holds for [SaveWrite.fileName], or null when it holds
 * none — which is what makes a LOADDATA fail in Emuera.
 */
fun interface SaveRead {
    fun load(fileName: String): Array<Any>?
}

/**
 * One VM run: the value the top-level function ended with, its execution
 * cells, and the value the newest RETURN handed to a caller.
 */
class Execution(
    val result: Any,
    val cells: Array<Any?>,
    /**
     * The value the most recent RETURN handed to a caller frame — the slot the
     * call expression of task 4.4 will read; null when no callee returned.
     */
    val lastReturnValue: Any? = null,
    /**
     * Set when a QUIT stopped the run (task 2.15): the script is over and the
     * system proc returns to the title, as Emuera's `Console.Quit()` does.
     */
    val quit: Boolean = false,
)

/**
 * The instruction-pointer loop and opcode dispatch (task 2.4).
 *
 * Execution walks a [CallFrame]'s [CompiledFunction.instructions] record by
 * record: each instruction pointer is a word offset, advanced by
 * `1 + operandCount`, and set by the branch opcodes (JUMP, IF, FOR, WHILE —
 * tasks 2.7–2.9). CALL pushes the callee's frame (task 2.6) and RETURN pops
 * this one (task 2.10), which is what resumes the caller: a single frame runs
 * at a time. Opcodes whose task has not landed yet fail loudly rather than
 * silently doing nothing.
 */
class Vm(
    private val functions: FunctionTable = FunctionTable { null },
    private val console: ConsoleOutput = ConsoleOutput { _, _ -> },
    internal val save: SaveWrite = SaveWrite { _, _ -> },
    internal val load: SaveRead = SaveRead { null },
    private val input: InputProvider = InputProvider { null },
    internal val store: VariableStore = VariableStore(),
    private val evaluator: VariableEvaluator = VariableEvaluator(store),
    private val maxCallStackDepth: Int = 1000,
) {
    /** The event scheduler: #PRI/#LATER/#SINGLE/#ONLY registrations (task 4.5). */
    val eventScheduler = EventScheduler()

    /** The executions produced by the most recent [triggerEvent], in run order (task 4.6). */
    val lastEventExecutions = mutableListOf<Execution>()
    /**
     * Registers [function] as an event handler for [functionName], so that
     * [triggerEvent] runs it with the EventScheduler's priority/single/only
     * semantics (task 4.6). The handler executes [function] through this VM and
     * records its [Execution] in [lastEventExecutions].
     */
    fun registerEvent(
        functionName: String,
        triggerId: Any? = functionName,
        priority: Int = EventScheduler.NORMAL,
        single: Boolean = false,
        only: Boolean = false,
        function: CompiledFunction,
    ) {
        eventScheduler.register(functionName, triggerId, priority, single, only) {
            lastEventExecutions += executeWithCells(function, emptyArray())
        }
    }

    /** Triggers every event handler registered for [functionName] (task 4.6). */
    fun triggerEvent(functionName: String) {
        eventScheduler.trigger(functionName)
    }

    /**
     * Runs [function] to its end and returns the value it ended with.
     *
     * Binding [args] to the callee's local variables is task 4.3's; the cells
     * the arguments land in are the callee's leading execution cells.
     */
    fun execute(function: CompiledFunction, args: Array<Any>): Any =
        executeWithCells(function, args).result

    /**
     * [execute] with the execution cells left visible afterwards — for the unit
     * tests and, later, the debugger, until the variable system (3.x) and
     * PRINT (2.12) give scripts a way to observe their own state.
     */
    internal fun executeWithCells(function: CompiledFunction, args: Array<Any>): Execution {
        if (args.isNotEmpty()) bindArguments(function, args, function.name)
        var frame = newFrame(function, returnTarget = null)
        val topFrame = frame
        val stack = ArrayDeque<CallFrame>()
        var lastReturnValue: Any? = null
        while (true) {
            val words = frame.function.instructions
            val pool = frame.function.operands
            val functionName = frame.function.name
            val cells = frame.localVars
            if (frame.ip >= words.size) {
                // A function that runs off its end: emuera-tty's `Instr::End`,
                // which is a RETURN with no value. Whichever way a frame ends,
                // the caller resumes at the return address the CALL left.
                if (stack.isEmpty()) {
                    return Execution(END_OF_FUNCTION_RESULT, cells, lastReturnValue)
                }
                val caller = stack.removeLast()
                caller.ip = frame.returnTarget ?: caller.ip
                // A function that runs off its end is an implicit RETURN 0 (task 2.10),
                // so propagate that into the caller's CALL target cell too (task 4.4).
                lastReturnValue = RETURNED_NOTHING
                caller.returnTargetCell?.let { caller.localVars[it] = RETURNED_NOTHING }
                caller.returnTargetCell = null
                frame = caller
                continue
            }
            val recordLength = 1 + (words[frame.ip] and Codec.OPERAND_COUNT_MASK)
            if (frame.ip + recordLength > words.size) {
                throw VmException("$functionName: truncated instruction record at ${frame.ip}")
            }
            try {
                when (val instr = Codec.decode(words, frame.ip)) {
                    is Instruction.Assign -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        cells[target] = evalOperand(pool, instr.expr, cells, functionName)
                        frame.ip += recordLength
                    }

                    is Instruction.Jump -> frame.ip = labelOffset(frame, instr.label)

                    is Instruction.If ->
                        frame.ip = if (truthy(evalOperand(pool, instr.condition, cells, functionName))) {
                            frame.ip + recordLength
                        } else {
                            labelOffset(frame, instr.elseLabel)
                        }

                    is Instruction.While ->
                        frame.ip = if (truthy(evalOperand(pool, instr.condition, cells, functionName))) {
                            frame.ip + recordLength
                        } else {
                            labelOffset(frame, instr.exitLabel)
                        }

                    is Instruction.For -> {
                        // Emuera's `REPEAT_Instruction`: the counter starts at
                        // start, and end and step are evaluated here once — hence
                        // the cache cells the NEXT reads.
                        val counter = cellIndex(pool, instr.counter, functionName)
                        val endCell = cellIndex(pool, instr.endCell, functionName)
                        val stepCell = cellIndex(pool, instr.stepCell, functionName)
                        val step =
                            intValue(evalOperand(pool, instr.step, cells, functionName), "$functionName: FOR step")
                        val start =
                            intValue(evalOperand(pool, instr.start, cells, functionName), "$functionName: FOR start")
                        cells[counter] = start
                        cells[endCell] =
                            intValue(evalOperand(pool, instr.end, cells, functionName), "$functionName: FOR end")
                        cells[stepCell] = step
                        frame.ip = if (forCondition(start, cells[endCell] as Long, step)) {
                            frame.ip + recordLength
                        } else {
                            labelOffset(frame, instr.exitLabel)
                        }
                    }

                    is Instruction.Next -> {
                        // Emuera's `REND_Instruction`: the counter steps, and the
                        // loop runs again while it is still in range.
                        val counterIndex = cellIndex(pool, instr.counter, functionName)
                        val counter = cells[counterIndex] as? Long
                        if (counter == null) {
                            // The loop never ran its body, so control cannot be
                            // here; Emuera leaves the loop in that case as well.
                            frame.ip += recordLength
                        } else {
                            val endCell = cellIndex(pool, instr.endCell, functionName)
                            val stepCell = cellIndex(pool, instr.stepCell, functionName)
                            val end = cells[endCell] as? Long
                            val step = cells[stepCell] as? Long
                            if (end == null || step == null) {
                                throw VmException("$functionName: NEXT outside FOR")
                            }
                            val next = counter + step
                            cells[counterIndex] = next
                            frame.ip = if (forCondition(next, end, step)) {
                                labelOffset(frame, instr.bodyLabel)
                            } else {
                                frame.ip + recordLength
                            }
                        }
                    }

                    is Instruction.Call -> {
                        val name = evalOperand(pool, instr.functionName, cells, functionName)
                        val calleeName = name as? String
                            ?: throw VmException("$functionName: CALL name must be a string, not $name")
                        val callee = functions.find(calleeName)
                            ?: throw FunctionNotFoundException("function @$calleeName not found")
                        val argValues = Array(instr.args.size) {
                            evalOperand(pool, instr.args[it], cells, functionName)
                        }
                        // Remember where the callee's return value goes in this frame
                        // once control comes back (task 4.4).
                        frame.returnTargetCell = cellIndex(pool, instr.target, functionName)
                        // Enforce the max call stack depth: pushing this frame would
                        // make stack.size + 2 active frames, which exceeds the limit
                        // exactly when stack.size + 1 >= maxCallStackDepth.
                        if (stack.size + 1 >= maxCallStackDepth) {
                            throw StackOverflowError("call stack depth $maxCallStackDepth exceeded")
                        }
                        stack.addLast(frame)
                        bindArguments(callee, argValues, functionName)
                        frame = newFrame(callee, returnTarget = frame.ip + recordLength)
                    }

                    is Instruction.Return -> {
                        val value = instr.value?.let { evalOperand(pool, it, cells, functionName) }
                        val returned = frame
                        if (stack.isEmpty()) {
                            return Execution(value ?: RETURNED_NOTHING, cells, lastReturnValue)
                        }
                        frame = stack.removeLast()
                        frame.ip = returned.returnTarget ?: frame.ip
                        lastReturnValue = value
                        // Propagate the return value into the caller's CALL target cell
                        // (task 4.4 — RETURN value propagation to the expression stack).
                        frame.returnTargetCell?.let { frame.localVars[it] = value }
                        frame.returnTargetCell = null
                    }

                    is Instruction.Try -> {
                        // Emuera's `ErbLoader` tells the TRYC statement where
                        // the CATCH is and the CATCH where the ENDCATCH is;
                        // this record opens the region, holding both.
                        frame.handlerStack.addLast(
                            Handler(
                                labelOffset(frame, instr.catchLabel),
                                labelOffset(frame, instr.endLabel),
                            ),
                        )
                        frame.ip += recordLength
                    }

                    is Instruction.Catch -> {
                        // Reached sequentially: the region completed with no
                        // error, so the handler is dropped and skipped, as
                        // Emuera's `CATCH_Instruction` jumps to the ENDCATCH.
                        val handler = frame.handlerStack.removeLastOrNull()
                        frame.ip = handler?.end ?: (frame.ip + recordLength)
                    }

                    is Instruction.Print -> {
                        console.write(
                            ConsoleWrite.PLAIN,
                            Array(instr.args.size) { evalOperand(pool, instr.args[it], cells, functionName) },
                        )
                        frame.ip += recordLength
                    }

                    is Instruction.PrintButton -> {
                        console.write(
                            ConsoleWrite.BUTTON,
                            arrayOf(
                                evalOperand(pool, instr.label, cells, functionName),
                                evalOperand(pool, instr.value, cells, functionName),
                            ),
                        )
                        frame.ip += recordLength
                    }

                    is Instruction.HtmlPrint -> {
                        console.write(
                            ConsoleWrite.HTML,
                            arrayOf(evalOperand(pool, instr.text, cells, functionName)),
                        )
                        frame.ip += recordLength
                    }

                    is Instruction.Input -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        val prompt = evalOperand(pool, instr.prompt, cells, functionName) as? String ?: ""
                        val result = input.requestInput(VmInputRequest(VmInputType.LINE, prompt = prompt))
                        cells[target] = result
                        frame.ip += recordLength
                    }

                    is Instruction.TInput -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        val prompt = evalOperand(pool, instr.prompt, cells, functionName) as? String ?: ""
                        val timeout = evalOperand(pool, instr.timeout, cells, functionName)
                        val timeoutSeconds = when (timeout) {
                            is Number -> timeout.toFloat()
                            else -> -1f
                        }
                        val result = input.requestInput(VmInputRequest(VmInputType.TIMED, prompt = prompt, timeoutSeconds = timeoutSeconds))
                        cells[target] = result
                        frame.ip += recordLength
                    }

                    is Instruction.OneInput -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        val result = input.requestInput(VmInputRequest(VmInputType.ONEKEY))
                        cells[target] = result
                        frame.ip += recordLength
                    }

                    is Instruction.MenuInput -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        val result = input.requestInput(VmInputRequest(VmInputType.MENU))
                        cells[target] = result
                        frame.ip += recordLength
                    }

                    is Instruction.NumInput -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        val min = evalOperand(pool, instr.min, cells, functionName)
                        val max = evalOperand(pool, instr.max, cells, functionName)
                        val minLong = when (min) { is Number -> min.toLong() else -> Long.MIN_VALUE }
                        val maxLong = when (max) { is Number -> max.toLong() else -> Long.MAX_VALUE }
                        val result = input.requestInput(VmInputRequest(VmInputType.NUMBER, min = minLong, max = maxLong))
                        cells[target] = result
                        frame.ip += recordLength
                    }

                    is Instruction.SaveData -> {
                        val fileName = stringValue(
                            evalOperand(pool, instr.fileName, cells, functionName),
                            "$functionName: SAVEDATA file name",
                        )
                        val values = Array(instr.values.size) {
                            evalOperand(pool, instr.values[it], cells, functionName)
                        }
                        save.save(fileName, values)
                        frame.ip += recordLength
                    }

                    is Instruction.LoadData -> {
                        val fileName = stringValue(
                            evalOperand(pool, instr.fileName, cells, functionName),
                            "$functionName: LOADDATA file name",
                        )
                        val values = load.load(fileName)
                            ?: throw VmException("$functionName: no saved data in $fileName")
                        val target = cellIndex(pool, instr.target, functionName)
                        cells[target] = values.firstOrNull() ?: UNSET_CELL_VALUE
                        frame.ip += recordLength
                    }

                    is Instruction.GetTime -> {
                        // Emuera packs YYYYMMDDHHMMSSmmm into one long and
                        // leaves RESULT:0/RESULTS:0 as well; the formatted half
                        // lands with the variable system (3.x).
                        val now = LocalDateTime.now()
                        var packed = now.year * 100L + now.monthValue
                        packed = packed * 100 + now.dayOfMonth
                        packed = packed * 100 + now.hour
                        packed = packed * 100 + now.minute
                        packed = packed * 100 + now.second
                        packed = packed * 1000 + now.nano / 1_000_000
                        cells[cellIndex(pool, instr.target, functionName)] = packed
                        frame.ip += recordLength
                    }

                    is Instruction.Quit -> {
                        // Emuera's `Console.Quit()`: the script stops where it
                        // stands and the system proc goes back to the title.
                        return Execution(END_OF_FUNCTION_RESULT, topFrame.localVars, lastReturnValue, quit = true)
                    }

                    is Instruction.CharaAdd -> {
                        // Emuera's `ADDCHARA_Instruction`: adds a character and
                        // hands the new character number to the target cell.
                        val target = cellIndex(pool, instr.args[0], functionName)
                        val templateNo =
                            intValue(evalOperand(pool, instr.args[1], cells, functionName), "$functionName: CHARA_ADD template")
                        cells[target] = evaluator.addChara(templateNo)
                        frame.ip += recordLength
                    }

                    is Instruction.CharaDel -> {
                        // Emuera's `DELCHARA_Instruction`: removes the character
                        // at the given number.
                        val charaNo =
                            intValue(evalOperand(pool, instr.args[0], cells, functionName), "$functionName: CHARA_DEL number")
                        evaluator.delChara(charaNo)
                        frame.ip += recordLength
                    }

                    // ---- Expression operators (section 4) ----

                    is Instruction.Add -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        cells[target] = addValues(
                            evalOperand(pool, instr.left, cells, functionName),
                            evalOperand(pool, instr.right, cells, functionName),
                        )
                        frame.ip += recordLength
                    }

                    is Instruction.Sub -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        cells[target] =
                            intValue(evalOperand(pool, instr.left, cells, functionName), "$functionName: SUB left") -
                            intValue(evalOperand(pool, instr.right, cells, functionName), "$functionName: SUB right")
                        frame.ip += recordLength
                    }

                    is Instruction.Mul -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        cells[target] =
                            intValue(evalOperand(pool, instr.left, cells, functionName), "$functionName: MUL left") *
                            intValue(evalOperand(pool, instr.right, cells, functionName), "$functionName: MUL right")
                        frame.ip += recordLength
                    }

                    is Instruction.Div -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        val a = intValue(evalOperand(pool, instr.left, cells, functionName), "$functionName: DIV left")
                        val b = intValue(evalOperand(pool, instr.right, cells, functionName), "$functionName: DIV right")
                        if (b == 0L) throw VmException("$functionName: division by zero")
                        cells[target] = a / b
                        frame.ip += recordLength
                    }

                    is Instruction.Mod -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        val a = intValue(evalOperand(pool, instr.left, cells, functionName), "$functionName: MOD left")
                        val b = intValue(evalOperand(pool, instr.right, cells, functionName), "$functionName: MOD right")
                        if (b == 0L) throw VmException("$functionName: remainder by zero")
                        cells[target] = a % b
                        frame.ip += recordLength
                    }

                    is Instruction.Pow -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        val a = intValue(evalOperand(pool, instr.left, cells, functionName), "$functionName: POW left")
                        val b = intValue(evalOperand(pool, instr.right, cells, functionName), "$functionName: POW right")
                        cells[target] = a.toDouble().pow(b.toDouble()).toLong()
                        frame.ip += recordLength
                    }

                    is Instruction.Eq -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        cells[target] = if (compareValues(
                            evalOperand(pool, instr.left, cells, functionName),
                            evalOperand(pool, instr.right, cells, functionName),
                        ) == 0) 1L else 0L
                        frame.ip += recordLength
                    }

                    is Instruction.Ne -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        cells[target] = if (compareValues(
                            evalOperand(pool, instr.left, cells, functionName),
                            evalOperand(pool, instr.right, cells, functionName),
                        ) != 0) 1L else 0L
                        frame.ip += recordLength
                    }

                    is Instruction.Lt -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        cells[target] = if (compareValues(
                            evalOperand(pool, instr.left, cells, functionName),
                            evalOperand(pool, instr.right, cells, functionName),
                        ) < 0) 1L else 0L
                        frame.ip += recordLength
                    }

                    is Instruction.Gt -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        cells[target] = if (compareValues(
                            evalOperand(pool, instr.left, cells, functionName),
                            evalOperand(pool, instr.right, cells, functionName),
                        ) > 0) 1L else 0L
                        frame.ip += recordLength
                    }

                    is Instruction.Le -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        cells[target] = if (compareValues(
                            evalOperand(pool, instr.left, cells, functionName),
                            evalOperand(pool, instr.right, cells, functionName),
                        ) <= 0) 1L else 0L
                        frame.ip += recordLength
                    }

                    is Instruction.Ge -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        cells[target] = if (compareValues(
                            evalOperand(pool, instr.left, cells, functionName),
                            evalOperand(pool, instr.right, cells, functionName),
                        ) >= 0) 1L else 0L
                        frame.ip += recordLength
                    }

                    is Instruction.Band -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        cells[target] =
                            intValue(evalOperand(pool, instr.left, cells, functionName), "$functionName: BAND left") and
                            intValue(evalOperand(pool, instr.right, cells, functionName), "$functionName: BAND right")
                        frame.ip += recordLength
                    }

                    is Instruction.Bor -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        cells[target] =
                            intValue(evalOperand(pool, instr.left, cells, functionName), "$functionName: BOR left") or
                            intValue(evalOperand(pool, instr.right, cells, functionName), "$functionName: BOR right")
                        frame.ip += recordLength
                    }

                    is Instruction.Bxor -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        cells[target] =
                            intValue(evalOperand(pool, instr.left, cells, functionName), "$functionName: BXOR left") xor
                            intValue(evalOperand(pool, instr.right, cells, functionName), "$functionName: BXOR right")
                        frame.ip += recordLength
                    }

                    is Instruction.Lsh -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        val a = intValue(evalOperand(pool, instr.left, cells, functionName), "$functionName: LSH left")
                        val b = intValue(evalOperand(pool, instr.right, cells, functionName), "$functionName: LSH right")
                        cells[target] = a.shl(b.toInt())
                        frame.ip += recordLength
                    }

                    is Instruction.Rsh -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        val a = intValue(evalOperand(pool, instr.left, cells, functionName), "$functionName: RSH left")
                        val b = intValue(evalOperand(pool, instr.right, cells, functionName), "$functionName: RSH right")
                        cells[target] = a.shr(b.toInt())
                        frame.ip += recordLength
                    }

                    is Instruction.Neg -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        cells[target] = -intValue(evalOperand(pool, instr.operand, cells, functionName), "$functionName: NEG")
                        frame.ip += recordLength
                    }

                    is Instruction.Not -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        cells[target] = if (truthy(evalOperand(pool, instr.operand, cells, functionName))) 0L else 1L
                        frame.ip += recordLength
                    }

                    is Instruction.Bnot -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        cells[target] = intValue(evalOperand(pool, instr.operand, cells, functionName), "$functionName: BNOT").inv()
                        frame.ip += recordLength
                    }

                    is Instruction.LoadVar -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        val operand = pool[instr.varRef]
                        val vref = if (operand is Operand.VarRef) operand
                            else throw VmException("$functionName: LoadVar operand is a ${operand::class.simpleName}, not a variable")
                        cells[target] = readVariable(vref, cells, functionName)
                        frame.ip += recordLength
                    }

                    is Instruction.StoreVar -> {
                        val operand = pool[instr.varRef]
                        val vref = if (operand is Operand.VarRef) operand
                            else throw VmException("$functionName: StoreVar operand is a ${operand::class.simpleName}, not a variable")
                        val value = evalOperand(pool, instr.value, cells, functionName)
                        writeVariable(vref, value, cells, functionName)
                        frame.ip += recordLength
                    }

                    is Instruction.CallBuiltin -> {
                        val target = cellIndex(pool, instr.target, functionName)
                        val codeOperand = pool[instr.functionCode]
                        val fc = (codeOperand as? Operand.Const)?.value as? FunctionCode
                            ?: throw VmException("$functionName: CALL_BUILTIN operand is not a function code")
                        val argValues = Array(instr.args.size) {
                            evalOperand(pool, instr.args[it], cells, functionName)
                        }
                        cells[target] = builtinDispatcher.dispatch(fc, argValues.toList())
                        frame.ip += recordLength
                    }

                    else -> throw VmException("$functionName: ${instr.opcode.name} is not implemented yet")
                }
            } catch (notFound: FunctionNotFoundException) {
                // A missing function inside a TRY region hands control to that
                // region's handler, as Emuera does for a failed TRYC call.
                val handler = frame.handlerStack.removeLastOrNull()
                    ?: throw notFound
                frame.ip = handler.body
            } catch (failed: FunctionCompileException) {
                // A function that fails to compile surfaces here on first call
                // and on every retry (design decision 8) — catchable like a
                // missing function.
                val handler = frame.handlerStack.removeLastOrNull()
                    ?: throw failed
                frame.ip = handler.body
            }
        }
    }

    private fun newFrame(function: CompiledFunction, returnTarget: Int?): CallFrame {
        val cells = arrayOfNulls<Any>(function.operands.cellCount)
        // Arguments do not occupy cells: they are bound into the callee's
        // scoped ARG/ARGS/privates storage by [bindArguments] (Emuera's
        // IntoFunction). Cells are temporaries only.
        return CallFrame(function, 0, cells, returnTarget)
    }

    /**
     * Emuera's IntoFunction (`Process.State.cs:491-500`): evaluated CALL args
     * are written into the callee's own ARG/ARGS instances, keyed
     * `ARG@FUNCNAME` in the shared store. Declared positions bind per the
     * header (strings → ARGS, numbers → ARG); positions past the header bind
     * by runtime type to ARG:i / ARGS:i; omitted declared positions take their
     * header default.
     */
    private fun bindArguments(callee: CompiledFunction, args: Array<Any>, callerName: String) {
        fun setSlot(code: VariableCode, index: Int, value: Any, where: String) {
            val ref = VariableRef(code, scope = callee.name)
            if (code.isString) {
                val text = value as? String
                    ?: throw VmException("$callerName: argument for $where is ${value::class.simpleName}, but ${callee.name} declares a string parameter")
                evaluator.setString(ref, text, index.toLong())
            } else {
                evaluator.setInt(ref, intValue(value, "$callerName: argument for $where"), index.toLong())
            }
        }
        for (i in args.indices) {
            val value = args[i]
            val spec = callee.params.getOrNull(i)
            when {
                spec != null && spec.isPrivate -> bindPrivateArgument(callee, spec, value, callerName)
                spec != null -> setSlot(
                    if (spec.variable == "ARGS") VariableCode.ARGS else VariableCode.ARG,
                    spec.index, value, "@${callee.name} parameter ${i + 1}",
                )
                else -> setSlot(
                    if (value is String) VariableCode.ARGS else VariableCode.ARG,
                    i, value, "${i + 1}",
                )
            }
        }
        // Omitted declared positions take their header default, as Emuera's
        // ConvertArg substitutes `func.Def[i]`.
        for (i in args.size until callee.params.size) {
            val spec = callee.params[i]
            val def = spec.defaultValue ?: continue
            when {
                spec.isPrivate -> bindPrivateArgument(callee, spec, def, callerName)
                else -> setSlot(
                    if (spec.variable == "ARGS") VariableCode.ARGS else VariableCode.ARG,
                    spec.index, def, "@${callee.name} parameter ${i + 1}",
                )
            }
        }
    }

    /** Writes one CALL argument into a paren-header private's per-function storage. */
    private fun bindPrivateArgument(callee: CompiledFunction, spec: ParamSpec, value: Any, callerName: String) {
        val composite = "${spec.variable.uppercase()}@${callee.name.uppercase()}"
        val array = store.arrays.values.firstOrNull { it.name == composite }
            ?: throw VmException("$callerName: @${callee.name} has no private ${spec.variable}")
        val where = "@${callee.name} parameter ${spec.variable}"
        if (array.isString) {
            val text = value as? String
                ?: throw VmException("$callerName: argument for $where is ${value::class.simpleName}, but ${spec.variable} is a string variable")
            array.setString(text, spec.index.toLong())
        } else {
            array.set(intValue(value, "$callerName: argument for $where"), spec.index.toLong())
        }
    }

    private fun cellIndex(pool: OperandPool, index: Int, functionName: String): Int {
        val operand = pool[index]
        if (operand is Operand.Cell) return operand.index
        throw VmException("$functionName: assignment target is a ${operand::class.simpleName}, not a cell")
    }

    private fun evalOperand(pool: OperandPool, index: Int, cells: Array<Any?>, functionName: String): Any =
        when (val operand = pool[index]) {
            is Operand.Const -> operand.value
            is Operand.Cell -> cells[operand.index] ?: UNSET_CELL_VALUE
            is Operand.LabelRef ->
                throw VmException("$functionName: label '${operand.name}' is not a value")
            is Operand.VarRef ->
                throw VmException("$functionName: variable is not a value; use LoadVar to read it")
        }

    private fun stringValue(value: Any?, where: String): String = value as? String
        ?: throw VmException("$where: expected a string, not $value")

    private fun labelOffset(frame: CallFrame, operandIndex: Int): Int {
        val operand = frame.function.operands[operandIndex]
        val labelName = (operand as? Operand.LabelRef)?.name
            ?: throw VmException("${frame.function.name}: operand $operandIndex is not a label")
        return frame.function.labels[labelName]
            ?: throw VmException("${frame.function.name}: unresolved label $labelName")
    }

    /** eraBasic's truth test: an int holds unless 0; a string holds unless empty. */
    private fun truthy(value: Any?): Boolean = when (value) {
        null -> false
        is Long -> value != 0L
        is Int -> value != 0
        is String -> value.isNotEmpty()
        else -> throw VmException("expected an int or string condition, not $value")
    }

    private fun intValue(value: Any?, where: String): Long = when (value) {
        is Long -> value
        is Int -> value.toLong()
        else -> throw VmException("$where: expected an int, not $value")
    }

    /** `+` : numeric add when both operands are numbers, string concat otherwise. */
    private fun addValues(a: Any?, b: Any?): Any =
        if (a is Number && b is Number) a.toLong() + b.toLong()
        else (a?.toString() ?: "") + (b?.toString() ?: "")

    /** Compares two values numerically when both are numbers, as strings otherwise. */
    private fun compareValues(a: Any?, b: Any?): Int =
        if (a is Number && b is Number) a.toLong().compareTo(b.toLong())
        else (a ?: "").toString().compareTo((b ?: "").toString())

    /** Reads the variable [operand] describes, evaluating its chara/index cells. */
    private fun readVariable(operand: Operand.VarRef, cells: Array<Any?>, functionName: String): Any {
        val chara = operand.charaCell?.let {
            intValue(cells[it] ?: UNSET_CELL_VALUE, "$functionName: character index").toInt()
        }
        val scope = operand.scopeCell?.let { cells[it] as? String }
        val indices = operand.indexCells.map {
            intValue(cells[it] ?: UNSET_CELL_VALUE, "$functionName: array index")
        }.toLongArray()
        return if (operand.code.isString) {
            evaluator.getString(VariableRef(operand.code, chara, scope = scope), *indices)
        } else {
            evaluator.getInt(VariableRef(operand.code, chara, scope = scope), *indices)
        }
    }

    /** Writes [value] to the variable [operand] describes. */
    private fun writeVariable(operand: Operand.VarRef, value: Any, cells: Array<Any?>, functionName: String) {
        val chara = operand.charaCell?.let {
            intValue(cells[it] ?: UNSET_CELL_VALUE, "$functionName: character index").toInt()
        }
        val scope = operand.scopeCell?.let { cells[it] as? String }
        val indices = operand.indexCells.map {
            intValue(cells[it] ?: UNSET_CELL_VALUE, "$functionName: array index")
        }.toLongArray()
        val ref = VariableRef(operand.code, chara, scope = scope)
        if (operand.code.isString) {
            evaluator.setString(ref, value as String, *indices)
        } else {
            evaluator.setInt(ref, intValue(value, "$functionName: StoreVar value"), *indices)
        }
    }

    /**
     * Emuera's loop range test (`REPEAT_Instruction`): the end is exclusive,
     * and a zero step never enters the body.
     */
    private fun forCondition(counter: Long, end: Long, step: Long): Boolean = when {
        step > 0 -> counter < end
        step < 0 -> counter > end
        else -> false
    }

    companion object {
        /**
         * What a function that never RETURNed ends with: emuera-tty's
         * `Instr::End` is `RETURN 0` outside a #FUNCTION.
         */
        val END_OF_FUNCTION_RESULT: Any = 0L

        /**
         * What a RETURN that carried no value ends with — also 0, as in
         * emuera-tty's `Instr::Return` with no operands.
         */
        val RETURNED_NOTHING: Any = 0L

        /**
         * An execution cell nothing ever wrote. eraBasic's unset numeric
         * variables read as 0; typed defaults (and unset strings) arrive with
         * the variable system.
         */
        val UNSET_CELL_VALUE: Any = 0L
    }
}