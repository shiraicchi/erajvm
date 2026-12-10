package erajvm.vm

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

/** MTRandom wrapper over Sfmt — task 5.2. */
@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class MTRandomTest {

    @Test
    fun sameSeedProducesSameSequence() {
        val a = MTRandom(12345)
        val b = MTRandom(12345)
        repeat(1000) {
            assertEquals(a.NextInt(), b.NextInt())
            assertEquals(a.NextDouble(), b.NextDouble())
        }
        val ba = ByteArray(64)
        val bb = ByteArray(64)
        a.NextBytes(ba)
        b.NextBytes(bb)
        assertEquals(ba.contentToString(), bb.contentToString())
    }

    @Test
    fun differentSeedsDiffer() {
        val a = MTRandom(1)
        val b = MTRandom(2)
        var differ = false
        repeat(100) {
            if (a.NextInt() != b.NextInt()) differ = true
        }
        assertTrue(differ)
    }

    @Test
    fun nextIntMaxIsInUnitRange() {
        val r = MTRandom(31337)
        val maxes = listOf(1, 2, 100, 1000, Int.MAX_VALUE)
        for (max in maxes) {
            repeat(1000) {
                val v = r.NextInt(max)
                assertTrue(v in 0 until max, "NextInt($max) = $v out of range")
            }
        }
    }

    @Test
    fun nextIntMaxRequiresPositive() {
        val r = MTRandom(1)
        assertFailsWith<IllegalArgumentException> { r.NextInt(0) }
        assertFailsWith<IllegalArgumentException> { r.NextInt(-5) }
    }

    @Test
    fun nextDoubleIsInUnitInterval() {
        val r = MTRandom(999)
        repeat(10000) {
            val d = r.NextDouble()
            assertTrue(d >= 0.0 && d < 1.0)
        }
    }

    @Test
    fun nextBytesFillsBuffer() {
        val r = MTRandom(7)
        val buf = ByteArray(64)
        r.NextBytes(buf)
        assertFalse(buf.all { it == 0.toByte() })
    }

    @Test
    fun defaultCtorProducesValues() {
        val r = MTRandom()
        repeat(100) {
            r.NextInt()
            r.NextDouble()
        }
        val buf = ByteArray(16)
        r.NextBytes(buf)
    }

    @Test
    fun saveLoadStatePreservesSequence() {
        val r = MTRandom(424242)
        val before = List(100) { r.NextInt() }
        val saved = r.saveState()
        assertEquals((Sfmt.N32 + 1) * 4, saved.size)

        val afterSave = List(100) { r.NextInt() }

        val r2 = MTRandom(0)
        r2.loadState(saved)
        val again = List(100) { r2.NextInt() }
        assertEquals(afterSave, again)

        // re-loading the same saved state reproduces from the same point
        val r3 = MTRandom(0)
        r3.loadState(saved)
        assertEquals(afterSave, List(100) { r3.NextInt() })
    }

    @Test
    fun loadStateRejectsWrongSize() {
        val r = MTRandom(1)
        assertFailsWith<IllegalArgumentException> { r.loadState(ByteArray(100)) }
        assertFailsWith<IllegalArgumentException> { r.loadState(ByteArray(0)) }
    }

    /** Task 5.5: save/restore continuity across the SFMT regeneration boundary.
     *  idx wraps at N32 (624) and forces genRandAll, so a saved state taken at
     *  idx == N32 must regenerate on the next draw after restore, and the
     *  continuation must match bit-for-bit. */
    @Test
    fun saveRestoreContinuityAcrossRegenerationBoundary() {
        val r = MTRandom(424242)
        repeat(Sfmt.N32) { r.NextInt() } // exhaust first block; idx == N32 now
        val saved = r.saveState()
        val continuation = List(1000) { r.NextInt() } // spans another regeneration

        val r2 = MTRandom(0)
        r2.loadState(saved)
        assertEquals(continuation, List(1000) { r2.NextInt() })
    }

    @Test
    fun repeatedSaveRestorePreservesContinuity() {
        val r = MTRandom(12345)
        val snapshots = mutableListOf<ByteArray>()
        val expected = mutableListOf<List<Int>>()
        repeat(4) {
            repeat(300) { r.NextInt() }
            snapshots.add(r.saveState())
            expected.add(List(300) { r.NextInt() })
        }
        for ((i, snap) in snapshots.withIndex()) {
            val r2 = MTRandom(0)
            r2.loadState(snap)
            assertEquals(expected[i], List(300) { r2.NextInt() },
                "restore from snapshot #$i diverged")
        }
    }

    @Test
    fun saveStateByteFormat() {
        val r = MTRandom(1)
        val saved = r.saveState()
        assertEquals((Sfmt.N32 + 1) * 4, saved.size)
        // fresh instance: no draws yet, idx == N32, stored as last LE u32
        val base = Sfmt.N32 * 4
        val b0 = saved[base].toInt() and 0xFF
        val b1 = saved[base + 1].toInt() and 0xFF
        val b2 = saved[base + 2].toInt() and 0xFF
        val b3 = saved[base + 3].toInt() and 0xFF
        val idx = b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
        assertEquals(Sfmt.N32, idx)
    }

    /** Emuera reference vectors: `RANDOMIZE seed` then `RAND(max)` × 10000,
     *  generated with emuera-tty (`references/emuera-tty`, `--headless`).
     *  Emuera's RAND(max) = NextUInt64() % max = ((u32a << 32) | u32b) % max. */
    private data class RandVector(val seed: Long, val max: Long, val resource: String)

    private val EMERA_VECTORS = listOf(
        RandVector(1, 1000000, "/erajvm/vm/rand_emuera_seed1_n1000000.txt"),
        RandVector(12345, 1000000, "/erajvm/vm/rand_emuera_seed12345_n1000000.txt"),
        RandVector(424242, 1000000, "/erajvm/vm/rand_emuera_seed424242_n1000000.txt"),
    )

    @Test
    fun matchesEmueraReferenceVectors() {
        for (vec in EMERA_VECTORS) {
            val wanted = readResourceLines(vec.resource)
            assertEquals(10000, wanted.size, "resource ${vec.resource} line count")
            val s = Sfmt(vec.seed)
            for (i in 0 until 10000) {
                val a = (s.nextUInt32().toLong() and 0xFFFFFFFFL)
                val b = (s.nextUInt32().toLong() and 0xFFFFFFFFL)
                // Emuera: RAND(max) = NextUInt64() % max (unsigned 64-bit),
                // NextUInt64 = (u32_a << 32) | u32_b with u32_a first.
                // Compute (a<<32 + b) % max without a signed Long overflowing.
                val part = (a % vec.max * (0x1_0000_0000L % vec.max)) % vec.max
                val got = (part + b % vec.max) % vec.max
                assertEquals(wanted[i], got.toInt(), "seed=${vec.seed} index=$i max=${vec.max}")
            }
        }
    }

    private fun readResourceLines(resource: String): List<Int> {
        val stream = javaClass.getResourceAsStream(resource) ?: error("missing resource: $resource")
        return try {
            stream.readBytes().decodeToString().lines()
                .filter { it.isNotBlank() }
                .map { line -> line.trim().toInt() }
        } finally {
            stream.close()
        }
    }}
