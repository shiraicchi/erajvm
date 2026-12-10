package erajvm.vm

/**
 * Public RNG wrapper over [Sfmt], mirroring Emuera.EM's `MTRandom`
 * (`Runtime/Utils/SFMT.cs`). All 32-bit output comes straight from the wrapped
 * [Sfmt], so the bit stream is identical to Emuera's for the same seed.
 *
 * `NextInt()` returns the raw next 32-bit signed value.
 * `NextInt(max)` returns a value in `[0, max)` (unsigned modulo, max > 0).
 * `NextDouble()` returns a value in `[0, 1)`.
 * `NextBytes(buffer)` fills [buffer] with random bytes.
 */
class MTRandom private constructor(private val sfmt: Sfmt) {

    constructor(seed: Long) : this(Sfmt(seed))

    /** Default seed from the current time, like Emuera's parameterless ctor. */
    constructor() : this(System.currentTimeMillis())

    /** Next signed 32-bit value. */
    fun NextInt(): Int = sfmt.nextInt()

    /** Next value in `[0, max)`. Throws [IllegalArgumentException] unless `max > 0`. */
    fun NextInt(max: Int): Int {
        require(max > 0) { "max must be positive, got $max" }
        val v = sfmt.nextUInt32().toLong() and 0xFFFFFFFFL
        return (v % max).toInt()
    }

    /** Next double in `[0, 1)`. */
    fun NextDouble(): Double = sfmt.nextDouble()

    /** Fills [buffer] with random bytes, least-significant byte first. */
    fun NextBytes(buffer: ByteArray) {
        sfmt.nextBytes(buffer)
    }

    /** Serializes the full RNG state (624 state words + index) as little-endian
     *  uint32s: 2500 bytes, matching Emuera's RANDDATA layout. */
    fun saveState(): ByteArray {
        val state = sfmt.getState()
        val out = ByteArray((N32 + 1) * 4)
        for (i in 0 until N32 + 1) {
            val v = state[i]
            out[i * 4] = (v and 0xFF).toByte()
            out[i * 4 + 1] = ((v ushr 8) and 0xFF).toByte()
            out[i * 4 + 2] = ((v ushr 16) and 0xFF).toByte()
            out[i * 4 + 3] = ((v ushr 24) and 0xFF).toByte()
        }
        return out
    }

    /** Restores the RNG state from a buffer produced by [saveState]. */
    fun loadState(bytes: ByteArray) {
        require(bytes.size == (N32 + 1) * 4) {
            "state must be ${(N32 + 1) * 4} bytes, got ${bytes.size}"
        }
        val state = LongArray(N32 + 1)
        for (i in 0 until N32 + 1) {
            val b0 = bytes[i * 4].toInt() and 0xFF
            val b1 = bytes[i * 4 + 1].toInt() and 0xFF
            val b2 = bytes[i * 4 + 2].toInt() and 0xFF
            val b3 = bytes[i * 4 + 3].toInt() and 0xFF
            state[i] = b0.toLong() or (b1.toLong() shl 8) or (b2.toLong() shl 16) or (b3.toLong() shl 24)
        }
        sfmt.setState(state)
    }

    companion object {
        private const val N32 = 624
    }
}
