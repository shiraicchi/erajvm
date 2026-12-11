package erajvm.config

import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

/**
 * Encoding detection for config files, mirroring Emuera's `EncodingHandler`.
 *
 * Detection order:
 * 1. UTF-8 BOM (`EF BB BF`) → UTF-8
 * 2. Strict UTF-8 decode → UTF-8 if it succeeds
 * 3. Otherwise → Shift-JIS (Windows code page 932)
 *
 * Any I/O or decoding error falls back to Shift-JIS, matching Emuera's
 * catch-all behaviour.
 */
object ConfigEncoding {

    val UTF8_WITH_BOM: Charset = Charset.forName("UTF-8")
    val SHIFT_JIS: Charset = Charset.forName("Shift_JIS")

    private val UTF8_BOM = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())

    fun detectEncoding(bytes: ByteArray): Charset {
        // UTF-8 BOM
        if (bytes.size >= 3 &&
            bytes[0] == UTF8_BOM[0] &&
            bytes[1] == UTF8_BOM[1] &&
            bytes[2] == UTF8_BOM[2]) {
            return UTF8_WITH_BOM
        }

        // Try strict UTF-8; on any malformed input assume Shift-JIS.
        val decoder = Charset.forName("UTF-8").newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        return try {
            decoder.decode(ByteBuffer.wrap(bytes))
            Charset.forName("UTF-8")
        } catch (_: Exception) {
            SHIFT_JIS
        }
    }

    fun detectEncoding(file: File): Charset = detectEncoding(file.readBytes())
}
