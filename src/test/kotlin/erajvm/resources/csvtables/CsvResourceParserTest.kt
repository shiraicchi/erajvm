package erajvm.resources.csvtables

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.Timeout.ThreadMode.SEPARATE_THREAD
import java.io.File

@Timeout(value = 30, unit = java.util.concurrent.TimeUnit.SECONDS, threadMode = SEPARATE_THREAD)
class CsvResourceParserTest {

    private val testDir = File("src/test/resources/erajvm/resources/csvtables")

    @Test
    fun parsesGraphicsCsv() {
        val rows = CsvResourceParser.parseFile(File(testDir, "graphics.csv"))
        val table = CsvResourceParser.parseGraphics(rows)

        assertEquals(3, table.size)
        val r1 = table[1] ?: error("missing id 1")
        assertEquals("chara.png", r1.file)
        assertEquals(GraphicType.SPRITE, r1.type)
        assertEquals(64, r1.width)
        assertEquals(64, r1.height)

        val r2 = table[2] ?: error("missing id 2")
        assertEquals("background.png", r2.file)
        assertEquals(GraphicType.BACKGROUND, r2.type)
        assertEquals(800, r2.width)
        assertEquals(600, r2.height)

        val r3 = table[3] ?: error("missing id 3")
        assertEquals("item.png", r3.file)
        assertEquals(GraphicType.SPRITE, r3.type)
        assertNull(r3.width)
        assertNull(r3.height)
    }

    @Test
    fun parsesSoundCsv() {
        val rows = CsvResourceParser.parseFile(File(testDir, "sound.csv"))
        val table = CsvResourceParser.parseSounds(rows)

        assertEquals(3, table.size)
        val bgm = table[1] ?: error("missing id 1")
        assertEquals("bgm.ogg", bgm.file)
        assertEquals(SoundType.BGM, bgm.type)
        assertEquals(100, bgm.volume)
        assertTrue(bgm.loop)

        val se = table[10] ?: error("missing id 10")
        assertEquals("se.wav", se.file)
        assertEquals(SoundType.SE, se.type)
        assertEquals(80, se.volume)
        assertTrue(!se.loop)
    }

    @Test
    fun parsesFontCsv() {
        val rows = CsvResourceParser.parseFile(File(testDir, "font.csv"))
        val table = CsvResourceParser.parseFonts(rows)

        assertEquals(2, table.size)
        val f1 = table[1] ?: error("missing id 1")
        assertEquals("MS Gothic", f1.name)
        assertEquals(12, f1.size)
        assertEquals(FontStyle.REGULAR, f1.style)

        val f2 = table[2] ?: error("missing id 2")
        assertEquals("ＭＳ ゴシック", f2.name)
        assertEquals(16, f2.size)
        assertEquals(FontStyle.BOLD, f2.style)
    }

    @Test
    fun buildTablesHasReverseNameLookups() {
        val gRows = CsvResourceParser.parseFile(File(testDir, "graphics.csv"))
        val sRows = CsvResourceParser.parseFile(File(testDir, "sound.csv"))
        val fRows = CsvResourceParser.parseFile(File(testDir, "font.csv"))
        val tables = CsvResourceParser.buildTables(gRows, sRows, fRows)

        assertEquals(1, tables.graphicId("chara.png"))
        assertEquals(2, tables.graphicId("background.png"))
        assertNull(tables.graphicId("missing.png"))

        assertEquals(1, tables.soundId("bgm.ogg"))
        assertEquals(10, tables.soundId("se.wav"))
        assertNull(tables.soundId("missing.wav"))

        assertEquals(1, tables.fontId("MS Gothic"))
        assertEquals(2, tables.fontId("ＭＳ ゴシック"))
        assertNull(tables.fontId("Missing Font"))
    }

    @Test
    fun handlesQuotedFieldsWithCommas() {
        val content = """ID,FileName,Type
1,"chara, v2.png",sprite
2,"plain.png",sprite
"""
        val rows = CsvResourceParser.parse(content)
        assertEquals(2, rows.size)
        assertEquals("chara, v2.png", rows[0]["FileName"])
        assertEquals("plain.png", rows[1]["FileName"])
    }

    @Test
    fun skipsCommentsAndBlankLines() {
        val content = """; comment line
ID,FileName

1,chara.png
# another comment
2,item.png
"""
        val rows = CsvResourceParser.parse(content)
        assertEquals(2, rows.size)
        assertEquals("chara.png", rows[0]["FileName"])
        assertEquals("item.png", rows[1]["FileName"])
    }

    @Test
    fun readsColumnsByNameRegardlessOfOrder() {
        val content = """FileName,ID,Type
chara.png,1,sprite
"""
        val rows = CsvResourceParser.parse(content)
        val table = CsvResourceParser.parseGraphics(rows)
        assertEquals(1, table.size)
        assertEquals("chara.png", table[1]!!.file)
    }
}
