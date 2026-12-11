package erajvm.config

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ConfigKeyRegistryTest {

    @Test
    fun registrySizeMatchesEmueraConfigCode() {
        // Emuera's ConfigCode enum has 124 entries.
        assertEquals(124, ConfigKeyRegistry.size)
    }

    @Test
    fun allMetadataPopulated() {
        for (meta in ConfigKeyRegistry.all) {
            assertNotNull(meta.nameJa)
            assertNotNull(meta.nameEn)
            assertNotNull(meta.type)
            assertNotNull(meta.default)
            assertNotNull(meta.category)
            assertTrue(meta.nameJa.isNotBlank())
            assertTrue(meta.nameEn.isNotBlank())
        }
    }

    @Test
    fun lookupByOrdinalCode() {
        val meta = ConfigKeyRegistry.byCode(11)
        assertNotNull(meta)
        assertEquals(ConfigKey.WindowX, meta.code)
        assertEquals(760, meta.default)
        assertEquals(ConfigType.INT, meta.type)
    }

    @Test
    fun lookupByConfigKey() {
        val meta = ConfigKeyRegistry.byKey(ConfigKey.FontName)
        assertNotNull(meta)
        assertEquals("ＭＳ ゴシック", meta.default)
    }

    @Test
    fun lookupByJapaneseName() {
        val meta = ConfigKeyRegistry.byNameJa("ウィンドウ幅")
        assertNotNull(meta)
        assertEquals(ConfigKey.WindowX, meta.code)
    }

    @Test
    fun lookupByEnglishName() {
        val meta = ConfigKeyRegistry.byNameEn("Window width")
        assertNotNull(meta)
        assertEquals(ConfigKey.WindowX, meta.code)
    }

    @Test
    fun lookupIsCaseInsensitive() {
        val upper = ConfigKeyRegistry.byNameEn("WINDOW WIDTH")
        val lower = ConfigKeyRegistry.byNameEn("window width")
        assertNotNull(upper)
        assertNotNull(lower)
        assertEquals(upper.code, lower.code)
    }

    @Test
    fun enumKeysHaveAllowedValues() {
        val drawing = ConfigKeyRegistry.byKey(ConfigKey.TextDrawingMode)
        assertNotNull(drawing)
        assertEquals(ConfigType.ENUM, drawing.type)
        assertEquals(listOf("GRAPHICS", "TEXTRENDERER", "WINAPI"), drawing.enumValues)

        val lang = ConfigKeyRegistry.byKey(ConfigKey.useLanguage)
        assertNotNull(lang)
        assertEquals(listOf("JAPANESE", "KOREAN", "CHINESE_HANS", "CHINESE_HANT"), lang.enumValues)
    }

    @Test
    fun windowXHasSpecBounds() {
        val meta = ConfigKeyRegistry.byCode(ConfigKey.WindowX.code)
        assertNotNull(meta)
        assertEquals(320L, meta.min)
        assertEquals(1920L, meta.max)
    }
}
