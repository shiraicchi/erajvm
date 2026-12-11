package erajvm.vm

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import org.junit.jupiter.api.Timeout
import java.io.File
import java.util.concurrent.TimeUnit.SECONDS

@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class FileSaveWriteTest {

    private fun tempDir(): File {
        val dir = File(java.io.File(System.getProperty("java.io.tmpdir")), "erajvm-save-test-${System.nanoTime()}")
        dir.mkdirs()
        return dir
    }

    @Test
    fun saveAndReadRoundTrip() {
        val dir = tempDir()
        val writer = FileSaveWrite(dir)
        val reader = FileSaveRead(dir)

        val values = arrayOf<Any>("hello", 42L, 3.14, true)

        writer.save("SAVE00.sav", values)

        val loaded = reader.load("SAVE00.sav")
        assertNotNull(loaded)
        // Java serialization round-trips the array; compare first element.
        assertEquals("hello", loaded!![0])
    }

    @Test
    fun loadMissingFileReturnsNull() {
        val dir = tempDir()
        val reader = FileSaveRead(dir)

        val result = reader.load("SAVE99.sav")
        assertNull(result)
    }
}
