package erajvm.vm

import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

/** EraTextWriter wire format matches Emuera's EraDataWriter — task 7.3. */
@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class EraTextWriterTest {

    @Test
    fun headerLines() {
        val w = EraTextWriter.create()
        w.header(123, 1000, "a comment", 1)
        assertEquals("123\n1000\na comment\n1\n", w.build())
    }

    @Test
    fun intArrayTrimsTrailingZeros() {
        val w = EraTextWriter.create()
        w.writeIntArray(longArrayOf(1, 0, 3, 0, 0))
        assertEquals("1\n0\n3\n__FINISHED\n", w.build())
    }

    @Test
    fun allZeroArrayWritesJustFinisher() {
        val w = EraTextWriter.create()
        w.writeIntArray(longArrayOf(0, 0, 0))
        assertEquals("__FINISHED\n", w.build())
    }

    @Test
    fun stringArrayTrimsTrailingEmpty() {
        val w = EraTextWriter.create()
        w.writeStringArray(arrayOf("a", "", "c", null, ""))
        assertEquals("a\n\nc\n__FINISHED\n", w.build())
    }

    @Test
    fun extendedScalarOmitsZeroAndEmpty() {
        val w = EraTextWriter.create()
        w.extended("DAY", 0L)
        w.extended("MONEY", 500L)
        w.extended("NAME", "")
        w.extended("TITLE", "Queen")
        assertEquals("MONEY:500\nTITLE:Queen\n", w.build())
    }

    @Test
    fun extendedIntArrayOmitsAllZero() {
        val w = EraTextWriter.create()
        w.extended("FLAG", longArrayOf(0, 0))
        w.extended("ITEM", longArrayOf(1, 0, 3))
        assertEquals("ITEM\n1\n0\n3\n__FINISHED\n", w.build())
    }

    @Test
    fun extendedStringArrayOmitsAllEmpty() {
        val w = EraTextWriter.create()
        w.extended("SAVESTR", arrayOf("", "", ""))
        w.extended("NAMES", arrayOf("Reimu", "", "Marisa"))
        assertEquals("NAMES\nReimu\n\nMarisa\n__FINISHED\n", w.build())
    }

    @Test
    fun extended2D() {
        val w = EraTextWriter.create()
        w.extended2D("DAY", listOf(
            longArrayOf(1, 2, 0),
            longArrayOf(0, 0, 0),
            longArrayOf(4, 5),
        ))
        assertEquals("DAY\n1,2\n\n4,5\n__FINISHED\n", w.build())
    }

    @Test
    fun extended2DAllZeroOmits() {
        val w = EraTextWriter.create()
        w.extended2D("DAY", listOf(longArrayOf(0, 0), longArrayOf(0, 0)))
        assertEquals("", w.build())
    }

    @Test
    fun extended3D() {
        val w = EraTextWriter.create()
        w.extended3D("BASE", listOf(
            listOf(
                longArrayOf(1, 2),
                longArrayOf(0, 0),
            ),
            listOf(
                longArrayOf(0, 0),
                longArrayOf(3, 4),
            ),
        ))
        assertEquals("BASE\n0{\n1,2\n}\n1{\n\n3,4\n}\n__FINISHED\n", w.build())
    }

    @Test
    fun extended3DAllZeroOmits() {
        val w = EraTextWriter.create()
        w.extended3D("BASE", listOf(
            listOf(longArrayOf(0, 0), longArrayOf(0, 0)),
            listOf(longArrayOf(0, 0), longArrayOf(0, 0)),
        ))
        assertEquals("", w.build())
    }

    @Test
    fun emuStartAndSeparator() {
        val w = EraTextWriter.create()
        w.emuStart()
        w.separator()
        assertEquals("__EMUERA_1808_STRAT__\n__EMU_SEPARATOR__\n", w.build())
    }

    @Test
    fun characterAndGlobalsSections() {
        val w = EraTextWriter.create()
        w.header(123, 1000, "c", 1)
        w.character(
            listOf("Reimu", "Reimu-san"),
            listOf(0L, 1L),
            listOf(listOf(100L, 200L), listOf(0L)),
        )
        w.globals(
            listOf(listOf(7L), listOf(0L)),
            listOf("saved"),
        )
        w.emuStart()
        assertEquals(
            "123\n1000\nc\n1\n" +
                "Reimu\nReimu-san\n0\n1\n" +
                "100\n200\n__FINISHED\n" +
                "__FINISHED\n" +
                "7\n__FINISHED\n" +
                "__FINISHED\n" +
                "saved\n__FINISHED\n" +
                "__EMUERA_1808_STRAT__\n",
            w.build(),
        )
    }
}
