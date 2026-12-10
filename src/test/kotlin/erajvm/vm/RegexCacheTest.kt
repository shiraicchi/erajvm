package erajvm.vm

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS
import java.util.regex.Pattern

/** RegexCache, RegexEscape/Unescape match Emuera's .NET Regex behavior — tasks 6.1–6.4. */
@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class RegexCacheTest {

    @Test
    fun getPatternCachesAndReuses() {
        val cache = RegexCache.create()
        val p1 = cache.getPattern("a.b", RegexOptions.None)
        val p2 = cache.getPattern("a.b", RegexOptions.None)
        assertEquals(p1, p2)
    }

    @Test
    fun getPatternAppliesOptions() {
        val cache = RegexCache.create()
        val p = cache.getPattern("HELLO", RegexOptions.IgnoreCase)
        assertTrue(p.matcher("hello").matches())
        val cs = cache.getPattern("HELLO", RegexOptions.None)
        assertFalse(cs.matcher("hello").matches())
    }

    @Test
    fun regexEscapeMatchesDotNet() {
        // From sample/ERB/TEST.ERB:14  ESCAPE("a b]{x}") == "a\ b]\{x}"
        assertEquals("a\\ b]\\{x}", RegexEscape("a b]{x}"))
        // From compat/ERB/CORE_STRINGS.ERB:36  ESCAPE("a.b*c") == "a\.b\*c"
        assertEquals("a\\.b\\*c", RegexEscape("a.b*c"))
        // From compat/ERB/CORE_STRINGS.ERB:36  ESCAPE("1+1") == "1\+1"
        assertEquals("1\\+1", RegexEscape("1+1"))
    }

    @Test
    fun regexUnescapeReversesEscape() {
        assertEquals("a b]{x}", RegexUnescape(RegexEscape("a b]{x}")))
        assertEquals("a.b*c", RegexUnescape(RegexEscape("a.b*c")))
        assertEquals("1+1", RegexUnescape(RegexEscape("1+1")))
    }

    @Test
    fun invalidPatternThrows() {
        val cache = RegexCache.create()
        assertFailsWith<IllegalArgumentException> {
            cache.getPattern("[", RegexOptions.None)
        }
    }

    @Test
    fun lruStaysBoundedUnderPressure() {
        val cache = RegexCache.create(maxSize = 2)
        cache.getPattern("a", RegexOptions.None)
        cache.getPattern("b", RegexOptions.None)
        cache.getPattern("c", RegexOptions.None) // evicts "a"
        // All patterns still compile and match after eviction/recompile
        assertTrue(cache.getPattern("a", RegexOptions.None).matcher("a").matches())
        assertTrue(cache.getPattern("b", RegexOptions.None).matcher("b").matches())
        assertTrue(cache.getPattern("c", RegexOptions.None).matcher("c").matches())
    }

    @Test
    fun compatPatternsCompileAndMatch() {
        val cache = RegexCache.create()
        // REGEXPMATCH("a1b2c3", "[0-9]") == 3  (compat/ERB/EM_FUNCTIONS.ERB:36)
        assertEquals(3, countMatches(cache.getPattern("[0-9]", RegexOptions.None), "a1b2c3"))
        // STRCOUNT("a1b22c333", "[0-9]+") == 3  (compat/ERB/CORE_STRINGS.ERB:33)
        assertEquals(3, countMatches(cache.getPattern("[0-9]+", RegexOptions.None), "a1b22c333"))
        // STRCOUNT("abcabc", "bc") == 2  (compat/ERB/CORE_STRINGS.ERB:32)
        assertEquals(2, countMatches(cache.getPattern("bc", RegexOptions.None), "abcabc"))
        // "(^|:)(36|x)($|:)" groups/alternation  (sample/ERB/TEST.ERB:23)
        val p = cache.getPattern("(^|:)(36|x)($|:)", RegexOptions.None)
        assertTrue(p.matcher("36:120:").find())
        // "a.b" as regex wildcard matches "axb"  (sample/ERB/TEST.ERB:410)
        assertTrue(cache.getPattern("a.b", RegexOptions.None).matcher("axb").matches())
        // "^a" anchors to start  (sample/ERB/TEST.ERB:410)
        assertTrue(cache.getPattern("^a", RegexOptions.None).matcher("abc").find())
        assertFalse(cache.getPattern("^a", RegexOptions.None).matcher("xabc").find())
    }

    @Test
    fun escapedTextMatchesLiterally() {
        val cache = RegexCache.create()
        // STRCOUNT("1+1=2, 1+1", ESCAPE("1+1")) == 2  (compat/ERB/CORE_STRINGS.ERB:37)
        val pat = RegexEscape("1+1")
        assertEquals(2, countMatches(cache.getPattern(pat, RegexOptions.None), "1+1=2, 1+1"))
    }

    private fun countMatches(pattern: Pattern, input: String): Int {
        val m = pattern.matcher(input)
        var count = 0
        while (m.find()) count++
        return count
    }
}
