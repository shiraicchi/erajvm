package erajvm.vm

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

/**
 * Emuera save → EraJVM read → EraJVM write round trip against a save Emuera
 * itself wrote (`sample/save00.sav`, version 1808, ERA magic) — task 7.5.
 *
 * Gradle runs tests with the project root as the working directory, so the
 * reference save is read straight from `sample/`.
 */
@Timeout(value = 60, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class SaveRoundTripTest {

    private val original: ByteArray = File("sample/save00.sav").readBytes()

    @Test
    fun headerFieldsAndCharaCountSurviveTheRoundTrip() {
        val reader = EraBinaryReader.open(original)!!
        val document = reader.readDocument()
        assertTrue(reader.atEnd(), "the whole save was consumed")

        assertEquals(SaveFileType.Normal, document.fileType)
        assertEquals(4242L, document.gameCode)
        assertEquals(1002L, document.gameVersion)
        assertEquals("2026/12/08 00:57:09 0日目 霊夢", document.comment)
        assertEquals(3L, document.charaCount)
    }

    @Test
    fun resavedFileIsByteForByteIdentical() {
        val reader = EraBinaryReader.open(original)!!
        val document = reader.readDocument()
        assertTrue(reader.atEnd(), "the whole save was consumed")

        val resaved = writeSave(document)
        assertEquals(original.size, resaved.size, "size changed: " + firstDifference(original, resaved))
        assertTrue(original.contentEquals(resaved), "bytes differ: " + firstDifference(original, resaved))
    }

    @Test
    fun writingTheSameDocumentTwiceIsStable() {
        val document = EraBinaryReader.open(original)!!.readDocument()
        val first = writeSave(document)
        val second = writeSave(document)
        assertTrue(first.contentEquals(second), "writing twice is not stable: " + firstDifference(first, second))
    }

    @Test
    fun entrySequenceMatchesWhatEmueraWrote() {
        val document = EraBinaryReader.open(original)!!.readDocument()
        // One entry run per character closed by Eoc, then the game variables
        // section (which ends with its own EOF, not an Eoc).
        val parts = document.entries.splitOn(SaveEntry.Eoc)
        assertTrue(
            document.entries.count { it === SaveEntry.Eof } >= 2,
            "the variables section and Emuera-EM's extra section each end with EOF",
        )
        assertEquals(3, document.charaCount)
        assertEquals(document.charaCount!!.toInt() + 1, parts.size, "character runs plus the variables section")

        val variables = parts.last()
        assertEquals("DAY", (variables.first() as SaveEntry.Var).key)
        val variableNames = variables.filterIsInstance<SaveEntry.Var>().map { it.key }
        assertTrue("MONEY" in variableNames && "FLAG" in variableNames, "game variables")

        val names = parts.take(3).flatMap { it.filterIsInstance<SaveEntry.Var>() }.map { it.key }
        assertEquals("ISASSI", (parts.first().first() as SaveEntry.Var).key)
        assertTrue("BASE" in names && "TALENT" in names && "NAME" in names, "character variables")
    }

    /** "index N: expected 0xXX but was 0xYY" (and a little context), for a failure message. */
    private fun firstDifference(expected: ByteArray, actual: ByteArray): String {
        if (expected.size != actual.size) return "size ${expected.size} vs ${actual.size}"
        for (i in expected.indices) {
            if (expected[i] != actual[i]) {
                val from = (i - 4).coerceAtLeast(0)
                val to = (i + 5).coerceAtMost(expected.size)
                return "index $i: expected ${expected[i]} but was ${actual[i]} " +
                    "(expected …${expected.copyOfRange(from, to).joinToString(" ") { "%02x".format(it) }}…, " +
                    "actual …${actual.copyOfRange(from, to).joinToString(" ") { "%02x".format(it) }}…)"
            }
        }
        return "identical"
    }
}

private fun List<SaveEntry>.splitOn(marker: SaveEntry): List<List<SaveEntry>> {
    val parts = mutableListOf<List<SaveEntry>>()
    var current = mutableListOf<SaveEntry>()
    for (entry in this) {
        if (entry === marker) {
            parts += current
            current = mutableListOf()
        } else {
            current += entry
        }
    }
    if (current.isNotEmpty()) parts += current
    return parts
}