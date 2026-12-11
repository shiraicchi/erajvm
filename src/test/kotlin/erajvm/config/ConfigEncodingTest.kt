package erajvm.config

import kotlin.test.Test
import kotlin.test.assertEquals
import java.io.File

class ConfigEncodingTest {

    @Test
    fun detectsUtf8Bom() {
        val bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        val bytes = bom + "Hello".toByteArray(Charsets.UTF_8)
        assertEquals(ConfigEncoding.UTF8_WITH_BOM, ConfigEncoding.detectEncoding(bytes))
    }

    @Test
    fun detectsPlainUtf8() {
        val bytes = "Hello".toByteArray(Charsets.UTF_8)
        assertEquals(Charsets.UTF_8, ConfigEncoding.detectEncoding(bytes))
    }

    @Test
    fun fallsBackToShiftJisForInvalidUtf8() {
        val bytes = byteArrayOf(0xFF.toByte(), 0xFE.toByte())
        assertEquals(ConfigEncoding.SHIFT_JIS, ConfigEncoding.detectEncoding(bytes))
    }

    @Test
    fun detectEncodingFromFile() {
        val file = File.createTempFile("enc-test", ".cnf")
        file.writeText("Hello", Charsets.UTF_8)
        try {
            assertEquals(Charsets.UTF_8, ConfigEncoding.detectEncoding(file))
        } finally {
            file.delete()
        }
    }

    @Test
    fun detectsUtf8BomFromFile() {
        val file = File.createTempFile("enc-bom-test", ".cnf")
        val bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        file.writeBytes(bom + "Hello".toByteArray(Charsets.UTF_8))
        try {
            assertEquals(ConfigEncoding.UTF8_WITH_BOM, ConfigEncoding.detectEncoding(file))
        } finally {
            file.delete()
        }
    }
}
