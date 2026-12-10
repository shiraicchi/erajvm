package erajvm.parser.erbloader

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

/** ERB loader: two-phase loading, preprocessor directives, label collection — tasks 6.1–6.8. */
@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ErbLoaderTest {

    private fun tempDir(): Path = Files.createTempDirectory("erbtest")

    private fun write(dir: Path, name: String, content: String) {
        val file = dir.resolve(name)
        Files.writeString(file, content, StandardCharsets.UTF_8)
    }

    // ---------- 6.1 / 6.2: load game dir, collect labels ----------

    @Test
    fun collectsAtLabels() {
        val dir = tempDir()
        write(dir, "A.ERB", """
            @START
            SET A, 1
            @END
            PRINTL
        """.trimIndent())

        val result = ErbLoader().load(dir)

        val start = result.labels.getLabel("START")
        assertNotNull(start)
        assertEquals("START", start!!.name)
        assertEquals("A.ERB", start.file)
        assertEquals(1, start.line)
        assertFalse(start.isFunction)

        val end = result.labels.getLabel("END")
        assertNotNull(end)
        assertEquals(3, end.line)
    }

    @Test
    fun loadsFilesInSortedOrder() {
        val dir = tempDir()
        write(dir, "B.ERB", "@FROM_B")
        write(dir, "A.ERB", "@FROM_A")

        val result = ErbLoader().load(dir)

        val a = result.labels.getLabel("FROM_A")
        val b = result.labels.getLabel("FROM_B")
        assertNotNull(a)
        assertNotNull(b)
        assertTrue(a.file == "A.ERB" && b.file == "B.ERB")
    }

    // ---------- 6.7: FUNCTION definitions ----------

    @Test
    fun marksLabelAsFunction() {
        val dir = tempDir()
        write(dir, "A.ERB", """
            @MUFUNC
            FUNC MUFUNC(X)
                SET X, 1
            ENDFUNC
        """.trimIndent())

        val result = ErbLoader().load(dir)
        val label = result.labels.getLabel("MUFUNC")
        assertNotNull(label)
        assertTrue(label!!.isFunction, "MUFUNC should be marked as a function label")
    }

    @Test
    fun functionSourcesPreparedForPhase2() {
        val dir = tempDir()
        write(dir, "A.ERB", """
            @MUFUNC
            FUNC MUFUNC(X)
                SET X, 1
            ENDFUNC
            @PLAIN_LABEL
            SET A, 1
        """.trimIndent())

        val result = ErbLoader().load(dir)

        assertTrue(result.functions.containsKey("MUFUNC"))
        assertFalse(result.functions.containsKey("PLAIN_LABEL"))
        assertEquals("MUFUNC", result.functions["MUFUNC"]!!.name)
    }

    // ---------- 6.4: [SKIPSTART]/[SKIPEND] ----------

    @Test
    fun skipstartSkipendOmitsLabels() {
        val dir = tempDir()
        write(dir, "A.ERB", """
            @OUTSIDE
            [SKIPSTART]
            @INSIDE_SKIPPED
            [SKIPEND]
            @AFTER
        """.trimIndent())

        val result = ErbLoader().load(dir)

        assertNotNull(result.labels.getLabel("OUTSIDE"))
        assertNull(result.labels.getLabel("INSIDE_SKIPPED"))
        assertNotNull(result.labels.getLabel("AFTER"))
    }

    @Test
    fun nestedSkipstartSkipend() {
        val dir = tempDir()
        write(dir, "A.ERB", """
            [SKIPSTART]
            [SKIPSTART]
            @DEEP
            [SKIPEND]
            @MID
            [SKIPEND]
            @OUT
        """.trimIndent())

        val result = ErbLoader().load(dir)

        assertNull(result.labels.getLabel("DEEP"))
        assertNull(result.labels.getLabel("MID"))
        assertNotNull(result.labels.getLabel("OUT"))
    }

    // ---------- 6.5: [IF]/[ELSE]/[ENDIF] with #DEFINE ----------

    @Test
    fun ifDefinedIncludesBlock() {
        val dir = tempDir()
        write(dir, "A.ERB", """
            #DEFINE DEBUG 1
            [IF DEBUG]
            @DEBUG_LABEL
            [ENDIF]
            [IF NODEBUG]
            @NODEBUG_LABEL
            [ENDIF]
        """.trimIndent())

        val result = ErbLoader().load(dir)

        assertNotNull(result.labels.getLabel("DEBUG_LABEL"))
        assertNull(result.labels.getLabel("NODEBUG_LABEL"))
    }

    @Test
    fun ifElseTogglesBlock() {
        val dir = tempDir()
        write(dir, "A.ERB", """
            #DEFINE FLAG
            [IF FLAG]
            @FLAG_TRUE
            [ELSE]
            @FLAG_FALSE
            [ENDIF]
            [IF NODEBUG]
            @NODEBUG_LABEL
            [ENDIF]
        """.trimIndent())

        val result = ErbLoader().load(dir)

        assertNotNull(result.labels.getLabel("FLAG_TRUE"))
        assertNull(result.labels.getLabel("FLAG_FALSE"))
        assertNull(result.labels.getLabel("NODEBUG_LABEL"))
    }

    // ---------- 6.3: @INCLUDE / #INCLUDE ----------

    @Test
    fun hashIncludeProcessesIncludedFile() {
        val dir = tempDir()
        write(dir, "A.ERB", """
            @MAIN
            #INCLUDE "B.ERB"
        """.trimIndent())
        write(dir, "B.ERB", "@FROM_INCLUDE")

        val result = ErbLoader().load(dir)

        assertNotNull(result.labels.getLabel("MAIN"))
        assertNotNull(result.labels.getLabel("FROM_INCLUDE"))
    }

    @Test
    fun includeReportsMissingFile() {
        val dir = tempDir()
        write(dir, "A.ERB", """
            @MAIN
            #INCLUDE "MISSING.ERB"
        """.trimIndent())

        val result = ErbLoader().load(dir)

        assertTrue(result.errors.any { it.contains("INCLUDE not found") })
    }

    // ---------- two-phase design ----------

    @Test
    fun loadResultHasLabelsAndFunctions() {
        val dir = tempDir()
        write(dir, "A.ERB", """
            @FUNC1
            FUNC FUNC1()
                SET A, 1
            ENDFUNC
            @LABEL2
            SET B, 2
        """.trimIndent())

        val result = ErbLoader().load(dir)

        assertNotNull(result.labels)
        assertEquals(2, result.labels.count)
        assertEquals(1, result.functions.size)
        assertTrue(result.functions.containsKey("FUNC1"))
    }

    @Test
    fun systemErbsLoadedBeforeGameErbs() {
        val sysDir = tempDir()
        val gameDir = tempDir()
        write(sysDir, "SYS.ERB", "@SYS_LABEL")
        write(gameDir, "GAME.ERB", "@GAME_LABEL")

        val result = ErbLoader(systemErbDir = sysDir).load(gameDir)

        assertNotNull(result.labels.getLabel("SYS_LABEL"))
        assertNotNull(result.labels.getLabel("GAME_LABEL"))
    }

    @Test
    fun noErrorsForCleanErb() {
        val dir = tempDir()
        write(dir, "A.ERB", """
            @START
            SET A, 1
            PRINTL
        """.trimIndent())

        val result = ErbLoader().load(dir)
        assertTrue(result.errors.isEmpty())
    }
}
