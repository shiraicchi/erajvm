package erajvm.vm

/**
 * SIMD-oriented Fast Mersenne Twister (SFMT) core, MT19937 variant.
 *
 * Port of Emuera.EM's `Runtime/Utils/SFMT.cs` (`MTRandom` / `init_gen_rand` /
 * `gen_rand_all_19937`). Bit-for-bit identical to Emuera's uint state
 * transitions; Kotlin's [Int] carries the same 32-bit patterns as C#'s [uint].
 *
 * Period: 2^19937 - 1. State vector: 624 x 32-bit words.
 *
 * Mirrors emuera-tty's `vm::Sfmt` (task 5.1).
 */
class Sfmt(seed: Long) {

    /** State vector (624 u32 words). */
    private val sfmt = IntArray(N32)

    /** Index of the next value to return (0..N32; N32 forces regeneration). */
    private var idx = N32

    init {
        initGenRand(seed.toInt())
    }

    /** Default seed from the current time, like Emuera's parameterless ctor. */
    constructor() : this(System.currentTimeMillis())

    private fun initGenRand(seed: Int) {
        sfmt[0] = seed
        for (i in 1 until N32) {
            sfmt[i] = 1812433253 * (sfmt[i - 1] xor (sfmt[i - 1] ushr 30)) + i
        }
        periodCertification()
        idx = N32
    }

    private fun periodCertification() {
        var inner = 0
        for (i in 0 until 4) inner = inner xor (sfmt[i] and PARITY[i])
        var shift = 16
        while (shift > 0) {
            inner = inner xor (inner ushr shift)
            shift = shift shr 1
        }
        inner = inner and 1
        if (inner == 1) return
        for (i in 0 until 4) {
            var work = 1
            for (j in 0 until 32) {
                if ((work and PARITY[i]) != 0) {
                    sfmt[i] = sfmt[i] xor work
                    return
                }
                work = work shl 1
            }
        }
    }

    private fun genRandAll() {
        val p = sfmt
        var a = 0
        var b = POS1 * 4
        var c = (N - 2) * 4
        var d = (N - 1) * 4
        while (true) {
            p[a + 3] = p[a + 3] xor (p[a + 3] shl 8) xor (p[a + 2] ushr 24) xor (p[c + 3] ushr 8) xor ((p[b + 3] ushr SR1) and MSK4) xor (p[d + 3] shl SL1)
            p[a + 2] = p[a + 2] xor (p[a + 2] shl 8) xor (p[a + 1] ushr 24) xor (p[c + 3] shl 24) xor (p[c + 2] ushr 8) xor ((p[b + 2] ushr SR1) and MSK3) xor (p[d + 2] shl SL1)
            p[a + 1] = p[a + 1] xor (p[a + 1] shl 8) xor (p[a] ushr 24) xor (p[c + 2] shl 24) xor (p[c + 1] ushr 8) xor ((p[b + 1] ushr SR1) and MSK2) xor (p[d + 1] shl SL1)
            p[a] = p[a] xor (p[a] shl 8) xor (p[c + 1] shl 24) xor (p[c] ushr 8) xor ((p[b] ushr SR1) and MSK1) xor (p[d] shl SL1)
            c = d
            d = a
            a += 4
            b += 4
            if (b >= N32) b = 0
            if (a >= N32) break
        }
    }

    /** Next 32-bit value, as an [Int] bit pattern (same bits as C# [uint]). */
    fun nextUInt32(): Int {
        if (idx >= N32) {
            genRandAll()
            idx = 0
        }
        return sfmt[idx].also { idx++ }
    }

    /** Next signed 32-bit value. */
    fun nextInt(): Int = nextUInt32()

    /** Next double in [0, 1). */
    fun nextDouble(): Double = (nextUInt32().toLong() and 0xFFFFFFFFL).toDouble() / 4294967296.0

    /** Fills [buffer] with random bytes, least-significant byte first. */
    fun nextBytes(buffer: ByteArray) {
        var i = 0
        while (i < buffer.size) {
            val bits = nextUInt32()
            buffer[i] = (bits and 0xFF).toByte()
            if (i + 1 < buffer.size) buffer[i + 1] = ((bits ushr 8) and 0xFF).toByte()
            if (i + 2 < buffer.size) buffer[i + 2] = ((bits ushr 16) and 0xFF).toByte()
            if (i + 3 < buffer.size) buffer[i + 3] = ((bits ushr 24) and 0xFF).toByte()
            i += 4
        }
    }

    /** 624 state words + index, for save/restore (task 5.3). */
    fun getState(): LongArray {
        val out = LongArray(N32 + 1)
        for (i in 0 until N32) out[i] = sfmt[i].toLong() and 0xFFFFFFFFL
        out[N32] = idx.toLong()
        return out
    }

    fun setState(state: LongArray) {
        if (state.size != N32 + 1) {
            throw IllegalArgumentException("state must have ${N32 + 1} entries")
        }
        for (i in 0 until N32) sfmt[i] = (state[i] and 0xFFFFFFFFL).toInt()
        idx = (state[N32] and 0xFFFFFFFFL).toInt()
    }

    companion object {
        const val N = 156
        const val N32 = 624
        const val POS1 = 122
        const val SL1 = 18
        const val SR1 = 11
        const val PARITY1 = 0x00000001
        const val PARITY2 = 0x00000000
        const val PARITY3 = 0x00000000
        const val PARITY4 = 0x13c9e684

        private val PARITY = intArrayOf(PARITY1, PARITY2, PARITY3, PARITY4)
        private val MSK1: Int = 0xdfffffefu.toInt()
        private val MSK2: Int = 0xddfecb7fu.toInt()
        private val MSK3: Int = 0xbffaffffu.toInt()
        private val MSK4: Int = 0xbffffff6u.toInt()
    }
}
