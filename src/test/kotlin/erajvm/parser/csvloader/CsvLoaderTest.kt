package erajvm.parser.csvloader

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit.SECONDS

/** CSV loader: encoding detection, parsing, CHARA/ITEM/SKILL name tables — tasks 8.1–8.3, 8.6. */
@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class CsvLoaderTest {

    private fun tempDir(): Path = Files.createTempDirectory("csvtest")

    private fun write(dir: Path, name: String, content: String, charset: Charset = StandardCharsets.UTF_8) {
        val file = dir.resolve(name)
        Files.writeString(file, content, charset)
    }

    // ---------- 8.1: encoding detection ----------

    @Test
    fun detectsUtf8Bom() {
        val dir = tempDir()
        write(dir, "BOM.CSV", "﻿0,アイテム")

        assertEquals(StandardCharsets.UTF_8, EncodingHandler.detect(dir.resolve("BOM.CSV")))
    }

    @Test
    fun detectsPlainUtf8() {
        val dir = tempDir()
        write(dir, "PLAIN.CSV", "0,Longsword")

        assertEquals(StandardCharsets.UTF_8, EncodingHandler.detect(dir.resolve("PLAIN.CSV")))
    }

    @Test
    fun fallsBackToShiftJis() {
        val dir = tempDir()
        // Shift-JIS bytes that are invalid as UTF-8.
        val sjis = "0,ソード".toByteArray(EncodingHandler.SHIFT_JIS)
        assertEquals("0,ソード", String(sjis, EncodingHandler.SHIFT_JIS)) // sanity
        Files.write(dir.resolve("SJIS.CSV"), sjis)

        val detected = EncodingHandler.detect(dir.resolve("SJIS.CSV"))
        assertEquals(EncodingHandler.SHIFT_JIS, detected)
        assertEquals("0,ソード", String(sjis, detected))
    }

    // ---------- 8.2: CSV parser ----------

    @Test
    fun parsesSimpleRows() {
        val rows = CsvParser().parse("0,Longsword\n1,Shield\n")

        assertEquals(listOf(listOf("0", "Longsword"), listOf("1", "Shield")), rows)
    }

    @Test
    fun parsesQuotedFieldWithComma() {
        val rows = CsvParser().parse("0,\"Sword, of fire\"\n1,Shield\n")

        assertEquals(listOf(listOf("0", "Sword, of fire"), listOf("1", "Shield")), rows)
    }

    @Test
    fun parsesEscapedQuotes() {
        val rows = CsvParser().parse("0,\"He said \"\"hi\"\"\"\n")

        assertEquals(listOf(listOf("0", "He said \"hi\"")), rows)
    }

    @Test
    fun variableColumnCounts() {
        val rows = CsvParser().parse("0,Longsword\n1,\n2,Dagger,sharp,metal\n")

        assertEquals(3, rows.size)
        assertEquals(listOf("0", "Longsword"), rows[0])
        assertEquals(listOf("1", ""), rows[1])
        assertEquals(listOf("2", "Dagger", "sharp", "metal"), rows[2])
    }

    @Test
    fun parsesMultilineQuotedField() {
        val rows = CsvParser().parse("0,\"line1\nline2\"\n1,Shield\n")

        assertEquals(listOf(listOf("0", "line1\nline2"), listOf("1", "Shield")), rows)
    }

    @Test
    fun parsesFileWithDetectedEncoding() {
        val dir = tempDir()
        write(dir, "ITEM.CSV", "0,Longsword\n1,ソード\n")

        val rows = CsvParser().parseFile(dir.resolve("ITEM.CSV"))
        assertEquals(listOf(listOf("0", "Longsword"), listOf("1", "ソード")), rows)
    }

    // ---------- 8.3: name tables ----------

    @Test
    fun simpleTableBidirectional() {
        val dir = tempDir()
        write(dir, "ITEM.CSV", "0,Longsword\n1,Shield\n2,ソード\n")

        val tables = CsvNameTables()
        tables.loadSimpleTable("ITEM", dir.resolve("ITEM.CSV"))

        assertEquals("Longsword", tables.indexToName("ITEM", 0))
        assertEquals("ソード", tables.indexToName("ITEM", 2))
        assertEquals(1, tables.nameToIndex("ITEM", "Shield"))
        assertNull(tables.indexToName("ITEM", 99))
        assertNull(tables.nameToIndex("ITEM", "Nothing"))
        assertEquals(setOf("ITEM"), tables.tables)
        assertEquals(3, tables.size("ITEM"))
    }

    @Test
    fun charaTableNoNameBlocks() {
        val dir = tempDir()
        write(dir, "CHARA.CSV", """
            NO,0
            NAME,Taro
            CALLNAME,太郎
            NO,1
            NAME,Hanako
        """.trimIndent() + "\n")

        val tables = CsvNameTables()
        tables.loadCharaTable(dir.resolve("CHARA.CSV"))

        assertEquals("Taro", tables.indexToName("CHARA", 0))
        assertEquals("Hanako", tables.indexToName("CHARA", 1))
        assertEquals(0, tables.nameToIndex("CHARA", "Taro"))
        assertEquals(1, tables.nameToIndex("CHARA", "Hanako"))
        assertNull(tables.nameToIndex("CHARA", "太郎")) // CALLNAME is not registered
        assertEquals(2, tables.size("CHARA"))
    }

    @Test
    fun loadNameTablesFromDirectory() {
        val dir = tempDir()
        write(dir, "CHARA.CSV", "NO,7\nNAME,Yuna\n")
        write(dir, "ITEM.CSV", "0,Potion\n")
        write(dir, "SKILL.CSV", "0,Heal\n1,Fire\n")

        val tables = loadNameTables(dir)

        assertEquals("Yuna", tables.indexToName("CHARA", 7))
        assertEquals("Potion", tables.indexToName("ITEM", 0))
        assertEquals("Fire", tables.indexToName("SKILL", 1))
        assertEquals(7, tables.nameToIndex("CHARA", "Yuna"))
        assertTrue(tables.tables.containsAll(setOf("CHARA", "ITEM", "SKILL")))
    }

    @Test
    fun missingDirectoryYieldsEmptyTables() {
        val tables = loadNameTables(tempDir().resolve("no-such-dir"))

        assertTrue(tables.tables.isEmpty())
        assertNull(tables.indexToName("ITEM", 0))
    }

    @Test
    fun unknownTableIsEmpty() {
        val tables = CsvNameTables()
        assertNull(tables.indexToName("NOPE", 0))
        assertNull(tables.nameToIndex("NOPE", "x"))
        assertEquals(0, tables.size("NOPE"))
    }
}
