package erajvm.vm

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

/**
 * [SaveFormat] metadata reading: Emuera binary saves (1808 format) and EraJVM
 * text saves are both recognized; missing slots return null.
 */
@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class SaveFormatTest {

    private fun tempDir(): File = Files.createTempDirectory("erajvm-save-format-test-").toFile()

    @Test
    fun readMetadataMissingSlotReturnsNull() {
        val dir = tempDir()
        val format = SaveFormat(dir)
        assertNull(format.readMetadata(0))
        assertNull(format.readMetadata(9))
    }

    @Test
    fun readMetadataTextSave() {
        val dir = tempDir()
        val store = EraTextSave(dir, GameBase(code = 42, version = "1000", title = "My Game"))
        store.save("SAVE00.sav", arrayOf<Any>("sword", 7L))

        val format = SaveFormat(dir)
        val meta = format.readMetadata(0)!!
        assertEquals(0, meta.slot)
        assertEquals(42, meta.gameCode)
        assertEquals(1000, meta.gameVersion)
        assertEquals("My Game", meta.title)
        assertEquals("My Game", meta.comment)
    }

    @Test
    fun readMetadataBinarySave() {
        val dir = tempDir()
        val document = EraSaveDocument(
            SaveFileType.Normal,
            4242,
            1002,
            "2026/12/08 00:57:09 0日目 霊夢",
            3L,
            listOf(),
        )
        val bytes = writeSave(document)
        File(dir, "SAVE00.sav").writeBytes(bytes)

        val format = SaveFormat(dir)
        val meta = format.readMetadata(0)!!
        assertEquals(0, meta.slot)
        assertEquals(4242, meta.gameCode)
        assertEquals(1002, meta.gameVersion)
        assertEquals("", meta.title)
        assertEquals("2026/12/08 00:57:09 0日目 霊夢", meta.comment)
    }

    @Test
    fun readMetadataBinaryTakesPrecedenceOverText() {
        val dir = tempDir()
        // Write an Emuera binary save (binary wins over text).
        val binary = writeSave(
            EraSaveDocument(SaveFileType.Normal, 1, 2, "binary comment", 0L, listOf()),
        )
        File(dir, "SAVE00.sav").writeBytes(binary)

        val format = SaveFormat(dir)
        val meta = format.readMetadata(0)!!
        assertEquals(1, meta.gameCode)
        assertEquals("binary comment", meta.comment)
    }

    @Test
    fun unreadableFileReturnsNull() {
        val dir = tempDir()
        // Write garbage that is neither binary nor text save.
        File(dir, "SAVE00.sav").writeBytes("not a save file".toByteArray())

        val format = SaveFormat(dir)
        assertNull(format.readMetadata(0))
    }
}
