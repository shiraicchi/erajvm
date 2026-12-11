package erajvm.resources.fonts

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.backends.headless.HeadlessApplication
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.g2d.BitmapFont
import erajvm.resources.csvtables.FontRes
import erajvm.resources.csvtables.FontStyle
import erajvm.resources.csvtables.ResourceTables
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.Timeout.ThreadMode.SEPARATE_THREAD
import org.mockito.Mockito
import org.mockito.Mockito.mock

@TestInstance(PER_CLASS)
@Timeout(value = 120, unit = java.util.concurrent.TimeUnit.SECONDS, threadMode = SEPARATE_THREAD)
class FontManagerTest {

    private lateinit var app: HeadlessApplication

    private fun fontRes(id: Int, name: String, size: Int = 18, style: FontStyle = FontStyle.REGULAR): FontRes =
        FontRes(id = id, name = name, size = size, style = style)

    private fun tables(vararg fonts: FontRes): ResourceTables {
        val fontMap = fonts.associateBy { it.id }
        return ResourceTables(
            fonts = fontMap,
            fontsByName = fontMap.entries.associate { it.value.name to it.key },
        )
    }

    @BeforeAll
    fun setUp() {
        val listener = object : ApplicationAdapter() {}
        app = HeadlessApplication(listener, HeadlessApplicationConfiguration())
        // Headless backend leaves Gdx.gl / Gdx.gl20 null; stub them so Texture creation works.
        val gl = mock(GL20::class.java)
        Gdx.gl20 = gl
        Gdx.gl = gl
        Mockito.`when`(gl.glGenTexture()).thenReturn(1)

        FontManager.setTables(tables(
            fontRes(1, "BIZ UD Gothic", 18, FontStyle.REGULAR),
            fontRes(2, "BIZ UD Gothic", 24, FontStyle.BOLD),
        ))
    }

    @AfterAll
    fun tearDown() {
        FontManager.dispose()
        app.exit()
    }

    // --- 5.1 / 5.3: load + cache ---

    @Test
    fun getFontLoadsTtfAndReturnsBitmapFont() {
        val font = FontManager.getFont(1)
        assertNotNull(font)
        assertTrue(font is BitmapFont)
    }

    @Test
    fun getFontCachesByFileSizeStyle() {
        val f1 = FontManager.getFont(1)
        assertNotNull(f1)
        // Same id → same cached instance.
        assertTrue(f1 === FontManager.getFont(1), "same id/size/style should return cached instance")

        // Different size → different instance.
        FontManager.setTables(tables(fontRes(1, "BIZ UD Gothic", 24, FontStyle.REGULAR)))
        val f2 = FontManager.getFont(1)
        assertNotNull(f2)
        assertTrue(f1 !== f2, "different size should be a different instance")

        // Restore tables for the rest of the suite.
        FontManager.setTables(tables(
            fontRes(1, "BIZ UD Gothic", 18, FontStyle.REGULAR),
            fontRes(2, "BIZ UD Gothic", 24, FontStyle.BOLD),
        ))
    }

    @Test
    fun unknownFontIdReturnsNull() {
        assertNull(FontManager.getFont(999))
    }

    // --- 5.4: Japanese glyphs ---

    @Test
    fun fontHasJapaneseGlyphs() {
        val font = FontManager.getFont(1) ?: return
        val data = font.data
        // Hiragana あ (U+3042), Katakana ア (U+30A2), Kanji 日 (U+65E5).
        assertTrue(data.hasGlyph(0x3042.toChar()), "Hiragana あ should be generated")
        assertTrue(data.hasGlyph(0x30A2.toChar()), "Katakana ア should be generated")
        assertTrue(data.hasGlyph(0x65E5.toChar()), "Kanji 日 should be generated")
    }

    // --- 5.2: font discovery ---

    @Test
    fun resolveFontFileFindsSystemFont() {
        val path = FontManager.resolveFontFile("BIZ UD Gothic")
        assertNotNull(path)
        assertTrue(java.io.File(path).exists())
    }
}
