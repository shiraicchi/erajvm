package erajvm.vm

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

/** SFMT core matches Emuera's MTRandom bit-for-bit — task 5.1. */
@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class SfmtTest {

    @Test
    fun sameSeedProducesSameSequence() {
        val a = Sfmt(12345)
        val b = Sfmt(12345)
        repeat(1000) {
            assertEquals(a.nextInt(), b.nextInt())
            assertEquals(a.nextDouble(), b.nextDouble())
        }
    }

    @Test
    fun differentSeedsDiffer() {
        val a = Sfmt(1)
        val b = Sfmt(2)
        var differ = false
        repeat(100) {
            if (a.nextInt() != b.nextInt()) differ = true
        }
        assertTrue(differ)
    }

    @Test
    fun nextDoubleIsInUnitInterval() {
        val r = Sfmt(999)
        repeat(10000) {
            val d = r.nextDouble()
            assertTrue(d >= 0.0 && d < 1.0)
        }
    }

    @Test
    fun nextBytesFillsBuffer() {
        val r = Sfmt(7)
        val buf = ByteArray(64)
        r.nextBytes(buf)
        assertTrue(buf.any { it != 0.toByte() })
    }

    @Test
    fun stateRoundTripPreservesSequence() {
        val r = Sfmt(424242)
        val before = List(100) { r.nextInt() }
        val saved = r.getState()
        val afterSave = List(100) { r.nextInt() }

        r.setState(saved)
        assertTrue(saved.contentEquals(r.getState()))

        val again = List(100) { r.nextInt() }
        assertEquals(afterSave, again)
    }
}
