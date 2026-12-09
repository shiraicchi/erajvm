package erajvm.vm

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

/** Encoding/decoding between [Instruction] and the flat vector (task 2.2). */
@Timeout(value = 10, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class InstructionCodecTest {
    // 10 seconds: pure packing, no execution.
    @Test
    fun assignEncodesAsHeaderPlusOperandIndices() {
        val words = Codec.encode(Instruction.Assign(target = 2, expr = 5))

        assertContentEquals(intArrayOf((Opcode.ASSIGN.ordinal shl 16) or 2, 2, 5), words)
    }

    @Test
    fun noOperandOpcodesEncodeToASingleHeaderWord() {
        val words = Codec.encode(Instruction.Quit())

        assertContentEquals(intArrayOf((Opcode.QUIT.ordinal shl 16)), words)
    }

    @Test
    fun variadicOpcodesKeepEveryOperand() {
        val words = Codec.encode(Instruction.Print(intArrayOf(1, 7, 9)))

        assertEquals(4, words.size)
        assertEquals(3, words[0] and Codec.OPERAND_COUNT_MASK)
        assertContentEquals(intArrayOf(1, 7, 9), words.copyOfRange(1, 4))
    }

    @Test
    fun decodeRoundTripsEveryOpcode() {
        val instructions = listOf(
            Instruction.Assign(0, 1),
            Instruction.Call(2, intArrayOf(3, 4, 5)),
            Instruction.Jump(6),
            Instruction.If(7, 8),
            Instruction.For(9, 10, 11, 12, 13, 14, 15),
            Instruction.Next(16, 17, 18, 19),
            Instruction.While(14, 15),
            Instruction.Return(16),
            Instruction.Return(null),
            Instruction.Try(17, 18),
            Instruction.Catch(),
            Instruction.Print(intArrayOf(18, 19)),
            Instruction.PrintButton(20, 21),
            Instruction.HtmlPrint(22),
            Instruction.SaveData(23, intArrayOf(24, 25)),
            Instruction.LoadData(26, 27),
            Instruction.GetTime(28),
            Instruction.Quit(),
            Instruction.CharaAdd(intArrayOf(29)),
            Instruction.CharaDel(intArrayOf(30)),
        )

        for (instr in instructions) {
            val words = Codec.encode(instr)
            assertIs<Instruction>(Codec.decode(words, 0), "$instr should decode")
            assertEquals(instr.opcode, Codec.decode(words, 0).opcode, "$instr lost its opcode")
        }
    }

    @Test
    fun decodeRestoresOperandIndices() {
        val words = Codec.encode(Instruction.Assign(target = 3, expr = 4))

        val decoded = Codec.decode(words, 0)

        assertIs<Instruction.Assign>(decoded)
        assertEquals(3, decoded.target)
        assertEquals(4, decoded.expr)
    }

    @Test
    fun decodeRestoresReturnWithoutValueAsNull() {
        val words = Codec.encode(Instruction.Return(null))

        assertIs<Instruction.Return>(Codec.decode(words, 0))
        assertEquals(null, (Codec.decode(words, 0) as Instruction.Return).value)
    }

    @Test
    fun decodeRejectsUnknownOpcodes() {
        val words = intArrayOf(0xFF shl 16)

        assertFailsWith<VmException> { Codec.decode(words, 0) }
    }
}