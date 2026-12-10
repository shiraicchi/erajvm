package erajvm.parser.erhloader

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit.SECONDS

/** ERH loader: #DEFINE, #DIM/#DIMS, .ERD includes, IdentifierDictionary — tasks 7.1–7.6. */
@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ErhLoaderTest {

    private fun tempDir(): Path = Files.createTempDirectory("erhtest")

    private fun write(dir: Path, name: String, content: String) {
        val file = dir.resolve(name)
        Files.writeString(file, content, StandardCharsets.UTF_8)
    }

    // ---------- 7.1 / 7.2: #DEFINE macros, LinkedHashMap order ----------

    @Test
    fun parsesDefineIntValue() {
        val dir = tempDir()
        write(dir, "A.ERH", "#DEFINE MAXCHARA 10\n#DEFINE GREETING 20")

        val result = ErhLoader().load(dir)

        assertEquals("10", result.macros["MAXCHARA"]!!.value)
        assertEquals("20", result.macros["GREETING"]!!.value)
        assertEquals(2, result.macros.size)
    }

    @Test
    fun parsesDefineStringValue() {
        val dir = tempDir()
        write(dir, "A.ERH", "#DEFINE GREETING \"こんにちは\"")

        val result = ErhLoader().load(dir)

        assertEquals("\"こんにちは\"", result.macros["GREETING"]!!.value)
    }

    @Test
    fun macrosPreserveDefinitionOrder() {
        val dir = tempDir()
        write(dir, "A.ERH", "#DEFINE FIRST 1\n#DEFINE SECOND 2\n#DEFINE THIRD 3")

        val result = ErhLoader().load(dir)

        val names = result.macros.keys.toList()
        assertEquals(listOf("FIRST", "SECOND", "THIRD"), names)
    }

    @Test
    fun defineOverwritesPreviousValue() {
        val dir = tempDir()
        write(dir, "A.ERH", "#DEFINE FOO 1\n#DEFINE FOO 2")

        val result = ErhLoader().load(dir)

        assertEquals("2", result.macros["FOO"]!!.value)
        assertEquals(1, result.macros.size)
    }

    // ---------- 7.3: #DIM arrays with creation-order IDs ----------

    @Test
    fun parsesOneDimArray() {
        val dir = tempDir()
        write(dir, "A.ERH", "#DIM CHECKCOUNT")

        val result = ErhLoader().load(dir)

        val v = result.variables["CHECKCOUNT"]
        assertNotNull(v)
        assertFalse(v.isString)
        assertEquals(1, v.dimension)
        assertEquals(listOf(1), v.sizes.toList())
        assertEquals(0, v.arrayId)
    }

    @Test
    fun parsesBracketNotation1d() {
        val dir = tempDir()
        write(dir, "A.ERH", "#DIM ARR[5]")

        val result = ErhLoader().load(dir)

        val v = result.variables["ARR"]
        assertNotNull(v)
        assertEquals(1, v.dimension)
        assertEquals(listOf(5), v.sizes.toList())
        assertEquals(0, v.arrayId)
    }

    @Test
    fun parsesBracketNotation2d() {
        val dir = tempDir()
        write(dir, "A.ERH", "#DIM GRID[3][4]")

        val result = ErhLoader().load(dir)

        val v = result.variables["GRID"]
        assertNotNull(v)
        assertEquals(2, v.dimension)
        assertEquals(listOf(3, 4), v.sizes.toList())
        assertEquals(0, v.arrayId)
    }

    @Test
    fun parsesDimsStringArray() {
        val dir = tempDir()
        write(dir, "A.ERH", "#DIMS NAMES[10]")

        val result = ErhLoader().load(dir)

        val v = result.variables["NAMES"]
        assertNotNull(v)
        assertTrue(v.isString)
        assertEquals(1, v.dimension)
        assertEquals(listOf(10), v.sizes.toList())
    }

    @Test
    fun arrayIdsAssignedByCreationOrder() {
        val dir = tempDir()
        write(dir, "A.ERH", """
            #DIM FIRST
            #DIM SECOND[5]
            #DIM THIRD[2][3]
        """.trimIndent())

        val result = ErhLoader().load(dir)

        assertEquals(0, result.arrayIds["FIRST"])
        assertEquals(1, result.arrayIds["SECOND"])
        assertEquals(2, result.arrayIds["THIRD"])
    }

    @Test
    fun commaNotationSupported() {
        val dir = tempDir()
        write(dir, "A.ERH", "#DIM ARR, 5")

        val result = ErhLoader().load(dir)

        val v = result.variables["ARR"]
        assertNotNull(v)
        assertEquals(1, v.dimension)
        assertEquals(listOf(5), v.sizes.toList())
    }

    @Test
    fun commaNotation2d() {
        val dir = tempDir()
        write(dir, "A.ERH", "#DIM GRID, 3, 4")

        val result = ErhLoader().load(dir)

        val v = result.variables["GRID"]
        assertNotNull(v)
        assertEquals(2, v.dimension)
        assertEquals(listOf(3, 4), v.sizes.toList())
    }

    // ---------- 7.4: .ERD includes ----------

    @Test
    fun erdDataLoaded() {
        val dir = tempDir()
        write(dir, "A.ERH", "#DIM 盤面[3][4]")
        write(dir, "盤面@1.ERD", "0,上\n2,下\n")
        write(dir, "盤面@2.ERD", "1,左\n3,右\n")

        val result = ErhLoader().load(dir)

        val dim1 = result.erdData["盤面"]
        assertNotNull(dim1)
        assertEquals(2, dim1.size)
        assertEquals(ErdEntry(0, "上"), dim1[0])
        assertEquals(ErdEntry(2, "下"), dim1[1])
    }

    @Test
    fun multipleErhFilesLoadedInOrder() {
        val dir = tempDir()
        write(dir, "B.ERH", "#DIM FROM_B[5]")
        write(dir, "A.ERH", "#DIM FROM_A[3]")

        val result = ErhLoader().load(dir)

        assertNotNull(result.variables["FROM_A"])
        assertNotNull(result.variables["FROM_B"])
        assertEquals(0, result.arrayIds["FROM_A"])
        assertEquals(1, result.arrayIds["FROM_B"])
    }

    @Test
    fun missingErhFileReportsError() {
        val dir = tempDir()
        write(dir, "A.ERH", "#DEFINE FOO 1")

        val result = ErhLoader().load(dir.resolve("MISSING.ERH"))

        assertTrue(result.errors.any { it.contains("not found") })
    }

    // ---------- 7.5: IdentifierDictionary ----------

    @Test
    fun identifierDictionaryLookups() {
        val dir = tempDir()
        write(dir, "A.ERH", """
            #DEFINE MYMACRO 42
            #DIM MYARR[10]
        """.trimIndent())

        val result = ErhLoader().load(dir)

        assertTrue(result.macros.containsKey("MYMACRO"))
        assertEquals("42", result.macros["MYMACRO"]!!.value)
        assertTrue(result.variables.containsKey("MYARR"))
        assertEquals(0, result.arrayIds["MYARR"])
    }

    // ---------- 7.6: full load result ----------

    @Test
    fun loadResultHasAllParts() {
        val dir = tempDir()
        write(dir, "A.ERH", """
            #DEFINE MAX 100
            #DEFINE MSG "hello"
            #DIM COUNT[5]
            #DIM GRID[2][3]
        """.trimIndent())

        val result = ErhLoader().load(dir)

        assertEquals(2, result.macros.size)
        assertEquals(2, result.variables.size)
        assertEquals(2, result.arrayIds.size)
        assertTrue(result.errors.isEmpty())
    }

    @Test
    fun unrecognizedDirectiveReportsError() {
        val dir = tempDir()
        write(dir, "A.ERH", "#UNKNOWN something")

        val result = ErhLoader().load(dir)

        assertTrue(result.errors.any { it.contains("unrecognized") })
    }
}
