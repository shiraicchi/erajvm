package erajvm.vm

import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import org.junit.jupiter.api.Timeout

/** VariableSize.CSV and GAMEBASE.CSV loading (task 3.8). */
@Timeout(value = 30, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class CsvVariableLoaderTest {

    private fun tempDir(): File = File(java.lang.System.getProperty("java.io.tmpdir"))

    private fun writeTempFile(name: String, content: String): File {
        val file = File(tempDir(), name)
        file.writeText(content)
        return file
    }

    // ---- VariableSize.CSV ----

    @Test
    fun missingVariableSizeCsvKeepsDefaults() {
        val (sizes, chara) = loadVariableSizeCsv("${tempDir()}/does-not-exist.csv")
        val defaultSizes = VariableSizes.defaults()
        val defaultChara = CharacterArraySizes.defaults()
        assertEquals(defaultSizes.intArray.contentToString(), sizes.intArray.contentToString())
        assertEquals(defaultSizes.strArray.contentToString(), sizes.strArray.contentToString())
        assertEquals(defaultSizes.csvStrArray.contentToString(), sizes.csvStrArray.contentToString())
        assertEquals(defaultChara.intArrayLengths.contentToString(), chara.intArrayLengths.contentToString())
    }

    @Test
    fun variableSizeCsvOverrides1DIntegerArray() {
        val file = writeTempFile("VariableSizeTest.csv", """
            ; comment line
            DAY,1500
            FLAG,20000

            MONEY,500
        """.trimIndent())

        val (sizes, _) = loadVariableSizeCsv(file.absolutePath)
        assertEquals(1500, sizes.intArray[VariableCode.DAY.index])
        assertEquals(20000, sizes.intArray[VariableCode.FLAG.index])
        assertEquals(500, sizes.intArray[VariableCode.MONEY.index])
        // untouched entries keep defaults
        assertEquals(1000, sizes.intArray[VariableCode.A.index])
    }

    @Test
    fun variableSizeCsvOverrides1DStringArray() {
        val file = writeTempFile("VariableSizeStrTest.csv", "STR,50000")

        val (sizes, _) = loadVariableSizeCsv(file.absolutePath)
        assertEquals(50000, sizes.strArray[VariableCode.STR.index])
    }

    @Test
    fun variableSizeCsvOverridesCharacterArray() {
        val file = writeTempFile("VariableSizeChara.csv", "TALENT,2000")

        val (_, chara) = loadVariableSizeCsv(file.absolutePath)
        assertEquals(2000, chara.intArrayLengths[VariableCode.TALENT.index])
    }

    @Test
    fun variableSizeCsvOverrides2DArray() {
        val file = writeTempFile("VariableSize2D.csv", "DA,50,75")

        val (sizes, _) = loadVariableSizeCsv(file.absolutePath)
        val (rows, cols) = unpack2D(sizes.intArray2D[VariableCode.DA.index])
        assertEquals(50, rows)
        assertEquals(75, cols)
    }

    @Test
    fun variableSizeCsvSkipsNonArrayVariable() {
        val file = writeTempFile("VariableSizeScalar.csv", "ISASSI,500")

        val (sizes, _) = loadVariableSizeCsv(file.absolutePath)
        // ISASSI is a scalar character int; nothing in VariableSizes changed
        assertEquals(1000, sizes.intArray[VariableCode.DAY.index])
    }

    @Test
    fun variableSizeCsvSkipsCalcVariable() {
        val file = writeTempFile("VariableSizeCalc.csv", "RAND,500")

        val (sizes, _) = loadVariableSizeCsv(file.absolutePath)
        assertEquals(625, sizes.intArray[VariableCode.RANDDATA.index])
    }

    @Test
    fun variableSizeCsvSkipsUnknownName() {
        val file = writeTempFile("VariableSizeUnknown.csv", "NOTAVAR,500")

        val (sizes, _) = loadVariableSizeCsv(file.absolutePath)
        assertEquals(1000, sizes.intArray[VariableCode.DAY.index])
    }

    @Test
    fun variableSizeCsvOverridesCsvStrArray() {
        val file = writeTempFile("VariableSizeCsvStr.csv", "ITEMNAME,2500")

        val (sizes, _) = loadVariableSizeCsv(file.absolutePath)
        assertEquals(2500, sizes.csvStrArray[VariableCode.ITEMNAME.index])
    }

    // ---- GAMEBASE.CSV ----

    @Test
    fun missingGameBaseCsvReturnsDefaults() {
        val base = loadGameBaseCsv("${tempDir()}/does-not-exist.csv")
        assertEquals(GameBase(), base)
    }

    @Test
    fun gameBaseCsvPopulatesFields() {
        val file = writeTempFile("GameBaseTest.csv", """
            コード,7153
            バージョン,proto
            タイトル,My Game
            作者,Author Name
            製作年,2024
            追加情報,A test game
            ウィンドウタイトル,My Game Window
            最初からいるキャラ,3
            アイテムなし,5
            バージョン違い認める,100
            動作に必要なEmueraのバージョン,1.727.0.0
            バージョン情報URL,https://example.com/update
            バージョン名,v1.0
        """.trimIndent())

        val base = loadGameBaseCsv(file.absolutePath)
        assertEquals(7153L, base.code)
        assertEquals("proto", base.version)
        assertEquals(false, base.versionDefined) // "proto" is not a number
        assertEquals("My Game", base.title)
        assertEquals("Author Name", base.author)
        assertEquals("2024", base.year)
        assertEquals("A test game", base.detail)
        assertEquals("My Game Window", base.windowTitle)
        assertEquals(3L, base.defaultCharacter)
        assertEquals(5L, base.defaultNoItem)
        assertEquals(100L, base.compatibleMinVersion)
        assertEquals("1.727.0.0", base.compatibleEmueraVer)
        assertEquals("https://example.com/update", base.updateCheckUrl)
        assertEquals("v1.0", base.versionName)
    }

    @Test
    fun gameBaseCsvNumericVersionMarksDefined() {
        val file = writeTempFile("GameBaseVersion.csv", "バージョン,1000")
        val base = loadGameBaseCsv(file.absolutePath)
        assertEquals("1000", base.version)
        assertEquals(true, base.versionDefined)
    }

    @Test
    fun gameBaseCsvIgnoresUnknownKeys() {
        val file = writeTempFile("GameBaseUnknown.csv", "UnknownKey,some value")
        val base = loadGameBaseCsv(file.absolutePath)
        assertEquals(GameBase(), base)
    }

    // ---- VariableCode indices match Emuera ----

    @Test
    fun variableCodeIndicesMatchEmuera() {
        // 1D integer array group indices (low 16 bits)
        assertEquals(0x00, VariableCode.DAY.index)
        assertEquals(0x01, VariableCode.MONEY.index)
        assertEquals(0x03, VariableCode.FLAG.index)
        assertEquals(0x1E, VariableCode.A.index)
        assertEquals(0x37, VariableCode.Z.index)
        assertEquals(0x3C, VariableCode.ITEMPRICE.index)
        assertEquals(0x3D, VariableCode.LOCAL.index)
        assertEquals(0x3E, VariableCode.ARG.index)
        assertEquals(0x3F, VariableCode.GLOBAL.index)
        assertEquals(0x40, VariableCode.RANDDATA.index)

        // 1D string array group indices
        assertEquals(0x00, VariableCode.SAVESTR.index)
        assertEquals(0x01, VariableCode.STR.index)
        assertEquals(0x02, VariableCode.RESULTS.index)
        assertEquals(0x06, VariableCode.TSTR.index)

        // Character data integer array indices
        assertEquals(0x00, VariableCode.BASE.index)
        assertEquals(0x02, VariableCode.ABL.index)
        assertEquals(0x03, VariableCode.TALENT.index)
        assertEquals(0x14, VariableCode.TCVAR.index)

        // Character data string array indices
        assertEquals(0x00, VariableCode.NAME.index)
        assertEquals(0x03, VariableCode.MASTERNAME.index)
        assertEquals(0x00, VariableCode.CSTR.index)

        // 2D array indices
        assertEquals(0x00, VariableCode.CDFLAG.index)
        assertEquals(0x01, VariableCode.DA.index)

        // 3D array indices
        assertEquals(0x00, VariableCode.TA.index)

        // CALC indices
        assertEquals(0x00, VariableCode.RAND.index)
        assertEquals(0x01, VariableCode.CHARANUM.index)
        assertEquals(0x00, VariableCode.GAMEBASE_AUTHOR.index)
        assertEquals(0x04, VariableCode.GAMEBASE_AUTHER.index)
        assertEquals(0x07, VariableCode.__LINE__.index)
        assertEquals(0x09, VariableCode.__INT_MAX__.index)

        // CSV NAME array indices
        assertEquals(0x00, VariableCode.ABLNAME.index)
        assertEquals(0x06, VariableCode.ITEMNAME.index)
        assertEquals(0x1C, VariableCode.MONEYNAME.index)

        // User-defined variable indices
        assertEquals(0xFC, VariableCode.CVAR.index)
        assertEquals(0xFD, VariableCode.REF.index)
        assertEquals(0xFE, VariableCode.VAR.index)
    }

    // ---- Group size constants match Emuera ----

    @Test
    fun variableGroupSizesMatchEmuera() {
        assertEquals(0x41, COUNT_INTEGER_ARRAY)
        assertEquals(0x07, COUNT_STRING_ARRAY)
        assertEquals(0x06, COUNT_INTEGER_ARRAY_2D)
        assertEquals(0x02, COUNT_INTEGER_ARRAY_3D)
        assertEquals(0x02, COUNT_CHARACTER_INTEGER)
        assertEquals(0x04, COUNT_CHARACTER_STRING)
        assertEquals(0x54, COUNT_CHARACTER_INTEGER_ARRAY)
        assertEquals(0x01, COUNT_CHARACTER_STRING_ARRAY)
        assertEquals(0x01, COUNT_CHARACTER_INTEGER_ARRAY_2D)
        assertEquals(0x1D, COUNT_CSV_STRING_ARRAY_1D)
    }
}
