package erajvm.parser.csvloader

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

/**
 * Detects a CSV file's encoding the way Emuera's `EncodingHandler` does
 * (`Runtime/Utils/EncodingHandler.cs`):
 *
 * - UTF-8 BOM (`EF BB BF`) → UTF-8
 * - Otherwise try strict UTF-8; on any invalid byte sequence fall back to
 *   Shift-JIS (Windows code page 932), since era games ship CSVs in Shift-JIS.
 */
object EncodingHandler {
    val UTF8 = StandardCharsets.UTF_8
    val SHIFT_JIS: Charset = Charset.forName("Shift_JIS")

    private val UTF8_BOM = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())

    /** Detects [path]'s encoding from its BOM and byte validity. */
    fun detect(path: Path): Charset {
        val bytes = Files.readAllBytes(path)
        if (bytes.size >= 3 &&
            bytes[0] == UTF8_BOM[0] && bytes[1] == UTF8_BOM[1] && bytes[2] == UTF8_BOM[2]) {
            return UTF8
        }
        return if (isValidUtf8(bytes)) UTF8 else SHIFT_JIS
    }

    private fun isValidUtf8(bytes: ByteArray): Boolean {
        val decoder = UTF8.newDecoder()
        decoder.onMalformedInput(CodingErrorAction.REPORT)
        decoder.onUnmappableCharacter(CodingErrorAction.REPORT)
        return try {
            decoder.decode(ByteBuffer.wrap(bytes))
            true
        } catch (_: CharacterCodingException) {
            false
        }
    }
}
