package erajvm.vm

import java.io.File
import java.nio.file.Files
import java.util.concurrent.TimeUnit.SECONDS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout

/** EraTextSave wires EraTextWriter / EraTextReader to the VM's SaveWrite / SaveRead seams — task 7.4. */
@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class EraTextSaveTest {

    private fun tempDir(): File = Files.createTempDirectory("erajvm-save-test-").toFile()

    @Test
    fun saveAndLoadRoundTrip() {
        val dir = tempDir()
        val store = EraTextSave(dir, GameBase(code = 42, version = "1000", title = "test"))
        val values = arrayOf<Any>("sword", 7L, 0L, "", "shield", 42L)

        store.save("item.dat", values)

        val loaded = store.load("item.dat")!!
        assertEquals(6, loaded.size)
        assertEquals("sword", loaded[0])
        assertEquals(7L, loaded[1])
        assertEquals(0L, loaded[2])
        assertEquals("", loaded[3])
        assertEquals("shield", loaded[4])
        assertEquals(42L, loaded[5])
    }

    @Test
    fun loadMissingFileReturnsNull() {
        val dir = tempDir()
        val store = EraTextSave(dir)
        assertNull(store.load("nonexistent.dat"))
    }

    @Test
    fun savePreservesZerosAndEmptyStrings() {
        val dir = tempDir()
        val store = EraTextSave(dir)
        // 0 and "" must round-trip — `extended` omits them, so we use extendedRaw.
        store.save("zeros.dat", arrayOf<Any>(0L, "", 0L, ""))

        val loaded = store.load("zeros.dat")!!
        assertEquals(4, loaded.size)
        assertEquals(0L, loaded[0])
        assertEquals("", loaded[1])
        assertEquals(0L, loaded[2])
        assertEquals("", loaded[3])
    }

    @Test
    fun saveWritesReadableTextFormat() {
        val dir = tempDir()
        val store = EraTextSave(dir, GameBase(code = 123, version = "1000", title = "comment"))
        store.save("readable.dat", arrayOf<Any>("hello", 42L))

        val text = File(dir, "readable.dat").readText()
        assertTrue(text.startsWith("123\n1000\ncomment\n0\n"))
        assertTrue(text.contains("__EMUERA_1808_STRAT__"))
        assertTrue(text.contains("V0:hello"))
        assertTrue(text.contains("V1:42"))
        assertTrue(text.contains("__EMU_SEPARATOR__"))
    }

    @Test
    fun loadWithoutEmuStartReturnsNull() {
        val dir = tempDir()
        val store = EraTextSave(dir)
        File(dir, "bad.dat").writeText("garbage\nno marker\n")
        assertNull(store.load("bad.dat"))
    }

    /** SAVEDATA/LOADDATA round-trip through the Vm with EraTextSave backing the seams. */
    @Test
    fun vmSavedataLoaddataRoundTrip() {
        val dir = tempDir()
        val store = EraTextSave(dir, GameBase(code = 42, version = "1000", title = "test"))
        val vm = Vm(save = store, load = store)

        val builder = FunctionBuilder("TEST")
        builder.emit(
            Instruction.SaveData(
                builder.const("item.dat"),
                intArrayOf(builder.const("sword"), builder.const(7L), builder.const(0L)),
            ),
        )
        vm.execute(builder.build(), emptyArray())

        val builder2 = FunctionBuilder("TEST2")
        builder2.emit(Instruction.LoadData(builder2.const("item.dat"), builder2.cell(0)))
        val execution = vm.executeWithCells(builder2.build(), emptyArray())

        assertEquals("sword", execution.cells[0])
    }

    /** SystemProc SAVEGAME/LOADGAME slot round-trip. */
    @Test
    fun systemProcSaveLoadRoundTrip() {
        val dir = tempDir()
        val store = EraTextSave(dir, GameBase(code = 42, version = "1000", title = "test"))
        val proc = SystemProc(Vm(save = store, load = store), dir)

        assertTrue(proc.checkSave(0) == false)
        assertTrue(proc.saveGame(0, arrayOf<Any>("sword", 7L, 0L, "")))
        assertTrue(proc.checkSave(0))

        val loaded = proc.loadGame(0)!!
        assertEquals(4, loaded.size)
        assertEquals("sword", loaded[0])
        assertEquals(7L, loaded[1])
        assertEquals(0L, loaded[2])
        assertEquals("", loaded[3])

        proc.deleteSave(0)
        assertNull(proc.loadGame(0))
    }

    /** SystemProc saveGame fails gracefully on an unwritable directory. */
    @Test
    fun systemProcSaveGameFailsGracefully() {
        val dir = File("/nonexistent/save/dir/that/cannot/be/created")
        val store = EraTextSave(dir)
        val proc = SystemProc(Vm(save = store, load = store), dir)
        assertTrue(proc.saveGame(0, arrayOf<Any>("x")) == false)
    }

    /** Multiple save slots each hold independent values, loadable back separately (task 7.6). */
    @Test
    fun systemProcMultipleSlotsIndependent() {
        val dir = tempDir()
        val store = EraTextSave(dir)
        val proc = SystemProc(Vm(save = store, load = store), dir)

        assertTrue(proc.slotFileName(0) == "SAVE00.sav")
        assertTrue(proc.slotFileName(1) == "SAVE01.sav")
        assertTrue(proc.slotFileName(9) == "SAVE09.sav")
        assertTrue(proc.slotFileName(10) == "SAVE10.sav")

        assertTrue(proc.checkSave(0) == false)
        assertTrue(proc.checkSave(1) == false)

        assertTrue(proc.saveGame(0, arrayOf<Any>("slot0", 1L, 0L)))
        assertTrue(proc.saveGame(1, arrayOf<Any>("slot1", 2L, 99L)))
        assertTrue(proc.checkSave(0))
        assertTrue(proc.checkSave(1))

        val s0 = proc.loadGame(0)!!
        assertEquals(3, s0.size)
        assertEquals("slot0", s0[0])
        assertEquals(1L, s0[1])
        assertEquals(0L, s0[2])

        val s1 = proc.loadGame(1)!!
        assertEquals(3, s1.size)
        assertEquals("slot1", s1[0])
        assertEquals(2L, s1[1])
        assertEquals(99L, s1[2])

        // Deleting slot 0 must not affect slot 1.
        proc.deleteSave(0)
        assertNull(proc.loadGame(0))
        val s1Again = proc.loadGame(1)!!
        assertEquals("slot1", s1Again[0])
        assertEquals(2L, s1Again[1])
        assertEquals(99L, s1Again[2])
    }

    /** Slot files are written to the save directory with the SAVE##.sav name. */
    @Test
    fun systemProcSlotFilesPersistToDirectory() {
        val dir = tempDir()
        val store = EraTextSave(dir)
        val proc = SystemProc(Vm(save = store, load = store), dir)

        assertTrue(proc.saveGame(3, arrayOf<Any>("three", 3L)))
        assertTrue(File(dir, "SAVE03.sav").exists())
        assertNull(proc.loadGame(4))
    }
}

