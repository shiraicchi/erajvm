package erajvm.vm

/**
 * VM opcodes.
 *
 * One per instruction kind: Emuera implements each as an `*_Instruction` class
 * in `Script/Statements/Instraction.Child.cs`, emuera-tty as an `Instr` variant
 * in `ast.rs`. The ordinal only numbers the flat instruction vector — nothing
 * that crosses into a save file — so it stays EraJVM-internal.
 */
enum class Opcode {
    ASSIGN,
    CALL,
    JUMP,
    IF,
    FOR,
    /**
     * NEXT — eraBASIC's FOR/NEXT pair: Emuera folds the increment, the range
     * test and the jump back into `NEXT` (`REND_Instruction`), as does
     * emuera-tty's `Instr::ForNext`, so the pair needs its own opcode.
     */
    NEXT,
    WHILE,
    RETURN,
    TRY,
    CATCH,
    PRINT,
    PRINTBUTTON,
    HTML_PRINT,
    SAVEDATA,
    LOADDATA,
    GETTIME,
    QUIT,
    CHARA_ADD,
    CHARA_DEL,
    /**
     * INPUT target, prompt — line input into [target] (task 7.2).
     */
    INPUT,
    /**
     * TINPUT target, prompt, timeout — timed line input (task 7.2).
     */
    TINPUT,
    /**
     * ONEINPUT target — one-key input (task 7.2).
     */
    ONEINPUT,
    /**
     * MENUINPUT target — menu/button input (task 7.2).
     */
    MENUINPUT,
    /**
     * NUMINPUT target, min, max — numeric input (task 7.2).
     */
    NUMINPUT,
}

/**
 * One decoded instruction, with its operands as indices into the owning
 * function's [OperandPool] (design decision 2: the executor pattern-matches on
 * these). Which opcode does what is filled in task by task; an opcode the VM
 * does not handle yet fails loudly in [Vm.executeWithCells].
 */
sealed class Instruction {
    abstract val opcode: Opcode

    /** ASSIGN target, expr — Emuera's `SET_Instruction` (task 2.5). */
    class Assign(val target: Int, val expr: Int) : Instruction() {
        override val opcode = Opcode.ASSIGN
    }

    /**
     * CALL name, target, args… — Emuera's `CALLF_Instruction` (task 2.6). [target]
     * is the caller cell the return value is stored into when the callee returns
     * (task 4.4 — RETURN value propagation to the caller's expression stack).
     */
    class Call(val functionName: Int, val target: Int, val args: IntArray) : Instruction() {
        override val opcode = Opcode.CALL
    }

    /** JUMP label — Emuera's `JUMP_Instruction`, unconditional (task 2.7). */
    class Jump(val label: Int) : Instruction() {
        override val opcode = Opcode.JUMP
    }

    /**
     * IF condition, elseLabel — falls through when the condition holds and
     * jumps to elseLabel when it does not, as emuera-tty's `Instr::JumpIfNot`
     * (task 2.8).
     */
    class If(val condition: Int, val elseLabel: Int) : Instruction() {
        override val opcode = Opcode.IF
    }

    /**
     * FOR counter, start, end, step, exitLabel — Emuera's `REPEAT_Instruction`
     * and emuera-tty's `Instr::ForBegin` (task 2.9).
     *
     * [end] and [step] are evaluated once, here, and kept in [endCell] and
     * [stepCell] — as Emuera keeps `LoopEnd`/`LoopStep` on the FOR line — so
     * [Next] can test against them without re-evaluating.
     */
    class For(
        val counter: Int,
        val start: Int,
        val end: Int,
        val step: Int,
        val exitLabel: Int,
        val endCell: Int,
        val stepCell: Int,
    ) : Instruction() {
        override val opcode = Opcode.FOR
    }

    /**
     * NEXT counter, endCell, stepCell, bodyLabel — Emuera's `REND_Instruction`
     * and emuera-tty's `Instr::ForNext` (task 2.9): the counter steps, and the
     * loop runs again while it is still in range (Emuera's end is exclusive).
     */
    class Next(
        val counter: Int,
        val endCell: Int,
        val stepCell: Int,
        val bodyLabel: Int,
    ) : Instruction() {
        override val opcode = Opcode.NEXT
    }

    /** WHILE condition, exitLabel — emuera-tty's `Instr::JumpIfNot` (task 2.9). */
    class While(val condition: Int, val exitLabel: Int) : Instruction() {
        override val opcode = Opcode.WHILE
    }

    /** RETURN value — null when the function returns nothing (task 2.10). */
    class Return(val value: Int?) : Instruction() {
        override val opcode = Opcode.RETURN
    }

    /**
     * TRY catchLabel, endLabel — Emuera's `TRYCCALL`-style protected region
     * (task 2.11): [catchLabel] marks where the handler begins and [endLabel]
     * marks where it ends, so a failed CALL inside the region runs the handler
     * and a region that completes skips it.
     */
    class Try(val catchLabel: Int, val endLabel: Int) : Instruction() {
        override val opcode = Opcode.TRY
    }

    /**
     * CATCH — the handler entry marker (task 2.11): flow that reaches it
     * sequentially never had an error, so it skips the handler and carries on
     * at the region's end.
     */
    class Catch : Instruction() {
        override val opcode = Opcode.CATCH
    }

    /** PRINT args… — Emuera's `PRINT_Instruction` (task 2.12). */
    class Print(val args: IntArray) : Instruction() {
        override val opcode = Opcode.PRINT
    }

    /** PRINTBUTTON label, value — Emuera's button printing (task 2.12). */
    class PrintButton(val label: Int, val value: Int) : Instruction() {
        override val opcode = Opcode.PRINTBUTTON
    }

    /** HTML_PRINT text — Emuera's `HTML_PRINT_Instruction` (task 2.12). */
    class HtmlPrint(val text: Int) : Instruction() {
        override val opcode = Opcode.HTML_PRINT
    }

    /** SAVEDATA fileName, values… — Emuera's `SAVEDATA_Instruction` (task 2.13). */
    class SaveData(val fileName: Int, val values: IntArray) : Instruction() {
        override val opcode = Opcode.SAVEDATA
    }

    /** LOADDATA fileName, target — Emuera's `LOADDATA_Instruction` (task 2.13). */
    class LoadData(val fileName: Int, val target: Int) : Instruction() {
        override val opcode = Opcode.LOADDATA
    }

    /** GETTIME target — Emuera's `GETTIME_Instruction` (task 2.14). */
    class GetTime(val target: Int) : Instruction() {
        override val opcode = Opcode.GETTIME
    }

    /** QUIT — Emuera's `QUIT_Instruction` (task 2.15). */
    class Quit : Instruction() {
        override val opcode = Opcode.QUIT
    }

    /** CHARA_ADD args… — Emuera's `ADDCHARA_Instruction` (task 2.16). */
    class CharaAdd(val args: IntArray) : Instruction() {
        override val opcode = Opcode.CHARA_ADD
    }

    /** CHARA_DEL args… — Emuera's `DELCHARA_Instruction` (task 2.16). */
    class CharaDel(val args: IntArray) : Instruction() {
        override val opcode = Opcode.CHARA_DEL
    }

    /** INPUT target, prompt — Emuera's `INPUT_Instruction` (task 7.2). */
    class Input(val target: Int, val prompt: Int) : Instruction() {
        override val opcode = Opcode.INPUT
    }

    /** TINPUT target, prompt, timeout — Emuera's `TINPUT_Instruction` (task 7.2). */
    class TInput(val target: Int, val prompt: Int, val timeout: Int) : Instruction() {
        override val opcode = Opcode.TINPUT
    }

    /** ONEINPUT target — Emuera's `ONEINPUT_Instruction` (task 7.2). */
    class OneInput(val target: Int) : Instruction() {
        override val opcode = Opcode.ONEINPUT
    }

    /** MENUINPUT target — Emuera's menu/button input (task 7.2). */
    class MenuInput(val target: Int) : Instruction() {
        override val opcode = Opcode.MENUINPUT
    }

    /** NUMINPUT target, min, max — Emuera's `NUMINPUT_Instruction` (task 7.2). */
    class NumInput(val target: Int, val min: Int, val max: Int) : Instruction() {
        override val opcode = Opcode.NUMINPUT
    }
}

/**
 * Packing between the typed [Instruction] view and the flat `IntArray` vector
 * in [CompiledFunction.instructions].
 *
 * A record is one header word followed by its operand indices:
 * `header = (opcodeId shl 16) or operandCount`.
 */
object Codec {
    const val HEADER_OPCODE_SHIFT = 16
    const val OPERAND_COUNT_MASK = 0xFFFF

    fun encode(instr: Instruction): IntArray {
        val operands: IntArray = when (instr) {
            is Instruction.Assign -> intArrayOf(instr.target, instr.expr)
            is Instruction.Call -> intArrayOf(instr.functionName, instr.target, *instr.args)
            is Instruction.Jump -> intArrayOf(instr.label)
            is Instruction.If -> intArrayOf(instr.condition, instr.elseLabel)
            is Instruction.For -> intArrayOf(
                instr.counter, instr.start, instr.end, instr.step, instr.exitLabel, instr.endCell, instr.stepCell,
            )
            is Instruction.Next -> intArrayOf(instr.counter, instr.endCell, instr.stepCell, instr.bodyLabel)
            is Instruction.While -> intArrayOf(instr.condition, instr.exitLabel)
            is Instruction.Return -> instr.value?.let { intArrayOf(it) } ?: IntArray(0)
            is Instruction.Try -> intArrayOf(instr.catchLabel, instr.endLabel)
            is Instruction.Catch -> IntArray(0)
            is Instruction.Print -> instr.args
            is Instruction.PrintButton -> intArrayOf(instr.label, instr.value)
            is Instruction.HtmlPrint -> intArrayOf(instr.text)
            is Instruction.SaveData -> intArrayOf(instr.fileName, *instr.values)
            is Instruction.LoadData -> intArrayOf(instr.fileName, instr.target)
            is Instruction.GetTime -> intArrayOf(instr.target)
            is Instruction.Quit -> IntArray(0)
            is Instruction.CharaAdd -> instr.args
            is Instruction.CharaDel -> instr.args
            is Instruction.Input -> intArrayOf(instr.target, instr.prompt)
            is Instruction.TInput -> intArrayOf(instr.target, instr.prompt, instr.timeout)
            is Instruction.OneInput -> intArrayOf(instr.target)
            is Instruction.MenuInput -> intArrayOf(instr.target)
            is Instruction.NumInput -> intArrayOf(instr.target, instr.min, instr.max)
        }
        require(operands.size <= OPERAND_COUNT_MASK) {
            "instruction with ${operands.size} operands exceeds the codec limit"
        }
        return IntArray(operands.size + 1).also {
            it[0] = (instr.opcode.ordinal shl HEADER_OPCODE_SHIFT) or operands.size
            operands.copyInto(it, 1)
        }
    }

    /** Decodes the record starting at [offset]; returns nulls-free operands. */
    fun decode(words: IntArray, offset: Int): Instruction {
        val header = words[offset]
        val id = header ushr HEADER_OPCODE_SHIFT
        if (id !in Opcode.entries.indices) throw VmException("unknown opcode id $id")
        val operands = IntArray(header and OPERAND_COUNT_MASK) { words[offset + 1 + it] }
        return when (Opcode.entries[id]) {
            Opcode.ASSIGN -> Instruction.Assign(operands[0], operands[1])
            Opcode.CALL -> Instruction.Call(operands[0], operands[1], operands.copyOfRange(2, operands.size))
            Opcode.JUMP -> Instruction.Jump(operands[0])
            Opcode.IF -> Instruction.If(operands[0], operands[1])
            Opcode.FOR -> Instruction.For(
                operands[0], operands[1], operands[2], operands[3], operands[4], operands[5], operands[6],
            )
            Opcode.NEXT -> Instruction.Next(operands[0], operands[1], operands[2], operands[3])
            Opcode.WHILE -> Instruction.While(operands[0], operands[1])
            Opcode.RETURN -> if (operands.isEmpty()) Instruction.Return(null) else Instruction.Return(operands[0])
            Opcode.TRY -> Instruction.Try(operands[0], operands[1])
            Opcode.CATCH -> Instruction.Catch()
            Opcode.PRINT -> Instruction.Print(operands)
            Opcode.PRINTBUTTON -> Instruction.PrintButton(operands[0], operands[1])
            Opcode.HTML_PRINT -> Instruction.HtmlPrint(operands[0])
            Opcode.SAVEDATA -> Instruction.SaveData(operands[0], operands.copyOfRange(1, operands.size))
            Opcode.LOADDATA -> Instruction.LoadData(operands[0], operands[1])
            Opcode.GETTIME -> Instruction.GetTime(operands[0])
            Opcode.QUIT -> Instruction.Quit()
            Opcode.CHARA_ADD -> Instruction.CharaAdd(operands)
            Opcode.CHARA_DEL -> Instruction.CharaDel(operands)
            Opcode.INPUT -> Instruction.Input(operands[0], operands[1])
            Opcode.TINPUT -> Instruction.TInput(operands[0], operands[1], operands[2])
            Opcode.ONEINPUT -> Instruction.OneInput(operands[0])
            Opcode.MENUINPUT -> Instruction.MenuInput(operands[0])
            Opcode.NUMINPUT -> Instruction.NumInput(operands[0], operands[1], operands[2])
        }
    }
}